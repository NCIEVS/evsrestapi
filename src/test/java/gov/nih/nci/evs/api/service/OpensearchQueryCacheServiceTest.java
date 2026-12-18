package gov.nih.nci.evs.api.service;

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
import gov.nih.nci.evs.api.support.es.IndexMetadata;
import gov.nih.nci.evs.api.support.es.OpensearchObject;
import gov.nih.nci.evs.api.util.ConceptUtils;
import gov.nih.nci.evs.api.util.TerminologyUtils;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.time.Duration;
import java.util.List;
import java.util.stream.Stream;
import javax.cache.Caching;
import org.ehcache.config.CacheRuntimeConfiguration;
import org.ehcache.config.ResourceType;
import org.ehcache.config.SizedResourcePool;
import org.ehcache.config.units.EntryUnit;
import org.ehcache.jsr107.Eh107Configuration;
import org.ehcache.jsr107.EhcacheCachingProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.opensearch.data.core.OpenSearchOperations;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.jcache.JCacheCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.Query;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

/**
 * Checks caching of index metadata and properties: repeated reads hit OpenSearch once and callers
 * get copies.
 */
@SpringJUnitConfig(OpensearchQueryCacheServiceTest.Config.class)
class OpensearchQueryCacheServiceTest {

  /**
   * Minimal context with caching from the application's ehcache.xml, so the cache names, expiry,
   * size caps and storing values by reference (they are not Serializable) are exercised. OpenSearch
   * and terminology utils are mocked below.
   */
  @Configuration
  @EnableCaching
  @Import({OpensearchQueryCacheService.class, OpensearchQueryServiceImpl.class})
  static class Config {

    @Bean
    javax.cache.CacheManager jcacheManager() throws Exception {
      return Caching.getCachingProvider(EhcacheCachingProvider.class.getName())
          .getCacheManager(
              new ClassPathResource("ehcache.xml").getURI(), Config.class.getClassLoader());
    }

    @Bean
    CacheManager cacheManager(final javax.cache.CacheManager jcacheManager) {
      return new JCacheCacheManager(jcacheManager);
    }
  }

  @Autowired OpensearchQueryService queryService;

  @MockitoBean OpenSearchOperations operations;

  @MockitoBean TerminologyUtils termUtils;

  @Autowired CacheManager cacheManager;

  @Autowired javax.cache.CacheManager jcacheManager;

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
  void propertiesCopiesKeepDescendants() throws Exception {
    final Concept first =
        queryService.getProperties(terminology, new IncludeParam("descendants")).get(0);
    assertEquals(1, first.getDescendants().size());
    first.getDescendants().clear();

    final Concept second =
        queryService.getProperties(terminology, new IncludeParam("descendants")).get(0);
    assertEquals("P2", second.getDescendants().get(0).getCode());
  }

  @Test
  void indexMetadataCopyKeepsStoredSourceCt() {
    final IndexMetadata original = indexMetadata();
    final TerminologyMetadata metadata = original.getTerminology().getMetadata();
    metadata.getSources().put("NCI", "NCI Thesaurus");
    metadata.getSources().put("FDA", "Food and Drug Administration");
    metadata.setSourceCt(1);

    assertEquals(1, new IndexMetadata(original).getTerminology().getMetadata().getSourceCt());
  }

  @Test
  void cachesExpireAfterTenMinutesAndAreCapped() {
    assertExpiryAndCap(OpensearchQueryCacheService.INDEX_METADATA_CACHE, 10);
    assertExpiryAndCap(OpensearchQueryCacheService.PROPERTIES_CACHE, 200);
  }

  @Test
  void indexMetadataIsCachedPerCompletedOnly() {
    queryService.getIndexMetadata(true);
    queryService.getIndexMetadata(false);
    queryService.getIndexMetadata(true);
    queryService.getIndexMetadata(false);

    verifySearches(IndexMetadata.class, 2);
  }

  @Test
  void propertiesAreCachedPerTerminologyVersion() throws Exception {
    final Terminology next = terminology();
    next.setVersion("26.11e");
    next.setTerminologyVersion("ncit_26.11e");

    queryService.getProperties(terminology, new IncludeParam());
    queryService.getProperties(next, new IncludeParam());
    queryService.getProperties(terminology, new IncludeParam());
    queryService.getProperties(next, new IncludeParam());

    verifySearches(OpensearchObject.class, 2);
  }

  @Test
  void propertiesMatchUncachedResultForEveryInclude() throws Exception {
    stubSearch(
        OpensearchObject.class, () -> propertiesObject(ModelFixtures.populated(Concept.class)));

    for (final String include : List.of("minimal", "summary", "full", "*")) {
      final IncludeParam ip = new IncludeParam(include);
      // Before caching, getProperties applied the include param to the stored concepts directly
      final List<Concept> uncached =
          ConceptUtils.applyInclude(List.of(ModelFixtures.populated(Concept.class)), ip);
      assertEquals(toJson(uncached), toJson(queryService.getProperties(terminology, ip)), include);
    }
  }

  @Test
  void indexMetadataMatchesUncachedResult() throws Exception {
    stubSearch(IndexMetadata.class, () -> ModelFixtures.populated(IndexMetadata.class));
    final String uncached = toJson(List.of(ModelFixtures.populated(IndexMetadata.class)));

    assertEquals(uncached, toJson(queryService.getIndexMetadata(true)));
    // The second read comes from the cache
    assertEquals(uncached, toJson(queryService.getIndexMetadata(true)));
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

  @SuppressWarnings("unchecked")
  private void assertExpiryAndCap(final String name, final long maxEntries) {
    final Eh107Configuration<Object, Object> eh107 =
        jcacheManager.getCache(name).getConfiguration(Eh107Configuration.class);
    final CacheRuntimeConfiguration<Object, Object> config =
        eh107.unwrap(CacheRuntimeConfiguration.class);
    assertEquals(
        Duration.ofMinutes(10), config.getExpiryPolicy().getExpiryForCreation("key", "value"));
    final SizedResourcePool heap =
        config.getResourcePools().getPoolForResource(ResourceType.Core.HEAP);
    assertEquals(maxEntries, heap.getSize());
    assertEquals(EntryUnit.ENTRIES, heap.getUnit());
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

  private static String toJson(final Object object) throws Exception {
    return ThreadLocalMapper.get().writeValueAsString(object);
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

  private OpensearchObject propertiesObject() {
    final Concept property = new Concept();
    property.setCode("P1");
    property.setName("Property One");
    final Synonym synonym = new Synonym();
    synonym.setName("Prop 1");
    property.getSynonyms().add(synonym);
    final Concept descendant = new Concept();
    descendant.setCode("P2");
    property.getDescendants().add(descendant);
    return propertiesObject(property);
  }

  private static OpensearchObject propertiesObject(final Concept... properties) {
    final OpensearchObject object = new OpensearchObject("properties");
    object.setConcepts(List.of(properties));
    return object;
  }
}
