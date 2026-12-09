package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Tests the HasAncestor query node, which matches a target concept and the concepts below it,
 * through the query endpoint.
 *
 * <p>The tests check what holds as the terminology's data changes: results equal what the REST
 * endpoints return for the same question (the {@code descendantOf} and {@code ancestor} search
 * parameters, a concept's children), a higher {@code maxLevel} never finds fewer, and names find
 * what codes find. The input tests check which {@code target} and {@code maxLevel} values are
 * accepted, rejected, or match nothing, in the same way as {@link
 * SearchControllerHasDescendantTests}. The node always matches the target itself; to leave a target
 * code out, it's combined with And and Not.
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

  /** The target name capitalized, which matches no target: a target name is lowercase. */
  private static final String WRONG_CASE_TARGET_NAME = "Breast";

  /** The target code in lowercase, which matches no target: codes are case-sensitive. */
  private static final String LOWERCASE_TARGET_CODE = TARGET_CODE.toLowerCase(Locale.ROOT);

  /** An empty target, which matches no concept. */
  private static final String EMPTY_TARGET = "";

  /** A code no concept has. */
  private static final String UNKNOWN_TARGET_CODE = "C9999999";

  /** The smallest maxLevel allowed: direct children. */
  private static final int MIN_MAX_LEVEL = 1;

  /** A maxLevel between the smallest and any distance: children and grandchildren. */
  private static final int BETWEEN_MAX_LEVEL = 2;

  /** A maxLevel below the smallest allowed. */
  private static final int BELOW_MIN_MAX_LEVEL = 0;

  /**
   * The largest maxLevel a number can hold. HasAncestor rejects it: one target at this many levels
   * needs more depth tokens than a query may hold.
   */
  private static final int LARGEST_MAX_LEVEL = Integer.MAX_VALUE;

  /** A maxLevel too large to be a whole number the API reads. */
  private static final long BEYOND_INTEGER_MAX_LEVEL = (long) Integer.MAX_VALUE + 1;

  /** No maxLevel: any distance below the target. */
  private static final Integer ANY_LEVEL = null;

  /** The REST search parameter for a code and the concepts below it, by default. */
  private static final String DESCENDANT_OF_PARAMETER = "descendantOf";

  /** The REST search parameter for a code and the concepts below it. */
  private static final String ANCESTOR_PARAMETER = "ancestor";

  /** The first record of a search. */
  private static final int FIRST_RECORD = 0;

  /** A page size for these tests. */
  private static final int SMALL_PAGE_SIZE = 10;

  /** The query for the target and every concept below it, by code. */
  private static final String BY_CODE_QUERY =
      getHierarchyQuery(HAS_ANCESTOR, TARGET_CODE, ANY_LEVEL);

  /** The query for every concept below the target, by code, leaving the target out. */
  private static final String BY_CODE_WITHOUT_TARGET_QUERY =
      getWithoutConceptQuery(BY_CODE_QUERY, TARGET_CODE);

  // ---------------------------------------------------------------------------------------------
  // target and maxLevel: a concept's code or name; maxLevel optional, at least 1
  // ---------------------------------------------------------------------------------------------

  /**
   * Test HasAncestor by target code returns the same concepts as the REST {@code descendantOf}
   * parameter: the target and everything below it.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorByCodeMatchesDescendantOf() throws Exception {
    final List<String> codes = fetchCodes(BY_CODE_QUERY);
    final Set<String> descendantOfCodes =
        fetchRestSearchCodes(DESCENDANT_OF_PARAMETER, TARGET_CODE);

    assertThat(codes).containsExactlyInAnyOrderElementsOf(descendantOfCodes);
  }

  /**
   * Test HasAncestor returns the target itself.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorIncludesTargetByDefault() throws Exception {
    final List<String> codes = fetchCodes(BY_CODE_QUERY);

    assertThat(codes).contains(TARGET_CODE);
  }

  /**
   * Test HasAncestor with maxLevel 1, the smallest allowed, returns the target and its children.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithMaxLevelOneReturnsTargetAndChildren() throws Exception {
    final String childrenQuery = getHierarchyQuery(HAS_ANCESTOR, TARGET_CODE, MIN_MAX_LEVEL);
    final Set<String> targetAndChildCodes = fetchChildCodes(TARGET_CODE);
    targetAndChildCodes.add(TARGET_CODE);

    final List<String> codes = fetchCodes(childrenQuery);

    assertThat(codes).containsExactlyInAnyOrderElementsOf(targetAndChildCodes);
  }

  /**
   * Test HasAncestor with maxLevel 1, leaving the target out with And and Not, returns exactly the
   * target's children.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithMaxLevelOneWithoutTargetReturnsChildren() throws Exception {
    final String childrenQuery =
        getWithoutConceptQuery(
            getHierarchyQuery(HAS_ANCESTOR, TARGET_CODE, MIN_MAX_LEVEL), TARGET_CODE);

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
   * Test HasAncestor returns the same concepts as the REST {@code ancestor} parameter: the code and
   * everything below it.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorMatchesRestAncestor() throws Exception {
    final List<String> codes = fetchCodes(BY_CODE_QUERY);
    final Set<String> ancestorCodes = fetchRestSearchCodes(ANCESTOR_PARAMETER, TARGET_CODE);

    assertThat(codes).containsExactlyInAnyOrderElementsOf(ancestorCodes);
  }

  /**
   * Test HasAncestor without a maxLevel is accepted: maxLevel is optional.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithoutMaxLevelReturnsOk() throws Exception {
    postQuery(BY_CODE_QUERY).andExpect(status().isOk());
  }

  /**
   * Test HasAncestor with maxLevel 2, above the smallest allowed, is accepted.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithMaxLevelAboveMinimumReturnsOk() throws Exception {
    final String aboveMinimumQuery =
        getHierarchyQuery(HAS_ANCESTOR, TARGET_CODE, BETWEEN_MAX_LEVEL);

    postQuery(aboveMinimumQuery).andExpect(status().isOk());
  }

  /**
   * Test HasAncestor with a null maxLevel returns the same concepts as without one.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithNullMaxLevelReturnsSameConceptsAsOmitted() throws Exception {
    final String nullMaxLevelQuery =
        """
        {"type": "HasAncestor", "target": "C4872", "maxLevel": null}
        """;

    final List<String> codes = fetchCodes(nullMaxLevelQuery);

    assertThat(codes).containsExactlyInAnyOrderElementsOf(fetchCodes(BY_CODE_QUERY));
  }

  // ---------------------------------------------------------------------------------------------
  // leaving the target out: And with a Not of an Exact on the target code
  // ---------------------------------------------------------------------------------------------

  /**
   * Test HasAncestor combined with Not of an Exact on the target code leaves the target out.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithoutTargetExcludesTarget() throws Exception {
    final List<String> codes = fetchCodes(BY_CODE_WITHOUT_TARGET_QUERY);

    assertThat(codes).isNotEmpty().doesNotContain(TARGET_CODE);
  }

  /**
   * Test HasAncestor combined with Not of an Exact on the target code returns everything
   * HasAncestor alone returns except the target.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithoutTargetReturnsEverythingElse() throws Exception {
    final List<String> everythingElseCodes = new ArrayList<>(fetchCodes(BY_CODE_QUERY));
    everythingElseCodes.remove(TARGET_CODE);

    final List<String> codes = fetchCodes(BY_CODE_WITHOUT_TARGET_QUERY);

    assertThat(codes).containsExactlyInAnyOrderElementsOf(everythingElseCodes);
  }

  // ---------------------------------------------------------------------------------------------
  // target matching no concept: no results
  // ---------------------------------------------------------------------------------------------

  /**
   * Test HasAncestor with a target code no concept has returns no concepts.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithUnknownTargetReturnsNoConcepts() throws Exception {
    final List<String> codes =
        fetchCodes(getHierarchyQuery(HAS_ANCESTOR, UNKNOWN_TARGET_CODE, ANY_LEVEL));

    assertThat(codes).isEmpty();
  }

  /**
   * Test HasAncestor with a target name of more than one word returns no concepts: a target name
   * matches one word of a concept's name, so it matches no concept.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithMultiWordTargetNameReturnsNoConcepts() throws Exception {
    final List<String> codes =
        fetchCodes(getHierarchyQuery(HAS_ANCESTOR, MULTI_WORD_TARGET_NAME, ANY_LEVEL));

    assertThat(codes).isEmpty();
  }

  /**
   * Test HasAncestor with a target name in the wrong case returns no concepts: a target name is one
   * lowercase word.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithTargetNameInWrongCaseReturnsNoConcepts() throws Exception {
    final List<String> codes =
        fetchCodes(getHierarchyQuery(HAS_ANCESTOR, WRONG_CASE_TARGET_NAME, ANY_LEVEL));

    assertThat(codes).isEmpty();
  }

  /**
   * Test HasAncestor with the target code in lowercase returns no concepts: codes are
   * case-sensitive.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithLowercaseTargetCodeReturnsNoConcepts() throws Exception {
    final List<String> codes =
        fetchCodes(getHierarchyQuery(HAS_ANCESTOR, LOWERCASE_TARGET_CODE, ANY_LEVEL));

    assertThat(codes).isEmpty();
  }

  /**
   * Test HasAncestor with an empty target returns no concepts.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithEmptyTargetReturnsNoConcepts() throws Exception {
    final List<String> codes = fetchCodes(getHierarchyQuery(HAS_ANCESTOR, EMPTY_TARGET, ANY_LEVEL));

    assertThat(codes).isEmpty();
  }

  /**
   * Test HasAncestor with an unknown target inside an And returns no concepts: the And matches only
   * what every child matches.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithUnknownTargetInAndReturnsNoConcepts() throws Exception {
    final String unknownTargetInAndQuery =
        getLogicalQuery(
            AND, getHierarchyQuery(HAS_ANCESTOR, UNKNOWN_TARGET_CODE, ANY_LEVEL), TARGET_CODE);

    final List<String> codes = fetchCodes(unknownTargetInAndQuery);

    assertThat(codes).isEmpty();
  }

  /**
   * Test HasAncestor with an unknown target inside an Or returns only what the other child matches.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithUnknownTargetInOrReturnsOtherChildMatches() throws Exception {
    final String unknownTargetInOrQuery =
        getLogicalQuery(
            OR, getHierarchyQuery(HAS_ANCESTOR, UNKNOWN_TARGET_CODE, ANY_LEVEL), TARGET_CODE);

    final List<String> codes = fetchCodes(unknownTargetInOrQuery);

    assertThat(codes).containsExactly(TARGET_CODE);
  }

  // ---------------------------------------------------------------------------------------------
  // maxLevel out of range: 400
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

  /**
   * Test HasAncestor with the largest maxLevel a number can hold is rejected as a bad request: one
   * target at that many levels needs more depth tokens than a query may hold.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithLargestMaxLevelReturnsBadRequest() throws Exception {
    final String largestMaxLevelQuery =
        getHierarchyQuery(HAS_ANCESTOR, TARGET_CODE, LARGEST_MAX_LEVEL);

    postQuery(largestMaxLevelQuery).andExpect(status().isBadRequest());
  }

  /** Test HasAncestor with the largest maxLevel gets an error naming maxLevel. */
  @Test
  public void testHasAncestorWithLargestMaxLevelErrorNamesField() {
    final String largestMaxLevelQuery =
        getHierarchyQuery(HAS_ANCESTOR, TARGET_CODE, LARGEST_MAX_LEVEL);

    final String message =
        getErrorMessage(exchangeQuery(largestMaxLevelQuery, FIRST_RECORD, SMALL_PAGE_SIZE));

    assertThat(message).contains("maxLevel");
  }

  /**
   * Test HasAncestor with a maxLevel too large to be a whole number the API reads is rejected as a
   * bad request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithMaxLevelBeyondIntegerRangeReturnsBadRequest() throws Exception {
    final String beyondRangeQuery =
        "{\"type\": \"HasAncestor\", \"target\": \"C4872\", \"maxLevel\": "
            + BEYOND_INTEGER_MAX_LEVEL
            + "}";

    postQuery(beyondRangeQuery).andExpect(status().isBadRequest());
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
   * Test HasAncestor with the target given as a list instead of a name or code is rejected as a bad
   * request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithTargetGivenAsListReturnsBadRequest() throws Exception {
    final String targetAsListQuery =
        """
        {"type": "HasAncestor", "target": ["C12971"]}
        """;

    postQuery(targetAsListQuery).andExpect(status().isBadRequest());
  }

  /**
   * Test HasAncestor with a field it doesn't have is rejected as a bad request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasAncestorWithUnknownFieldReturnsBadRequest() throws Exception {
    final String unknownFieldQuery =
        """
        {"type": "HasAncestor", "target": "C12971", "includeSelf": false}
        """;

    postQuery(unknownFieldQuery).andExpect(status().isBadRequest());
  }
}
