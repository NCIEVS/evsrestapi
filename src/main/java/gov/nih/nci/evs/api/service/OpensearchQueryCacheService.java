package gov.nih.nci.evs.api.service;

import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.support.es.EVSPageable;
import gov.nih.nci.evs.api.support.es.IndexMetadata;
import gov.nih.nci.evs.api.support.es.OpensearchObject;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.opensearch.action.search.SearchRequest;
import org.opensearch.action.search.SearchResponse;
import org.opensearch.client.RequestOptions;
import org.opensearch.client.RestHighLevelClient;
import org.opensearch.data.client.orhlc.NativeSearchQuery;
import org.opensearch.data.client.orhlc.NativeSearchQueryBuilder;
import org.opensearch.data.core.OpenSearchOperations;
import org.opensearch.index.query.QueryBuilders;
import org.opensearch.search.aggregations.AggregationBuilders;
import org.opensearch.search.aggregations.bucket.composite.CompositeAggregation;
import org.opensearch.search.aggregations.bucket.composite.CompositeAggregationBuilder;
import org.opensearch.search.aggregations.bucket.composite.TermsValuesSourceBuilder;
import org.opensearch.search.aggregations.bucket.nested.Nested;
import org.opensearch.search.builder.SearchSourceBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.stereotype.Service;

/**
 * Caches OpenSearch lookups that nearly every request repeats and that only change when a
 * terminology is loaded. It has to be a separate bean from {@link OpensearchQueryServiceImpl},
 * otherwise calls from inside that class bypass the Spring proxy and the @Cacheable annotation is
 * ignored.
 *
 * <p>Cached values are shared between requests. Callers must not modify them; {@link
 * OpensearchQueryServiceImpl} returns copies to the rest of the application.
 *
 * <p>Only the loader writes these indexes, so entries are not evicted on writes. They expire after
 * 10 minutes (see ehcache.xml), and are cleared by reindex.sh through {@code DELETE /admin/cache}
 * and by the nightly {@code CacheConfiguration#evictAll()}.
 */
@Service
public class OpensearchQueryCacheService {

  /** Cache name for index metadata. */
  public static final String INDEX_METADATA_CACHE = "indexMetadata";

  /** Cache name for terminology properties. */
  public static final String PROPERTIES_CACHE = "properties";

  public static final String QUALIFIERS_CACHE = "qualifiers";

  public static final String STORED_PROPERTY_SELECTORS_CACHE = "storedPropertySelectors";

  private static final String PROPERTY_ENTRIES = "propertyEntries";
  private static final String SELECTORS = "selectors";
  private static final int SELECTOR_PAGE_SIZE = 1000;

  @Autowired RestHighLevelClient client;

  /** The OpenSearch operations. */
  @Autowired OpenSearchOperations operations;

  /**
   * Returns the index metadata.
   *
   * @param completedOnly fetch metadata for completely loaded indexes only
   * @return the index metadata (shared, do not modify)
   */
  @Cacheable(value = INDEX_METADATA_CACHE, key = "#completedOnly")
  public List<IndexMetadata> getIndexMetadata(final boolean completedOnly) {
    // Get first 1000 records
    NativeSearchQueryBuilder queryBuilder =
        new NativeSearchQueryBuilder().withPageable(new EVSPageable(0, 1000, 0));
    if (completedOnly) {
      queryBuilder = queryBuilder.withFilter(QueryBuilders.matchQuery("completed", true));
    }
    return operations
        .search(
            queryBuilder.build(),
            IndexMetadata.class,
            IndexCoordinates.of(OpensearchOperationsService.METADATA_INDEX))
        .stream()
        .map(SearchHit::getContent)
        .collect(Collectors.toList());
  }

  /**
   * Returns all properties for the terminology, before any include param is applied.
   *
   * @param terminology the terminology
   * @return the properties (shared, do not modify)
   */
  @Cacheable(
      value = PROPERTIES_CACHE,
      key = "#terminology.getObjectIndexName()",
      condition = "#terminology != null")
  public List<Concept> getProperties(final Terminology terminology) {
    final NativeSearchQuery query =
        new NativeSearchQueryBuilder()
            .withFilter(QueryBuilders.termQuery("_id", "properties"))
            .build();
    final List<OpensearchObject> objects =
        operations
            .search(
                query,
                OpensearchObject.class,
                IndexCoordinates.of(terminology.getObjectIndexName()))
            .stream()
            .map(SearchHit::getContent)
            .collect(Collectors.toList());
    if (objects.isEmpty() || objects.get(0).getConcepts() == null) {
      return Collections.emptyList();
    }
    return objects.get(0).getConcepts();
  }

  /**
   * A qualifier tree validates every leaf against the same catalog. Cache the unfiltered list so
   * tree width does not multiply metadata reads; callers copy it before applying include filters.
   *
   * @param terminology the terminology
   * @return the qualifiers (shared, do not modify)
   */
  @Cacheable(value = QUALIFIERS_CACHE, key = "#terminology.getObjectIndexName()", sync = true)
  public List<Concept> getQualifiers(final Terminology terminology) {
    final NativeSearchQuery query =
        new NativeSearchQueryBuilder()
            .withFilter(QueryBuilders.termQuery("_id", "qualifiers"))
            .build();
    final List<OpensearchObject> objects =
        operations
            .search(
                query,
                OpensearchObject.class,
                IndexCoordinates.of(terminology.getObjectIndexName()))
            .stream()
            .map(SearchHit::getContent)
            .collect(Collectors.toList());
    if (objects.isEmpty() || objects.get(0).getConcepts() == null) {
      return Collections.emptyList();
    }
    return objects.get(0).getConcepts();
  }

  /**
   * Metadata omits loader-generated types and some source properties. Read the actual searchable
   * names/codes as well, without changing the public metadata catalog or requiring a reload.
   *
   * @param terminology the terminology
   * @return all stored selectors (immutable and shared)
   * @throws IOException if OpenSearch cannot return the complete set
   */
  @Cacheable(
      value = STORED_PROPERTY_SELECTORS_CACHE,
      key = "#terminology.getIndexName()",
      sync = true)
  public Set<String> getStoredPropertySelectors(final Terminology terminology) throws IOException {
    final Set<String> selectors = new TreeSet<>();
    Map<String, Object> afterKey = null;
    // Paginate distinct entries: a top-terms limit could silently reject less common properties.
    do {
      final CompositeAggregationBuilder selectorPage =
          new CompositeAggregationBuilder(
                  SELECTORS,
                  List.of(
                      new TermsValuesSourceBuilder("name")
                          .field("properties.type")
                          .missingBucket(true),
                      new TermsValuesSourceBuilder("code")
                          .field("properties.code")
                          .missingBucket(true)))
              .size(SELECTOR_PAGE_SIZE)
              .aggregateAfter(afterKey);
      final SearchRequest request =
          new SearchRequest(terminology.getIndexName())
              .allowPartialSearchResults(false)
              .source(
                  new SearchSourceBuilder()
                      .size(0)
                      .aggregation(
                          AggregationBuilders.nested(PROPERTY_ENTRIES, "properties")
                              .subAggregation(selectorPage)));
      final SearchResponse response = client.search(request, RequestOptions.DEFAULT);
      if (response.isTimedOut() || response.getFailedShards() > 0) {
        throw new IOException("Could not read all stored property selectors");
      }

      final Nested entries = response.getAggregations().get(PROPERTY_ENTRIES);
      final CompositeAggregation page = entries.getAggregations().get(SELECTORS);
      page.getBuckets().stream()
          .flatMap(bucket -> bucket.getKey().values().stream())
          .filter(Objects::nonNull)
          .map(Object::toString)
          .forEach(selectors::add);
      afterKey = page.getBuckets().isEmpty() ? null : page.afterKey();
    } while (afterKey != null);

    return Set.copyOf(selectors);
  }
}
