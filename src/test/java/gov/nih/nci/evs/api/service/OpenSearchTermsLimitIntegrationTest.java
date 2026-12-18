package gov.nih.nci.evs.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import gov.nih.nci.evs.api.configuration.JacksonConfiguration;
import gov.nih.nci.evs.api.configuration.OpensearchConfiguration;
import gov.nih.nci.evs.api.controller.ErrorHandlerController;
import gov.nih.nci.evs.api.controller.SearchController;
import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.model.TerminologyMetadata;
import gov.nih.nci.evs.api.properties.GraphProperties;
import gov.nih.nci.evs.api.util.TerminologyUtils;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.opensearch.client.Request;
import org.opensearch.client.RestHighLevelClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Real HTTP controller, service, Spring Data and backend path using disposable test indexes. */
@SpringBootTest(
    classes = OpenSearchTermsLimitIntegrationTest.TestConfiguration.class,
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@EnabledIfEnvironmentVariable(named = "OPENSEARCH_TERMS_TEST_PORT", matches = "[0-9]+")
class OpenSearchTermsLimitIntegrationTest {

  @Configuration(proxyBeanMethods = false)
  @EnableAutoConfiguration
  @Import({
    SearchController.class,
    ErrorHandlerController.class,
    JacksonConfiguration.class,
    OpenSearchServiceImpl.class,
    OpensearchConfiguration.class
  })
  static class TestConfiguration {
    @Bean
    gov.nih.nci.evs.api.properties.ApplicationProperties applicationProperties() {
      return new gov.nih.nci.evs.api.properties.ApplicationProperties();
    }

    @Bean
    GraphProperties graphProperties() {
      return new GraphProperties();
    }

    @Bean
    TerminologyUtils terminologyUtils() {
      return mock(TerminologyUtils.class);
    }

    @Bean
    MetadataService metadataService() {
      return mock(MetadataService.class);
    }

    @Bean
    OpensearchQueryService queryService() {
      return mock(OpensearchQueryService.class);
    }

    @Bean
    QueryBuilderService queryBuilderService() {
      return mock(QueryBuilderService.class);
    }

    @Bean
    SparqlQueryManagerService sparqlService() {
      return mock(SparqlQueryManagerService.class);
    }

    @Bean
    OpensearchOperationsService operationsService() {
      return mock(OpensearchOperationsService.class);
    }
  }

  @DynamicPropertySource
  static void configureOpenSearch(final DynamicPropertyRegistry registry) {
    registry.add("nci.evs.opensearch.server.host", () -> "127.0.0.1");
    registry.add(
        "nci.evs.opensearch.server.port", () -> System.getenv("OPENSEARCH_TERMS_TEST_PORT"));
    registry.add("nci.evs.opensearch.server.scheme", () -> "http");
    registry.add("nci.evs.opensearch.timeout", () -> "10000");
    registry.add("nci.evs.application.contextPath", () -> "/api/v1");
    registry.add("nci.evs.sparql.timeoutSeconds", () -> "10");
  }

  @Autowired private RestHighLevelClient backend;
  @Autowired private TestRestTemplate client;
  @Autowired private HierarchyDepthCache depthCache;
  @Autowired private TerminologyUtils terminologyUtils;
  @Autowired private OpensearchQueryService queryService;

  private final ObjectMapper mapper = new ObjectMapper();
  private String indexName;

  @BeforeEach
  void createHierarchy() throws Exception {
    indexName = "evs-terms-limit-" + UUID.randomUUID();
    final Request create = new Request("PUT", "/" + indexName);
    create.setJsonEntity(
        """
        {"settings":{"number_of_shards":1,"number_of_replicas":0},
         "mappings":{"properties":{
           "code":{"type":"keyword"},"name":{"type":"keyword"},
           "ancestorDepths":{"type":"keyword"},
           "ancestors":{"properties":{"code":{"type":"keyword"}}}}}}
        """);
    backend.getLowLevelClient().performRequest(create);
    indexConcept("C1", List.of());
    indexConcept("C2", List.of("C1|1"));
    indexConcept("C3", List.of("C1|2", "C2|1"));

    final Terminology terminology = new Terminology();
    terminology.setTerminology("test");
    terminology.setVersion("1");
    terminology.setIndexName(indexName);
    final TerminologyMetadata metadata = new TerminologyMetadata();
    metadata.setHierarchy(true);
    metadata.setHierarchyFields(true);
    terminology.setMetadata(metadata);
    when(terminologyUtils.getIndexedTerminology(anyString(), eq(queryService), eq(true)))
        .thenReturn(terminology);
    when(queryService.getRoles(eq(terminology), any())).thenReturn(List.of());
  }

  @AfterEach
  void deleteHierarchy() throws Exception {
    backend.getLowLevelClient().performRequest(new Request("DELETE", "/" + indexName));
  }

  @Test
  void testPostTermsRejectionReturnsSanitizedBadRequestThroughSpringData() throws Exception {
    setTermsLimit(2);

    assertSanitizedBadRequest(
        postQuery(
            """
            {"type":"HasAncestor","target":"shared"}
            """));
  }

  @Test
  void testGetTermsRejectionReturnsSanitizedBadRequestThroughSpringData() throws Exception {
    setTermsLimit(2);

    assertSanitizedBadRequest(getQuery("descendantOf=C1,C2,C3"));
  }

  @Test
  void testPostMaxLevelAboveIndexedDepthReturnsAllDescendants() throws Exception {
    final int maximumDepth = depthCache.fetchMaximumAncestorDepth(indexName);
    final ResponseEntity<String> response =
        postQuery(
            """
            {"type":"HasAncestor","target":"C1","maxLevel":%d}
            """
                .formatted(maximumDepth + 1));

    assertAllConcepts(response);
  }

  @Test
  void testGetMaxLevelAboveIndexedDepthReturnsAllDescendants() throws Exception {
    final int maximumDepth = depthCache.fetchMaximumAncestorDepth(indexName);

    assertAllConcepts(getQuery("descendantOf=C1&maxLevel=" + (maximumDepth + 1)));
  }

  @Test
  void testPostLargestMaxLevelReturnsAllDescendants() throws Exception {
    assertAllConcepts(
        postQuery(
            """
            {"type":"HasAncestor","target":"C1","maxLevel":%d}
            """
                .formatted(Integer.MAX_VALUE)));
  }

  @Test
  void testGetLargestMaxLevelReturnsAllDescendants() throws Exception {
    assertAllConcepts(getQuery("descendantOf=C1&maxLevel=" + Integer.MAX_VALUE));
  }

  @Test
  void testPostSmallerMaxLevelExcludesDeeperDescendants() throws Exception {
    final ResponseEntity<String> response =
        postQuery(
            """
            {"type":"HasAncestor","target":"C1","maxLevel":1}
            """);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(mapper.readTree(response.getBody()).path("total").asInt()).isEqualTo(2);
  }

  @Test
  void testRaisedIndexLimitAcceptsQueryPreviouslyRejectedByBackend() throws Exception {
    final String query = "{\"type\":\"HasAncestor\",\"target\":\"shared\"}";
    setTermsLimit(2);
    assertSanitizedBadRequest(postQuery(query));

    setTermsLimit(3);

    assertAllConcepts(postQuery(query));
  }

  @Test
  void testGetSmallerMaxLevelExcludesDeeperDescendants() throws Exception {
    final ResponseEntity<String> response = getQuery("descendantOf=C1&maxLevel=1");

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(mapper.readTree(response.getBody()).path("total").asInt()).isEqualTo(2);
  }

  private void assertAllConcepts(final ResponseEntity<String> response) throws Exception {
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    final JsonNode result = mapper.readTree(response.getBody());
    assertThat(result.path("total").asInt()).isEqualTo(3);
    assertThat(result.path("concepts").findValuesAsText("code"))
        .containsExactlyInAnyOrder("C1", "C2", "C3");
  }

  private void assertSanitizedBadRequest(final ResponseEntity<String> response) throws Exception {
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(mapper.readTree(response.getBody()).path("message").asText())
        .contains("target", "maxLevel");
    assertThat(response.getBody()).doesNotContain(indexName, "127.0.0.1", "index.max_terms_count");
  }

  private ResponseEntity<String> postQuery(final String query) {
    final HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.setAccept(List.of(MediaType.APPLICATION_JSON));
    return client.exchange(
        "/api/v1/concept/test/search?include=minimal",
        HttpMethod.POST,
        new HttpEntity<>(query, headers),
        String.class);
  }

  private ResponseEntity<String> getQuery(final String parameters) {
    final HttpHeaders headers = new HttpHeaders();
    headers.setAccept(List.of(MediaType.APPLICATION_JSON));
    return client.exchange(
        "/api/v1/concept/test/search?include=minimal&" + parameters,
        HttpMethod.GET,
        new HttpEntity<>(headers),
        String.class);
  }

  private void setTermsLimit(final int limit) throws Exception {
    final Request request = new Request("PUT", "/" + indexName + "/_settings");
    request.setJsonEntity("{\"index.max_terms_count\":" + limit + "}");
    backend.getLowLevelClient().performRequest(request);
  }

  private void indexConcept(final String code, final List<String> depths) throws Exception {
    final Request request = new Request("PUT", "/" + indexName + "/_doc/" + code);
    request.addParameter("refresh", "true");
    request.setJsonEntity(
        mapper.writeValueAsString(
            java.util.Map.of(
                "code",
                code,
                "name",
                "shared",
                "terminology",
                "test",
                "version",
                "1",
                "active",
                true,
                "ancestorDepths",
                depths,
                "ancestors",
                depths.stream()
                    .map(token -> java.util.Map.of("code", token.substring(0, token.indexOf('|'))))
                    .toList())));
    backend.getLowLevelClient().performRequest(request);
  }
}
