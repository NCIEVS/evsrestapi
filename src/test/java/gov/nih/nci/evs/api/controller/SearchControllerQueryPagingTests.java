package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.ConceptResultList;
import gov.nih.nci.evs.api.model.SearchCriteriaWithoutTerminology;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** Tests paging through the query endpoint's matches with fromRecord and pageSize. */
public class SearchControllerQueryPagingTests extends AbstractSearchControllerQueryTests {

  /** Breast and its four children, a standalone query with a few matches to page through. */
  private static final String BREAST_AND_CHILDREN_QUERY =
      """
      {"type": "HasAncestor", "target": "C12971", "maxLevel": 1}
      """;

  /** Every descendant of Disease, Disorder or Finding (C7057), a query with many matches. */
  private static final String DISEASE_DESCENDANTS_QUERY =
      """
      {"type": "HasAncestor", "target": "C7057"}
      """;

  /** A page size for tests that aren't about page size. */
  private static final int PAGE_OF_TEN = 10;

  /**
   * Posts a query tree and returns the codes on one page of its matches.
   *
   * @param queryJson the query tree as JSON
   * @param fromRecord the index of the first concept to return
   * @param pageSize the maximum number of concepts to return
   * @return the codes, in the order returned
   * @throws Exception the exception
   */
  private List<String> fetchCodesOnPage(
      final String queryJson, final int fromRecord, final int pageSize) throws Exception {
    return fetchPage(queryJson, fromRecord, pageSize).getConcepts().stream()
        .map(Concept::getCode)
        .toList();
  }

  /**
   * Posts a query tree, asserts the response is OK, and reads one page of its matches.
   *
   * @param queryJson the query tree as JSON
   * @param fromRecord the index of the first concept to return
   * @param pageSize the maximum number of concepts to return
   * @return the result list
   * @throws Exception the exception
   */
  private ConceptResultList fetchPage(
      final String queryJson, final int fromRecord, final int pageSize) throws Exception {
    final String content =
        postQueryPage(queryJson, fromRecord, pageSize)
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return ThreadLocalMapper.get().readValue(content, ConceptResultList.class);
  }

  /**
   * Posts a query tree asking for one page of its matches, searching NCIt.
   *
   * @param queryJson the query tree as JSON
   * @param fromRecord the index of the first concept to return
   * @param pageSize the maximum number of concepts to return
   * @return the result actions
   * @throws Exception the exception
   */
  private ResultActions postQueryPage(
      final String queryJson, final int fromRecord, final int pageSize) throws Exception {
    return mvc.perform(
        post(QUERY_URL, TERMINOLOGY)
            .param("fromRecord", String.valueOf(fromRecord))
            .param("pageSize", String.valueOf(pageSize))
            .contentType(MediaType.APPLICATION_JSON)
            .content(queryJson));
  }

  // ---------------------------------------------------------------------------------------------
  // Behavior: which concepts a page holds, and the total
  // ---------------------------------------------------------------------------------------------

  /**
   * Test a page from a record returns the matches at those positions: records 1-2 of Breast and its
   * children are the second and third of all the matches.
   *
   * @throws Exception the exception
   */
  @Test
  public void testPageFromRecordReturnsMatchesAtThosePositions() throws Exception {
    final int fromRecord = 1;
    final int pageSize = 2;

    final List<String> allCodes = fetchCodes(BREAST_AND_CHILDREN_QUERY);
    final List<String> pageCodes =
        fetchCodesOnPage(BREAST_AND_CHILDREN_QUERY, fromRecord, pageSize);

    assertThat(pageCodes).isEqualTo(allCodes.subList(fromRecord, fromRecord + pageSize));
  }

  /**
   * Test a page from a record past the last match returns no concepts, but still the total.
   *
   * @throws Exception the exception
   */
  @Test
  public void testPageFromRecordPastLastMatchReturnsNoConcepts() throws Exception {
    final int pastLastMatch = fetchCodes(BREAST_AND_CHILDREN_QUERY).size();

    final ConceptResultList results = fetchPage(BREAST_AND_CHILDREN_QUERY, pastLastMatch, 10);

    assertThat(results.getConcepts()).isEmpty();
    assertThat(results.getTotal()).isEqualTo(pastLastMatch);
  }

  /**
   * Test the total counts every match past OpenSearch's default limit of 10,000, as legacy search
   * does: Disease, Disorder or Finding has more descendants than that.
   *
   * @throws Exception the exception
   */
  @Test
  public void testTotalCountsMatchesPastCountedHitLimit() throws Exception {
    final long countedHitLimit = 10_000L;

    final ConceptResultList results = fetchPage(DISEASE_DESCENDANTS_QUERY, 0, 10);

    assertThat(results.getTotal()).isGreaterThan(countedHitLimit);
  }

  // ---------------------------------------------------------------------------------------------
  // fromRecord: optional, at least MIN_FROM_RECORD
  // ---------------------------------------------------------------------------------------------

  /**
   * Test fromRecord is optional: a search without it is accepted.
   *
   * @throws Exception the exception
   */
  @Test
  public void testWithoutFromRecordReturnsOk() throws Exception {
    mvc.perform(
            post(QUERY_URL, TERMINOLOGY)
                .param("pageSize", String.valueOf(PAGE_OF_TEN))
                .contentType(MediaType.APPLICATION_JSON)
                .content(BREAST_AND_CHILDREN_QUERY))
        .andExpect(status().isOk());
  }

  /**
   * Test the first record, the smallest fromRecord allowed, is accepted.
   *
   * @throws Exception the exception
   */
  @Test
  public void testFromRecordAtMinimumReturnsOk() throws Exception {
    postQueryPage(
            BREAST_AND_CHILDREN_QUERY,
            SearchCriteriaWithoutTerminology.MIN_FROM_RECORD,
            PAGE_OF_TEN)
        .andExpect(status().isOk());
  }

  /**
   * Test an ordinary fromRecord, well above the smallest allowed, is accepted.
   *
   * @throws Exception the exception
   */
  @Test
  public void testFromRecordAboveMinimumReturnsOk() throws Exception {
    final int typicalFromRecord = 20;

    postQueryPage(BREAST_AND_CHILDREN_QUERY, typicalFromRecord, PAGE_OF_TEN)
        .andExpect(status().isOk());
  }

  /**
   * Test a negative fromRecord is rejected as a bad request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testNegativeFromRecordReturnsBadRequest() throws Exception {
    postQueryPage(BREAST_AND_CHILDREN_QUERY, -1, 10).andExpect(status().isBadRequest());
  }

  // ---------------------------------------------------------------------------------------------
  // pageSize: optional, MIN_PAGE_SIZE to MAX_PAGE_SIZE
  // ---------------------------------------------------------------------------------------------

  /**
   * Test pageSize is optional: a search without it is accepted.
   *
   * @throws Exception the exception
   */
  @Test
  public void testWithoutPageSizeReturnsOk() throws Exception {
    mvc.perform(
            post(QUERY_URL, TERMINOLOGY)
                .param(
                    "fromRecord", String.valueOf(SearchCriteriaWithoutTerminology.MIN_FROM_RECORD))
                .contentType(MediaType.APPLICATION_JSON)
                .content(BREAST_AND_CHILDREN_QUERY))
        .andExpect(status().isOk());
  }

  /**
   * Test the smallest page size allowed is accepted.
   *
   * @throws Exception the exception
   */
  @Test
  public void testPageSizeAtMinimumReturnsOk() throws Exception {
    postQueryPage(BREAST_AND_CHILDREN_QUERY, 0, SearchCriteriaWithoutTerminology.MIN_PAGE_SIZE)
        .andExpect(status().isOk());
  }

  /**
   * Test the largest page size allowed is accepted.
   *
   * @throws Exception the exception
   */
  @Test
  public void testPageSizeAtMaximumReturnsOk() throws Exception {
    postQueryPage(BREAST_AND_CHILDREN_QUERY, 0, SearchCriteriaWithoutTerminology.MAX_PAGE_SIZE)
        .andExpect(status().isOk());
  }

  /**
   * Test an ordinary page size, between the smallest and largest allowed, is accepted.
   *
   * @throws Exception the exception
   */
  @Test
  public void testPageSizeBetweenMinimumAndMaximumReturnsOk() throws Exception {
    final int typicalPageSize = 50;

    postQueryPage(BREAST_AND_CHILDREN_QUERY, 0, typicalPageSize).andExpect(status().isOk());
  }

  /**
   * Test a page size below the smallest allowed is rejected as a bad request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testPageSizeBelowMinimumReturnsBadRequest() throws Exception {
    final int pageSizeBelowMinimum = SearchCriteriaWithoutTerminology.MIN_PAGE_SIZE - 1;

    postQueryPage(BREAST_AND_CHILDREN_QUERY, 0, pageSizeBelowMinimum)
        .andExpect(status().isBadRequest());
  }

  /**
   * Test a page size above the largest allowed is rejected as a bad request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testPageSizeAboveMaximumReturnsBadRequest() throws Exception {
    final int pageSizeAboveMaximum = SearchCriteriaWithoutTerminology.MAX_PAGE_SIZE + 1;

    postQueryPage(BREAST_AND_CHILDREN_QUERY, 0, pageSizeAboveMaximum)
        .andExpect(status().isBadRequest());
  }
}
