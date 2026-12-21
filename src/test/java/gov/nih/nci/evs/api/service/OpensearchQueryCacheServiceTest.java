package gov.nih.nci.evs.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.IncludeParam;
import gov.nih.nci.evs.api.model.Synonym;
import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.model.TerminologyMetadata;
import gov.nih.nci.evs.api.query.AllQualifiers;
import gov.nih.nci.evs.api.query.AnyQualifiers;
import gov.nih.nci.evs.api.query.NoQualifiers;
import gov.nih.nci.evs.api.query.PropertyQualifier;
import gov.nih.nci.evs.api.query.QualifierCondition;
import gov.nih.nci.evs.api.support.es.IndexMetadata;
import gov.nih.nci.evs.api.support.es.OpensearchObject;
import gov.nih.nci.evs.api.util.TerminologyUtils;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.opensearch.action.search.SearchRequest;
import org.opensearch.action.search.SearchResponse;
import org.opensearch.client.RequestOptions;
import org.opensearch.client.RestHighLevelClient;
import org.opensearch.data.core.OpenSearchOperations;
import org.opensearch.search.aggregations.Aggregations;
import org.opensearch.search.aggregations.bucket.composite.CompositeAggregation;
import org.opensearch.search.aggregations.bucket.nested.Nested;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.Query;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

/**
 * Checks caching of index metadata, properties and qualifiers: repeated reads hit OpenSearch once
 * and callers get copies.
 */
@SpringJUnitConfig(OpensearchQueryCacheServiceTest.Config.class)
class OpensearchQueryCacheServiceTest {

  /** Minimal context with real caching; OpenSearch and terminology utils are mocked below. */
  @Configuration
  @EnableCaching
  @Import({OpensearchQueryCacheService.class, OpensearchQueryServiceImpl.class})
  static class Config {

    @Bean
    CacheManager cacheManager() {
      return new ConcurrentMapCacheManager(
          OpensearchQueryCacheService.INDEX_METADATA_CACHE,
          OpensearchQueryCacheService.PROPERTIES_CACHE,
          OpensearchQueryCacheService.QUALIFIERS_CACHE,
          OpensearchQueryCacheService.STORED_PROPERTY_SELECTORS_CACHE);
    }
  }

  @Autowired OpensearchQueryService queryService;

  @MockitoBean OpenSearchOperations operations;

  @MockitoBean RestHighLevelClient client;

  @MockitoBean TerminologyUtils termUtils;

  @Autowired CacheManager cacheManager;

  private final Terminology terminology = terminology();

  @BeforeEach
  void setUp() {
    cacheManager.getCacheNames().forEach(name -> cacheManager.getCache(name).clear());
    stubSearch(IndexMetadata.class, this::indexMetadata);
    stubSearch(OpensearchObject.class, this::propertiesObject);
  }

  @Test
  void indexMetadataIsReadOnce() {
    queryService.getIndexMetadata(true);
    queryService.getIndexMetadata(true);

    verifySearches(IndexMetadata.class, 1);
  }

  @Test
  void indexMetadataCallersGetCopies() {
    final IndexMetadata first = queryService.getIndexMetadata(true).get(0);
    first.getTerminology().setLatest(false);
    first.getTerminology().getTags().put("changed", "true");
    first.getTerminology().getMetadata().setUiLabel("changed");

    final IndexMetadata second = queryService.getIndexMetadata(true).get(0);
    assertTrue(second.getTerminology().getLatest());
    assertFalse(second.getTerminology().getTags().containsKey("changed"));
    assertEquals("NCI Thesaurus", second.getTerminology().getMetadata().getUiLabel());
  }

  @Test
  void propertiesAreReadOnceAcrossIncludesAndGetProperty() throws Exception {
    final List<Concept> minimal = queryService.getProperties(terminology, new IncludeParam());
    final List<Concept> summary =
        queryService.getProperties(terminology, new IncludeParam("summary"));
    final Concept property =
        queryService.getProperty("P1", terminology, new IncludeParam("summary")).orElse(null);

    verifySearches(OpensearchObject.class, 1);
    assertTrue(minimal.get(0).getSynonyms().isEmpty());
    assertEquals(1, summary.get(0).getSynonyms().size());
    assertNotNull(property);
    assertEquals("P1", property.getCode());
  }

  @Test
  void propertiesCallersGetCopies() throws Exception {
    final Concept first =
        queryService.getProperties(terminology, new IncludeParam("summary")).get(0);
    first.setName("changed");
    first.getSynonyms().clear();

    final Concept second =
        queryService.getProperties(terminology, new IncludeParam("summary")).get(0);
    assertEquals("Property One", second.getName());
    assertEquals(1, second.getSynonyms().size());
  }

  @Test
  void indexMetadataCopyIsIndependent() {
    final IndexMetadata original = indexMetadata();
    final IndexMetadata copy = new IndexMetadata(original);
    copy.getTerminology().setLatest(false);

    assertEquals(original.getIndexName(), copy.getIndexName());
    assertTrue(original.getTerminology().getLatest());
    assertNull(new IndexMetadata(new IndexMetadata()).getTerminology());
  }

  @Test
  void testQualifierValidationReusesCatalogAcrossLeavesAndTrees() throws Exception {
    stubSearch(OpensearchObject.class, this::getQualifiersObject);
    final int qualifierCount = 100;
    final List<QualifierCondition> conditions =
        IntStream.range(0, qualifierCount)
            .<QualifierCondition>mapToObj(ignored -> new PropertyQualifier("P389", "TAS"))
            .toList();

    new AllQualifiers(conditions).validate(terminology, queryService);
    new AnyQualifiers(conditions).validate(terminology, queryService);
    new NoQualifiers(new AllQualifiers(conditions)).validate(terminology, queryService);

    verifySearches(OpensearchObject.class, 1);
  }

  @Test
  void testQualifierCallersCannotChangeCachedCatalog() throws Exception {
    stubSearch(OpensearchObject.class, this::getQualifiersObject);
    final List<Concept> minimal =
        queryService.getQualifiers(terminology, new IncludeParam("minimal"));
    assertThat(minimal.get(0).getSynonyms()).isEmpty();
    minimal.get(0).setName("changed");
    minimal.clear();

    final List<Concept> summary =
        queryService.getQualifiers(terminology, new IncludeParam("summary"));

    assertThat(summary).hasSize(1);
    assertThat(summary.get(0).getCode()).isEqualTo("P389");
    assertThat(summary.get(0).getName()).isEqualTo("go-evi");
    assertThat(summary.get(0).getSynonyms())
        .extracting(Synonym::getName)
        .containsExactly("GO evidence");
    verifySearches(OpensearchObject.class, 1);
  }

  @Test
  void testQualifierCatalogIsCachedPerTerminologyObjectIndex() throws Exception {
    stubSearch(OpensearchObject.class, this::getQualifiersObject);
    final Terminology otherRelease = new Terminology(terminology);
    otherRelease.setObjectIndexName("evs_object_ncit_2512e");

    queryService.getQualifiers(terminology, new IncludeParam("minimal"));
    queryService.getQualifiers(otherRelease, new IncludeParam("minimal"));
    queryService.getQualifiers(terminology, new IncludeParam("summary"));

    final ArgumentCaptor<IndexCoordinates> indexes =
        ArgumentCaptor.forClass(IndexCoordinates.class);
    verify(operations, times(2))
        .search(any(Query.class), eq(OpensearchObject.class), indexes.capture());
    assertThat(indexes.getAllValues())
        .extracting(IndexCoordinates::getIndexName)
        .containsExactly(terminology.getObjectIndexName(), otherRelease.getObjectIndexName());
  }

  @Test
  void testStoredSelectorsIncludeEveryPageAndCacheImmutableResult() throws Exception {
    final Map<String, Object> firstKey = Map.of("name", "GO_Annotation", "code", "P211");
    final Map<String, Object> lastKey = new HashMap<>();
    lastKey.put("name", "Logical_Definition");
    lastKey.put("code", null);
    final SearchResponse first = getSelectorResponse(List.of(firstKey), firstKey);
    final SearchResponse last = getSelectorResponse(List.of(lastKey), lastKey);
    final SearchResponse empty = getSelectorResponse(List.of(), null);
    when(client.search(any(SearchRequest.class), eq(RequestOptions.DEFAULT)))
        .thenReturn(first, last, empty);

    assertThat(queryService.getStoredPropertySelectors(terminology))
        .containsExactlyInAnyOrder("GO_Annotation", "P211", "Logical_Definition");
    assertThatThrownBy(() -> queryService.getStoredPropertySelectors(terminology).add("changed"))
        .isInstanceOf(UnsupportedOperationException.class);
    assertThat(queryService.getStoredPropertySelectors(terminology)).doesNotContain("changed");

    final ArgumentCaptor<SearchRequest> requests = ArgumentCaptor.forClass(SearchRequest.class);
    verify(client, times(3)).search(requests.capture(), eq(RequestOptions.DEFAULT));
    assertThat(requests.getAllValues())
        .allSatisfy(
            request -> {
              assertThat(request.indices()).containsExactly(terminology.getIndexName());
              assertThat(request.allowPartialSearchResults()).isFalse();
              assertThat(request.source().size()).isZero();
            });
    assertThat(requests.getAllValues().get(0).source().toString()).doesNotContain("\"after\"");
    assertThat(requests.getAllValues().get(1).source().toString()).contains("\"after\"");
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void testIncompleteSelectorLookupFailsAndCanBeRetried(final boolean isTimedOut) throws Exception {
    final SearchResponse incomplete = mock(SearchResponse.class);
    when(incomplete.isTimedOut()).thenReturn(isTimedOut);
    when(incomplete.getFailedShards()).thenReturn(isTimedOut ? 0 : 1);
    final Map<String, Object> firstKey = Map.of("name", "Logical_Definition");
    final SearchResponse first = getSelectorResponse(List.of(firstKey), firstKey);
    final SearchResponse empty = getSelectorResponse(List.of(), null);
    when(client.search(any(SearchRequest.class), eq(RequestOptions.DEFAULT)))
        .thenReturn(first, incomplete, empty);

    assertThatThrownBy(() -> queryService.getStoredPropertySelectors(terminology))
        .isInstanceOf(IOException.class)
        .hasMessage("Could not read all stored property selectors");
    assertThat(queryService.getStoredPropertySelectors(terminology)).isEmpty();
    verify(client, times(3)).search(any(SearchRequest.class), eq(RequestOptions.DEFAULT));
  }

  @Test
  void testFailedSelectorLookupCanBeRetried() throws Exception {
    final SearchResponse empty = getSelectorResponse(List.of(), null);
    when(client.search(any(SearchRequest.class), eq(RequestOptions.DEFAULT)))
        .thenThrow(new IOException("unavailable"))
        .thenReturn(empty);

    assertThatThrownBy(() -> queryService.getStoredPropertySelectors(terminology))
        .isInstanceOf(IOException.class)
        .hasMessage("unavailable");
    assertThat(queryService.getStoredPropertySelectors(terminology)).isEmpty();
    verify(client, times(2)).search(any(SearchRequest.class), eq(RequestOptions.DEFAULT));
  }

  @Test
  void testStoredSelectorsAreCachedPerConceptIndex() throws Exception {
    final Terminology otherRelease = new Terminology(terminology);
    otherRelease.setIndexName("concept_ncit_2512e");
    final SearchResponse first =
        getSelectorResponse(List.of(Map.of("name", "Logical_Definition")), null);
    final SearchResponse other =
        getSelectorResponse(List.of(Map.of("name", "EVSRESTAPI_Subset_Format")), null);
    when(client.search(any(SearchRequest.class), eq(RequestOptions.DEFAULT)))
        .thenReturn(first, other);

    assertThat(queryService.getStoredPropertySelectors(terminology))
        .containsExactly("Logical_Definition");
    assertThat(queryService.getStoredPropertySelectors(otherRelease))
        .containsExactly("EVSRESTAPI_Subset_Format");
    assertThat(queryService.getStoredPropertySelectors(terminology))
        .containsExactly("Logical_Definition");
    verify(client, times(2)).search(any(SearchRequest.class), eq(RequestOptions.DEFAULT));
  }

  private static SearchResponse getSelectorResponse(
      final List<Map<String, Object>> keys, final Map<String, Object> afterKey) {
    final List<CompositeAggregation.Bucket> buckets =
        keys.stream()
            .map(
                key -> {
                  final CompositeAggregation.Bucket bucket =
                      mock(CompositeAggregation.Bucket.class);
                  when(bucket.getKey()).thenReturn(key);
                  return bucket;
                })
            .toList();
    final CompositeAggregation page = mock(CompositeAggregation.class);
    when(page.getName()).thenReturn("selectors");
    when(page.getBuckets()).thenAnswer(ignored -> buckets);
    when(page.afterKey()).thenReturn(afterKey);
    final Nested entries = mock(Nested.class);
    when(entries.getName()).thenReturn("propertyEntries");
    when(entries.getAggregations()).thenReturn(new Aggregations(List.of(page)));
    final SearchResponse response = mock(SearchResponse.class);
    when(response.getAggregations()).thenReturn(new Aggregations(List.of(entries)));
    return response;
  }

  @SuppressWarnings("unchecked")
  private <T> void stubSearch(final Class<T> clazz, final java.util.function.Supplier<T> content) {
    when(operations.search(any(Query.class), eq(clazz), any(IndexCoordinates.class)))
        .thenAnswer(
            invocation -> {
              final SearchHit<T> hit = mock(SearchHit.class);
              when(hit.getContent()).thenReturn(content.get());
              final SearchHits<T> hits = mock(SearchHits.class);
              when(hits.stream()).thenAnswer(i -> Stream.of(hit));
              return hits;
            });
  }

  private void verifySearches(final Class<?> clazz, final int count) {
    verify(operations, times(count))
        .search(any(Query.class), eq(clazz), any(IndexCoordinates.class));
  }

  private static Terminology terminology() {
    final Terminology terminology = new Terminology();
    terminology.setTerminology("ncit");
    terminology.setVersion("26.10d");
    terminology.setTerminologyVersion("ncit_26.10d");
    terminology.setLatest(true);
    final TerminologyMetadata metadata = new TerminologyMetadata();
    metadata.setUiLabel("NCI Thesaurus");
    terminology.setMetadata(metadata);
    return terminology;
  }

  private IndexMetadata indexMetadata() {
    final IndexMetadata iMeta = new IndexMetadata();
    iMeta.setIndexName("concept_ncit_2610d");
    iMeta.setCompleted(true);
    iMeta.setTerminology(terminology());
    return iMeta;
  }

  private OpensearchObject getQualifiersObject() {
    final Concept qualifier = new Concept();
    qualifier.setCode("P389");
    qualifier.setName("go-evi");
    final Synonym synonym = new Synonym();
    synonym.setName("GO evidence");
    qualifier.getSynonyms().add(synonym);
    final OpensearchObject object = new OpensearchObject("qualifiers");
    object.setConcepts(List.of(qualifier));
    return object;
  }

  private OpensearchObject propertiesObject() {
    final Concept property = new Concept();
    property.setCode("P1");
    property.setName("Property One");
    final Synonym synonym = new Synonym();
    synonym.setName("Prop 1");
    property.getSynonyms().add(synonym);
    final OpensearchObject object = new OpensearchObject("properties");
    object.setConcepts(List.of(property));
    return object;
  }
}
