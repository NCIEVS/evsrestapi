package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * Tests the HasAncestor query node, which matches the concepts strictly below a target concept,
 * through the query endpoint.
 *
 * <p>The tests check what holds as the terminology's data changes: results equal what the REST
 * endpoints return for the same question (the {@code descendantOf} and {@code ancestor} search
 * parameters, a concept's children), a higher {@code maxLevel} never finds fewer, and names find
 * what codes find. The rules on {@code target} and {@code maxLevel} belong to {@code
 * HasHierarchyRelative}, which HasDescendant shares, so they're tested once, here.
 */
public class SearchControllerHasAncestorTests extends AbstractSearchControllerHierarchyQueryTests {

  /** The node type. */
  private static final String HAS_ANCESTOR = "HasAncestor";

  /** The target's code: Breast Carcinoma, with 23 children and 323 concepts below it. */
  private static final String TARGET_CODE = BREAST_CARCINOMA;

  /** A target name, one lowercase word of Breast's name. */
  private static final String TARGET_NAME = "breast";

  /** A two-word name, which matches no target: a target name matches one word of a name. */
  private static final String MULTI_WORD_TARGET_NAME = "Breast Carcinoma";

  /** A code no concept has. */
  private static final String UNKNOWN_TARGET_CODE = "C9999999";

  /** The smallest maxLevel allowed: direct children. */
  private static final int MIN_MAX_LEVEL = 1;

  /** A maxLevel between the smallest and any distance: children and grandchildren. */
  private static final int BETWEEN_MAX_LEVEL = 2;

  /** A maxLevel below the smallest allowed. */
  private static final int BELOW_MIN_MAX_LEVEL = 0;

  /** No maxLevel: any distance below the target. */
  private static final Integer ANY_LEVEL = null;

  /** The REST search parameter for the concepts below a code, not counting the code. */
  private static final String DESCENDANT_OF_PARAMETER = "descendantOf";

  /** The REST search parameter for a code and the concepts below it. */
  private static final String ANCESTOR_PARAMETER = "ancestor";

  /** The first record of a search. */
  private static final int FIRST_RECORD = 0;

  /** A page size for these tests. */
  private static final int SMALL_PAGE_SIZE = 10;

  /** The query for every concept below the target, by code. */
  private static final String BY_CODE_QUERY =
      getHierarchyQuery(HAS_ANCESTOR, TARGET_CODE, ANY_LEVEL);

  // ---------------------------------------------------------------------------------------------
  // target and maxLevel: a concept's code or name; maxLevel optional, at least 1
  // ---------------------------------------------------------------------------------------------

  /**
   * Test HasAncestor by target code returns the same concepts as the REST {@code descendantOf}
   * parameter, apart from the target: {@code descendantOf} returns the target too.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorByCodeMatchesDescendantOfWithoutTarget() throws Exception {
    final List<String> codes = fetchCodes(BY_CODE_QUERY);
    final Set<String> descendantOfCodes =
        fetchRestSearchCodes(DESCENDANT_OF_PARAMETER, TARGET_CODE);
    descendantOfCodes.remove(TARGET_CODE);

    assertThat(codes).containsExactlyInAnyOrderElementsOf(descendantOfCodes);
  }

  /**
   * Test HasAncestor leaves out the target itself: a concept isn't its own ancestor.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorExcludesTarget() throws Exception {
    final List<String> codes = fetchCodes(BY_CODE_QUERY);

    assertThat(codes).isNotEmpty().doesNotContain(TARGET_CODE);
  }

  /**
   * Test HasAncestor with maxLevel 1, the smallest allowed, returns exactly the target's children.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithMaxLevelOneReturnsChildren() throws Exception {
    final String childrenQuery = getHierarchyQuery(HAS_ANCESTOR, TARGET_CODE, MIN_MAX_LEVEL);

    final List<String> codes = fetchCodes(childrenQuery);

    assertThat(codes).containsExactlyInAnyOrderElementsOf(fetchChildCodes(TARGET_CODE));
  }

  /**
   * Test HasAncestor with a higher maxLevel returns every concept found with a lower one: maxLevel
   * 1 within maxLevel 2, within any distance.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithHigherMaxLevelReturnsEveryConceptFoundWithLower()
      throws Exception {
    final List<String> minLevelCodes =
        fetchCodes(getHierarchyQuery(HAS_ANCESTOR, TARGET_CODE, MIN_MAX_LEVEL));
    final List<String> betweenLevelCodes =
        fetchCodes(getHierarchyQuery(HAS_ANCESTOR, TARGET_CODE, BETWEEN_MAX_LEVEL));
    final List<String> anyLevelCodes = fetchCodes(BY_CODE_QUERY);

    assertThat(betweenLevelCodes).hasSizeGreaterThan(minLevelCodes.size());
    assertThat(betweenLevelCodes).containsAll(minLevelCodes);
    assertThat(anyLevelCodes).containsAll(betweenLevelCodes);
  }

  /**
   * Test HasAncestor by a one-word lowercase target name returns every concept found by the code.
   * It can return more: "breast" also matches Male Breast, Female Breast, and others.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorByNameReturnsEveryConceptFoundByCode() throws Exception {
    final String byNameQuery = getHierarchyQuery(HAS_ANCESTOR, TARGET_NAME, MIN_MAX_LEVEL);

    final List<String> byNameCodes = fetchCodes(byNameQuery);

    assertThat(byNameCodes).containsAll(BREAST_CHILDREN);
  }

  /**
   * Test an Or of Exact and HasAncestor on the same code returns the same concepts as the REST
   * {@code ancestor} parameter: the code and everything below it. This is how a client asks for a
   * subtree now that HasAncestorOrIs is gone.
   *
   * @throws Exception the exception
   */
  @Test
  public void testOrExactAndHasAncestorMatchesRestAncestor() throws Exception {
    final String subtreeQuery =
        "{\"type\": \"Or\", \"children\": [{\"type\": \"Exact\", \"term\": \""
            + TARGET_CODE
            + "\"}, "
            + BY_CODE_QUERY
            + "]}";

    final List<String> codes = fetchCodes(subtreeQuery);
    final Set<String> ancestorCodes = fetchRestSearchCodes(ANCESTOR_PARAMETER, TARGET_CODE);

    assertThat(codes).containsExactlyInAnyOrderElementsOf(ancestorCodes);
  }

  // ---------------------------------------------------------------------------------------------
  // target matching no concept: 400 naming the target
  // ---------------------------------------------------------------------------------------------

  /** Test HasAncestor with a target code no concept has is rejected as a bad request. */
  @Test
  public void testHasAncestorWithUnknownTargetReturnsBadRequest() {
    final ResponseEntity<String> response = exchangeTargetQuery(UNKNOWN_TARGET_CODE);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
  }

  /** Test HasAncestor with an unknown target gets an error naming it. */
  @Test
  public void testHasAncestorWithUnknownTargetErrorNamesTarget() {
    final String message = getErrorMessage(exchangeTargetQuery(UNKNOWN_TARGET_CODE));

    assertThat(message).contains(UNKNOWN_TARGET_CODE);
  }

  /**
   * Test HasAncestor with a target name of more than one word is rejected as a bad request: a
   * target name matches one word of a concept's name, so it matches no concept.
   */
  @Test
  public void testHasAncestorWithMultiWordTargetNameReturnsBadRequest() {
    final ResponseEntity<String> response = exchangeTargetQuery(MULTI_WORD_TARGET_NAME);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
  }

  /**
   * Test an unknown target inside an And is rejected too: logical nodes check their children's
   * targets.
   */
  @Test
  public void testHasAncestorWithUnknownTargetInAndReturnsBadRequest() {
    final String unknownTargetInAndQuery =
        "{\"type\": \"And\", \"children\": ["
            + getHierarchyQuery(HAS_ANCESTOR, UNKNOWN_TARGET_CODE, ANY_LEVEL)
            + "]}";

    final ResponseEntity<String> response =
        exchangeQuery(unknownTargetInAndQuery, FIRST_RECORD, SMALL_PAGE_SIZE);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
  }

  // ---------------------------------------------------------------------------------------------
  // maxLevel below 1: 400 naming the field
  // ---------------------------------------------------------------------------------------------

  /**
   * Test HasAncestor with maxLevel 0, below the smallest allowed, is rejected as a bad request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithMaxLevelBelowMinimumReturnsBadRequest() throws Exception {
    final String belowMinimumQuery = getHierarchyQuery(HAS_ANCESTOR, BREAST, BELOW_MIN_MAX_LEVEL);

    postQuery(belowMinimumQuery).andExpect(status().isBadRequest());
  }

  /** Test HasAncestor with maxLevel 0 gets an error naming the maxLevel field. */
  @Test
  public void testHasAncestorWithMaxLevelBelowMinimumErrorNamesField() {
    final String belowMinimumQuery = getHierarchyQuery(HAS_ANCESTOR, BREAST, BELOW_MIN_MAX_LEVEL);

    final String message =
        getErrorMessage(exchangeQuery(belowMinimumQuery, FIRST_RECORD, SMALL_PAGE_SIZE));

    assertThat(message).contains("maxLevel");
  }

  /**
   * Test HasAncestor with maxLevel given as a word instead of a number is rejected as a bad
   * request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithNonNumericMaxLevelReturnsBadRequest() throws Exception {
    final String nonNumericQuery =
        """
        {"type": "HasAncestor", "target": "C12971", "maxLevel": "one"}
        """;

    postQuery(nonNumericQuery).andExpect(status().isBadRequest());
  }

  // ---------------------------------------------------------------------------------------------
  // Rejected
  // ---------------------------------------------------------------------------------------------

  /**
   * Test HasAncestor without a type is rejected as a bad request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithoutTypeReturnsBadRequest() throws Exception {
    final String withoutTypeQuery =
        """
        {"target": "C12971"}
        """;

    postQuery(withoutTypeQuery).andExpect(status().isBadRequest());
  }

  /**
   * Test HasAncestor without a target is rejected as a bad request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithoutTargetReturnsBadRequest() throws Exception {
    final String withoutTargetQuery =
        """
        {"type": "HasAncestor", "maxLevel": 1}
        """;

    postQuery(withoutTargetQuery).andExpect(status().isBadRequest());
  }

  /** Test HasAncestor without a target gets an error naming the target field. */
  @Test
  public void testHasAncestorWithoutTargetErrorNamesField() {
    final String withoutTargetQuery = "{\"type\": \"HasAncestor\", \"maxLevel\": 1}";

    final String message =
        getErrorMessage(exchangeQuery(withoutTargetQuery, FIRST_RECORD, SMALL_PAGE_SIZE));

    assertThat(message).contains("target");
  }

  /**
   * Test HasAncestor with a null target is rejected as a bad request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithNullTargetReturnsBadRequest() throws Exception {
    final String nullTargetQuery =
        """
        {"type": "HasAncestor", "target": null}
        """;

    postQuery(nullTargetQuery).andExpect(status().isBadRequest());
  }

  /**
   * Test HasAncestor with the target given as a query instead of a name or code is rejected as a
   * bad request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithTargetGivenAsQueryReturnsBadRequest() throws Exception {
    final String targetAsQueryQuery =
        """
        {"type": "HasAncestor", "target": {"type": "Exact", "term": "C12971"}}
        """;

    postQuery(targetAsQueryQuery).andExpect(status().isBadRequest());
  }

  /**
   * Test HasAncestor with a field it doesn't have is rejected as a bad request, e.g. the REST
   * search's includeSelf.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithUnknownFieldReturnsBadRequest() throws Exception {
    final String unknownFieldQuery =
        """
        {"type": "HasAncestor", "target": "C12971", "includeSelf": true}
        """;

    postQuery(unknownFieldQuery).andExpect(status().isBadRequest());
  }

  // ---------------------------------------------------------------------------------------------
  // Helpers
  // ---------------------------------------------------------------------------------------------

  /**
   * Posts a HasAncestor query with the target and no maxLevel over real HTTP.
   *
   * @param target the target code or name
   * @return the response
   */
  private ResponseEntity<String> exchangeTargetQuery(final String target) {
    return exchangeQuery(
        getHierarchyQuery(HAS_ANCESTOR, target, ANY_LEVEL), FIRST_RECORD, SMALL_PAGE_SIZE);
  }
}
