package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import gov.nih.nci.evs.api.query.QueryTooBroadException;
import gov.nih.nci.evs.api.service.OpenSearchService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Tests that a query too broad to run reaches the client as a bad request carrying the reason. The
 * service translates OpenSearch limit errors into {@link QueryTooBroadException}. The search is
 * mocked to throw one, so the endpoint mapping is checked independently of index settings.
 *
 * <p>In its own class because the mock replaces the search service for every test in the class.
 */
public class SearchControllerQueryTooBroadTests extends AbstractSearchControllerQueryTests {

  /** The reason the mocked search gives. */
  private static final String TOO_BROAD_REASON =
      "The query is past an OpenSearch limit: The number of terms [3] used in the Terms Query"
          + " request has exceeded the allowed maximum of [2]. This maximum can be set by changing"
          + " the [index.max_terms_count] index level setting.";

  /** A query for the mocked search to reject. */
  private static final String QUERY = "{\"type\": \"HasAncestor\", \"target\": \"C12971\"}";

  /** The first record of the search. */
  private static final int FIRST_RECORD = 0;

  /** The page size of the search. */
  private static final int PAGE_SIZE = 10;

  /** The search service, mocked to reject every query as too broad. */
  @MockitoBean private OpenSearchService openSearchService;

  @Autowired private TestRestTemplate client;

  /** Makes every query search reject the query as too broad. */
  @BeforeEach
  public void setUp() throws Exception {
    when(openSearchService.findQueryConceptsWithExactTotal(any(), any(), any()))
        .thenThrow(new QueryTooBroadException(TOO_BROAD_REASON));
    when(openSearchService.findConcepts(any(), any()))
        .thenThrow(new QueryTooBroadException(TOO_BROAD_REASON));
  }

  /** A query too broad to run is rejected as a bad request. */
  @Test
  public void testQueryTooBroadReturnsBadRequest() {
    final ResponseEntity<String> response = exchangeQuery(QUERY, FIRST_RECORD, PAGE_SIZE);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
  }

  /** A query too broad to run gets an error carrying the reason it's too broad. */
  @Test
  public void testQueryTooBroadErrorKeepsReason() {
    final String message = getErrorMessage(exchangeQuery(QUERY, FIRST_RECORD, PAGE_SIZE));

    assertThat(message).isEqualTo(TOO_BROAD_REASON);
  }

  @Test
  public void testOriginalSearchTermsLimitReturnsBadRequest() {
    assertThat(fetchOriginalSearchResponse().getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
  }

  @Test
  public void testOriginalSearchTermsLimitErrorKeepsReason() {
    assertThat(getErrorMessage(fetchOriginalSearchResponse())).isEqualTo(TOO_BROAD_REASON);
  }

  private ResponseEntity<String> fetchOriginalSearchResponse() {
    final HttpHeaders headers = new HttpHeaders();
    headers.setAccept(List.of(MediaType.APPLICATION_JSON));

    return client.exchange(
        "/api/v1/concept/ncit/search?term=breast&pageSize=1",
        HttpMethod.GET,
        new HttpEntity<>(headers),
        String.class);
  }
}
