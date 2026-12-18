package gov.nih.nci.evs.api.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import gov.nih.nci.evs.api.configuration.CacheConfiguration;
import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.model.TerminologyMetadata;
import gov.nih.nci.evs.api.support.es.IndexMetadata;
import gov.nih.nci.evs.api.support.es.OpensearchObject;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.invocation.InvocationOnMock;
import org.opensearch.data.client.orhlc.NativeSearchQuery;
import org.opensearch.data.core.OpenSearchOperations;
import org.opensearch.index.query.TermQueryBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.env.Environment;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.Query;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Checks the metadata endpoints and DELETE /admin/cache against the application's cache
 * configuration, with OpenSearch mocked: repeated calls read index metadata and properties once,
 * and clearing the cache makes the next call see a new load.
 */
@SpringBootTest
@AutoConfigureMockMvc
class MetadataCacheTests {

  /** The mvc. */
  @Autowired MockMvc mvc;

  /** The cache configuration, used to clear the caches between tests. */
  @Autowired CacheConfiguration cacheConfig;

  /** The environment. */
  @Autowired Environment env;

  /** The OpenSearch operations, mocked. */
  @MockitoBean OpenSearchOperations operations;

  /** NCIt version the mocked index metadata reports; changed to simulate a new load. */
  private String version;

  /** The API base url. */
  private String baseUrl;

  /** Sets up the mocked OpenSearch responses and starts each test with empty caches. */
  @BeforeEach
  void setUp() {
    cacheConfig.evictAll();
    version = "26.10d";
    baseUrl = env.getProperty("nci.evs.application.contextPath");
    when(operations.search(any(Query.class), any(), any(IndexCoordinates.class)))
        .thenAnswer(this::search);
  }

  @Test
  void overviewReadsIndexMetadataAndPropertiesOnce() throws Exception {
    // One overview call looks the terminology up for each section; only the first lookup reads it
    final String first = getJson("/metadata/ncit");
    final String second = getJson("/metadata/ncit");

    assertEquals(first, second);
    verifyIndexMetadataReads(1);
    verifyPropertiesReads(1);
  }

  @Test
  void propertyEndpointsReadOpenSearchOnce() throws Exception {
    final String first = getJson("/metadata/ncit/properties");
    final String second = getJson("/metadata/ncit/properties");
    assertTrue(getJson("/metadata/ncit/property/P1").contains("\"code\":\"P1\""));

    assertEquals(first, second);
    verifyIndexMetadataReads(1);
    verifyPropertiesReads(1);
    // Nothing else went to OpenSearch
    verify(operations, times(2)).search(any(Query.class), any(), any(IndexCoordinates.class));
  }

  @Test
  void terminologiesCallDoesNotChangeCachedMetadata() throws Exception {
    // /metadata/terminologies strips fields from its result that the overview needs
    final String before = getJson("/metadata/ncit");
    getJson("/metadata/terminologies");

    assertEquals(before, getJson("/metadata/ncit"));
  }

  @Test
  void cacheClearWithWrongKeyIsRejected() throws Exception {
    getJson("/metadata/terminologies");
    mvc.perform(delete(baseUrl + "/admin/cache").param("key", adminKey() + "-wrong"))
        .andExpect(status().isUnauthorized());
    getJson("/metadata/terminologies");

    verifyIndexMetadataReads(1);
  }

  @Test
  void newLoadIsServedAfterCacheClear() throws Exception {
    assertTrue(getJson("/metadata/terminologies").contains("ncit_26.10d"));

    // A new version is loaded; the API serves the cached metadata until the cache is cleared
    version = "26.11e";
    assertTrue(getJson("/metadata/terminologies").contains("ncit_26.10d"));

    mvc.perform(delete(baseUrl + "/admin/cache").param("key", adminKey()))
        .andExpect(status().isNoContent());
    final String after = getJson("/metadata/terminologies");
    assertTrue(after.contains("ncit_26.11e"));
    assertFalse(after.contains("ncit_26.10d"));
    verifyIndexMetadataReads(2);
  }

  private String getJson(final String path) throws Exception {
    return mvc.perform(get(baseUrl + path))
        .andExpect(status().isOk())
        .andReturn()
        .getResponse()
        .getContentAsString();
  }

  private String adminKey() {
    return env.getProperty("nci.evs.application.adminKey");
  }

  private void verifyIndexMetadataReads(final int count) {
    verify(operations, times(count))
        .search(any(Query.class), eq(IndexMetadata.class), any(IndexCoordinates.class));
  }

  private void verifyPropertiesReads(final int count) {
    verify(operations, times(count))
        .search(
            ArgumentMatchers.<Query>argThat(MetadataCacheTests::isPropertiesQuery),
            eq(OpensearchObject.class),
            any(IndexCoordinates.class));
  }

  private static boolean isPropertiesQuery(final Query query) {
    return query instanceof NativeSearchQuery nativeQuery
        && nativeQuery.getFilter() instanceof TermQueryBuilder term
        && "_id".equals(term.fieldName())
        && "properties".equals(term.value());
  }

  /** Answers OpenSearch searches: index metadata, properties, and nothing for anything else. */
  private SearchHits<Object> search(final InvocationOnMock invocation) {
    final Query query = invocation.getArgument(0);
    final Class<?> clazz = invocation.getArgument(1);
    if (clazz == IndexMetadata.class) {
      return hits(indexMetadata());
    }
    if (clazz == OpensearchObject.class && isPropertiesQuery(query)) {
      return hits(propertiesObject());
    }
    return hits();
  }

  @SuppressWarnings("unchecked")
  private static SearchHits<Object> hits(final Object... contents) {
    final List<SearchHit<Object>> list =
        Arrays.stream(contents)
            .map(
                content -> {
                  final SearchHit<Object> hit = mock(SearchHit.class);
                  when(hit.getContent()).thenReturn(content);
                  return hit;
                })
            .toList();
    final SearchHits<Object> hits = mock(SearchHits.class);
    when(hits.stream()).thenAnswer(invocation -> list.stream());
    return hits;
  }

  private IndexMetadata indexMetadata() {
    final Terminology terminology = new Terminology();
    terminology.setTerminology("ncit");
    terminology.setVersion(version);
    terminology.setTerminologyVersion("ncit_" + version);
    terminology.setName("NCI Thesaurus " + version);
    terminology.setLatest(true);
    // Fields that /metadata/terminologies strips but the overview uses
    final TerminologyMetadata metadata = new TerminologyMetadata();
    metadata.setUiLabel("NCI Thesaurus");
    metadata.getTermTypes().put("PT", "Preferred term");
    metadata.getSources().put("NCI", "National Cancer Institute");
    metadata.getSynonymSourceSet().add("NCI");
    metadata.getDefinitionSourceSet().add("NCI");
    terminology.setMetadata(metadata);
    final IndexMetadata iMeta = new IndexMetadata();
    iMeta.setIndexName(terminology.getIndexName());
    iMeta.setCompleted(true);
    iMeta.setTerminology(terminology);
    return iMeta;
  }

  private static OpensearchObject propertiesObject() {
    final Concept property = new Concept();
    property.setCode("P1");
    property.setName("Property One");
    property.setTerminology("ncit");
    final OpensearchObject object = new OpensearchObject("properties");
    object.setConcepts(List.of(property));
    return object;
  }
}
