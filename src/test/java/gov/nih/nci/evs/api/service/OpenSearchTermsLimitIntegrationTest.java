package gov.nih.nci.evs.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.SearchCriteria;
import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.query.Exact;
import gov.nih.nci.evs.api.query.QueryTooBroadException;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.apache.hc.core5.http.HttpHost;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.opensearch.OpenSearchStatusException;
import org.opensearch.action.search.SearchRequest;
import org.opensearch.client.Request;
import org.opensearch.client.RequestOptions;
import org.opensearch.client.RestClient;
import org.opensearch.client.RestHighLevelClient;
import org.opensearch.data.core.OpenSearchOperations;
import org.opensearch.index.query.QueryBuilders;
import org.opensearch.search.builder.SearchSourceBuilder;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.Query;

/** Opt-in checks against uniquely named, temporary indexes on a loopback OpenSearch server. */
@EnabledIfEnvironmentVariable(named = "OPENSEARCH_TERMS_TEST_PORT", matches = "[0-9]+")
class OpenSearchTermsLimitIntegrationTest {

  @Test
  void testConfiguredTermsRejectionBecomesQueryTooBroadException() throws Exception {
    final String index = "evs-terms-limit-" + UUID.randomUUID();
    try (RestHighLevelClient client = getClient()) {
      createIndex(client, index, 2);
      try {
        indexConcept(client, index, "C1");
        final SearchRequest request =
            new SearchRequest(index)
                .source(
                    new SearchSourceBuilder()
                        .query(QueryBuilders.termsQuery("code", List.of("C1", "C2", "C3"))));

        final OpenSearchStatusException backendError =
            assertThrows(
                OpenSearchStatusException.class,
                () -> client.search(request, RequestOptions.DEFAULT));
        final String reason = OpenSearchServiceImpl.getOpenSearchLimitReason(backendError);
        assertNotNull(reason);

        final OpenSearchOperations operations = mock(OpenSearchOperations.class);
        when(operations.search(any(Query.class), eq(Concept.class), any(IndexCoordinates.class)))
            .thenThrow(backendError);
        final OpenSearchServiceImpl service = new OpenSearchServiceImpl();
        service.operations = operations;
        final Terminology terminology = new Terminology();
        terminology.setTerminology("test");
        terminology.setVersion("1");
        terminology.setIndexName(index);

        final QueryTooBroadException error =
            assertThrows(
                QueryTooBroadException.class,
                () ->
                    service.findQueryConcepts(
                        new Exact("C1"), List.of(terminology), new SearchCriteria()));

        assertEquals("The query is past an OpenSearch limit: " + reason, error.getMessage());
        assertEquals(backendError, error.getCause());
      } finally {
        client.getLowLevelClient().performRequest(new Request("DELETE", "/" + index));
      }
    }
  }

  @Test
  void testRaisedIndexLimitAcceptsMoreThanFormerDefaultWithoutTruncating() throws Exception {
    final int termsCount = 65_537;
    final String index = "evs-terms-limit-" + UUID.randomUUID();
    try (RestHighLevelClient client = getClient()) {
      createIndex(client, index, termsCount);
      try {
        indexConcept(client, index, "C65536");
        final List<String> codes =
            IntStream.range(0, termsCount).mapToObj(value -> "C" + value).toList();
        final SearchRequest request =
            new SearchRequest(index)
                .source(new SearchSourceBuilder().query(QueryBuilders.termsQuery("code", codes)));

        assertEquals(1, client.search(request, RequestOptions.DEFAULT).getHits().getHits().length);
      } finally {
        client.getLowLevelClient().performRequest(new Request("DELETE", "/" + index));
      }
    }
  }

  private static void indexConcept(
      final RestHighLevelClient client, final String index, final String code) throws Exception {
    final Request request = new Request("PUT", "/" + index + "/_doc/1");
    request.addParameter("refresh", "true");
    request.setJsonEntity("{\"code\":\"" + code + "\"}");
    client.getLowLevelClient().performRequest(request);
  }

  private static RestHighLevelClient getClient() {
    final int port = Integer.parseInt(System.getenv("OPENSEARCH_TERMS_TEST_PORT"));
    return new RestHighLevelClient(RestClient.builder(new HttpHost("http", "127.0.0.1", port)));
  }

  private static void createIndex(
      final RestHighLevelClient client, final String index, final int maxTermsCount)
      throws Exception {
    final Request request = new Request("PUT", "/" + index);
    request.setJsonEntity(
        "{\"settings\":{\"number_of_shards\":1,\"number_of_replicas\":0,\"max_terms_count\":"
            + maxTermsCount
            + "},\"mappings\":{\"properties\":{\"code\":{\"type\":\"keyword\"}}}}");
    client.getLowLevelClient().performRequest(request);
  }
}
