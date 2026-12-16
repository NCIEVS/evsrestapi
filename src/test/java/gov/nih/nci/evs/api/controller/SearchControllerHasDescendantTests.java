package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Tests the HasDescendant query node, which matches a target concept and the concepts above it,
 * through the query endpoint.
 *
 * <p>The tests check what holds as the terminology's data changes: results equal the concepts on
 * the target's paths to the root, or its parents, from the REST endpoints, a higher {@code
 * maxLevel} never finds fewer, and names find what codes find. The input tests check which {@code
 * target} and {@code maxLevel} values are accepted, rejected, or match nothing, in the same way as
 * {@link SearchControllerHasAncestorTests}. HasDescendant finds its results two ways, a query on
 * the stored descendants without {@code maxLevel} and a lookup of the target's paths with it, so an
 * unknown target and leaving the target out are tested both ways.
 */
public class SearchControllerHasDescendantTests
    extends AbstractSearchControllerHierarchyQueryTests {

  /** The node type. */
  private static final String HAS_DESCENDANT = "HasDescendant";

  /** The target's code: Breast Carcinoma, with 13 concepts on its 5 paths to the root. */
  private static final String TARGET_CODE = BREAST_CARCINOMA;

  /**
   * A target with more than one parent: Metastatic Breast Carcinoma in the Central Nervous System,
   * with 2 parents and 37 paths to the root.
   */
  private static final String POLYHIERARCHY_TARGET_CODE = "C133501";

  /** A target name, one lowercase word of Female Breast's name. */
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

  /** The smallest maxLevel allowed: direct parents. */
  private static final int MIN_MAX_LEVEL = 1;

  /** A maxLevel between the smallest and any distance: parents and grandparents. */
  private static final int BETWEEN_MAX_LEVEL = 2;

  /** A maxLevel below the smallest allowed. */
  private static final int BELOW_MIN_MAX_LEVEL = 0;

  /**
   * The largest maxLevel a number can hold. HasDescendant accepts it: no path to the root is that
   * long, so it finds the same concepts as no maxLevel.
   */
  private static final int LARGEST_MAX_LEVEL = Integer.MAX_VALUE;

  /** A maxLevel too large to be a whole number the API reads. */
  private static final long BEYOND_INTEGER_MAX_LEVEL = (long) Integer.MAX_VALUE + 1;

  /** No maxLevel: any distance above the target. */
  private static final Integer ANY_LEVEL = null;

  /** The first record of a search. */
  private static final int FIRST_RECORD = 0;

  /** A page size for these tests. */
  private static final int SMALL_PAGE_SIZE = 10;

  /**
   * The root of the disease hierarchy, on the target's paths to the root: Disease, Disorder or
   * Finding. Its 50,000+ descendants' names are too long for OpenSearch to highlight.
   */
  private static final String DISEASE_DISORDER_OR_FINDING = "C7057";

  /** The smallest include that asks for highlights. */
  private static final String HIGHLIGHTS_INCLUDE = "minimal,highlights";

  /** The highlight tag OpenSearch puts before a matched term. */
  private static final String HIGHLIGHT_START_TAG = "<em>";

  /** The query for the target and every concept above it, by code. */
  private static final String BY_CODE_QUERY =
      getHierarchyQuery(HAS_DESCENDANT, TARGET_CODE, ANY_LEVEL);

  // ---------------------------------------------------------------------------------------------
  // target and maxLevel: a concept's code or name; maxLevel optional, at least 1
  // ---------------------------------------------------------------------------------------------

  /**
   * Test HasDescendant by target code returns exactly the concepts on the target's paths to the
   * root, including the target.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantByCodeReturnsConceptsOnPathsToRoot() throws Exception {
    final List<String> codes =
        fetchCodes(getHierarchyQuery(HAS_DESCENDANT, TARGET_CODE, ANY_LEVEL));

    assertThat(codes).containsExactlyInAnyOrderElementsOf(fetchPathCodes(TARGET_CODE));
  }

  /**
   * Test HasDescendant on a target with more than one parent returns the concepts on every one of
   * its paths to the root, including the target.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantPolyhierarchyReturnsEveryPathAncestor() throws Exception {
    final List<String> codes =
        fetchCodes(getHierarchyQuery(HAS_DESCENDANT, POLYHIERARCHY_TARGET_CODE, ANY_LEVEL));

    assertThat(codes)
        .containsExactlyInAnyOrderElementsOf(fetchPathCodes(POLYHIERARCHY_TARGET_CODE));
  }

  /**
   * Test HasDescendant with maxLevel 1, the smallest allowed, returns the target and its parents.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithMaxLevelOneReturnsTargetAndParents() throws Exception {
    final Set<String> targetAndParentCodes = fetchParentCodes(POLYHIERARCHY_TARGET_CODE);
    targetAndParentCodes.add(POLYHIERARCHY_TARGET_CODE);

    final List<String> codes =
        fetchCodes(getHierarchyQuery(HAS_DESCENDANT, POLYHIERARCHY_TARGET_CODE, MIN_MAX_LEVEL));

    assertThat(codes).containsExactlyInAnyOrderElementsOf(targetAndParentCodes);
  }

  /**
   * Test HasDescendant with maxLevel 1, leaving the target out with And and Not, returns exactly
   * the target's parents. With maxLevel the node looks the target's paths up.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithMaxLevelOneWithoutTargetReturnsParents() throws Exception {
    final String parentsQuery =
        getWithoutConceptQuery(
            getHierarchyQuery(HAS_DESCENDANT, POLYHIERARCHY_TARGET_CODE, MIN_MAX_LEVEL),
            POLYHIERARCHY_TARGET_CODE);

    final List<String> codes = fetchCodes(parentsQuery);

    assertThat(codes)
        .containsExactlyInAnyOrderElementsOf(fetchParentCodes(POLYHIERARCHY_TARGET_CODE));
  }

  /**
   * Test HasDescendant with no maxLevel, leaving the target out with And and Not, returns the
   * concepts on the target's paths to the root, not counting the target. Without maxLevel the node
   * queries the stored descendants.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithoutTargetReturnsPathConceptsWithoutTarget() throws Exception {
    final Set<String> pathCodesWithoutTarget = fetchPathCodes(TARGET_CODE);
    pathCodesWithoutTarget.remove(TARGET_CODE);

    final List<String> codes =
        fetchCodes(
            getWithoutConceptQuery(
                getHierarchyQuery(HAS_DESCENDANT, TARGET_CODE, ANY_LEVEL), TARGET_CODE));

    assertThat(codes).containsExactlyInAnyOrderElementsOf(pathCodesWithoutTarget);
  }

  /**
   * Test HasDescendant with a higher maxLevel returns every concept found with a lower one:
   * maxLevel 1 within maxLevel 2, within any distance.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithHigherMaxLevelReturnsEveryConceptFoundWithLower()
      throws Exception {
    final List<String> minLevelCodes =
        fetchCodes(getHierarchyQuery(HAS_DESCENDANT, POLYHIERARCHY_TARGET_CODE, MIN_MAX_LEVEL));
    final List<String> betweenLevelCodes =
        fetchCodes(getHierarchyQuery(HAS_DESCENDANT, POLYHIERARCHY_TARGET_CODE, BETWEEN_MAX_LEVEL));
    final List<String> anyLevelCodes =
        fetchCodes(getHierarchyQuery(HAS_DESCENDANT, POLYHIERARCHY_TARGET_CODE, ANY_LEVEL));

    assertThat(betweenLevelCodes).hasSizeGreaterThan(minLevelCodes.size());
    assertThat(betweenLevelCodes).containsAll(minLevelCodes);
    assertThat(anyLevelCodes).containsAll(betweenLevelCodes);
  }

  /**
   * Test HasDescendant by a one-word lowercase target name returns every concept found by the code:
   * "breast" matches Female Breast, so it and its only parent, Breast, are among the results.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantByNameReturnsEveryConceptFoundByCode() throws Exception {
    final List<String> byNameCodes =
        fetchCodes(getHierarchyQuery(HAS_DESCENDANT, TARGET_NAME, MIN_MAX_LEVEL));
    final List<String> byCodeCodes =
        fetchCodes(getHierarchyQuery(HAS_DESCENDANT, FEMALE_BREAST, MIN_MAX_LEVEL));

    assertThat(byCodeCodes).containsExactlyInAnyOrder(FEMALE_BREAST, BREAST);
    assertThat(byNameCodes).containsAll(byCodeCodes);
  }

  /**
   * Test HasDescendant without a maxLevel is accepted: maxLevel is optional.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithoutMaxLevelReturnsOk() throws Exception {
    postQuery(BY_CODE_QUERY).andExpect(status().isOk());
  }

  /**
   * Test HasDescendant with maxLevel 2, above the smallest allowed, is accepted.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithMaxLevelAboveMinimumReturnsOk() throws Exception {
    final String aboveMinimumQuery =
        getHierarchyQuery(HAS_DESCENDANT, TARGET_CODE, BETWEEN_MAX_LEVEL);

    postQuery(aboveMinimumQuery).andExpect(status().isOk());
  }

  /**
   * Test HasDescendant with a null maxLevel returns the same concepts as without one.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithNullMaxLevelReturnsSameConceptsAsOmitted() throws Exception {
    final String nullMaxLevelQuery =
        """
        {"type": "HasDescendant", "target": "C4872", "maxLevel": null}
        """;

    final List<String> codes = fetchCodes(nullMaxLevelQuery);

    assertThat(codes).containsExactlyInAnyOrderElementsOf(fetchCodes(BY_CODE_QUERY));
  }

  /**
   * Test HasDescendant with the largest maxLevel a number can hold returns the same concepts as
   * without one: no path to the root is that long.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithLargestMaxLevelReturnsSameConceptsAsOmitted() throws Exception {
    final List<String> codes =
        fetchCodes(getHierarchyQuery(HAS_DESCENDANT, TARGET_CODE, LARGEST_MAX_LEVEL));

    assertThat(codes).containsExactlyInAnyOrderElementsOf(fetchCodes(BY_CODE_QUERY));
  }

  // ---------------------------------------------------------------------------------------------
  // highlights: only the concept's own fields are highlighted
  // ---------------------------------------------------------------------------------------------

  /**
   * Test HasDescendant with highlights returns C7057 when it's on the page. Without maxLevel the
   * node matches the stored descendants' names, which for C7057 are too long to highlight.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithHighlightsReturnsConceptWithManyDescendants() throws Exception {
    final JsonNode concept =
        HierarchyBehaviorAssertions.fetchKnownConcept(
            mvc,
            HAS_DESCENDANT,
            TARGET_CODE,
            ANY_LEVEL,
            HIGHLIGHTS_INCLUDE,
            DISEASE_DISORDER_OR_FINDING);

    assertThat(concept.path("code").asText()).isEqualTo(DISEASE_DISORDER_OR_FINDING);
  }

  /**
   * Test HasDescendant with highlights highlights the target, which matches on its own code.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithHighlightsHighlightsTarget() throws Exception {
    final JsonNode target =
        HierarchyBehaviorAssertions.fetchKnownConcept(
            mvc, HAS_DESCENDANT, TARGET_CODE, ANY_LEVEL, HIGHLIGHTS_INCLUDE, TARGET_CODE);

    assertThat(target.path("highlight").asText()).contains(HIGHLIGHT_START_TAG);
  }

  // ---------------------------------------------------------------------------------------------
  // target matching no concept: no results, both with and without maxLevel
  // ---------------------------------------------------------------------------------------------

  /**
   * Test HasDescendant with an unknown target and no maxLevel returns no concepts. Without maxLevel
   * the node queries the stored descendants instead of looking the target up.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithUnknownTargetReturnsNoConcepts() throws Exception {
    final List<String> codes =
        fetchCodes(getHierarchyQuery(HAS_DESCENDANT, UNKNOWN_TARGET_CODE, ANY_LEVEL));

    assertThat(codes).isEmpty();
  }

  /**
   * Test HasDescendant with an unknown target and a maxLevel returns no concepts.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithUnknownTargetAndMaxLevelReturnsNoConcepts() throws Exception {
    final List<String> codes =
        fetchCodes(getHierarchyQuery(HAS_DESCENDANT, UNKNOWN_TARGET_CODE, MIN_MAX_LEVEL));

    assertThat(codes).isEmpty();
  }

  /**
   * Test HasDescendant with a target name of more than one word returns no concepts: a target name
   * matches one word of a concept's name, so it matches no concept.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithMultiWordTargetNameReturnsNoConcepts() throws Exception {
    final List<String> codes =
        fetchCodes(getHierarchyQuery(HAS_DESCENDANT, MULTI_WORD_TARGET_NAME, ANY_LEVEL));

    assertThat(codes).isEmpty();
  }

  /**
   * Test HasDescendant with a target name in the wrong case returns no concepts: a target name is
   * one lowercase word.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithTargetNameInWrongCaseReturnsNoConcepts() throws Exception {
    final List<String> codes =
        fetchCodes(getHierarchyQuery(HAS_DESCENDANT, WRONG_CASE_TARGET_NAME, ANY_LEVEL));

    assertThat(codes).isEmpty();
  }

  /**
   * Test HasDescendant with the target code in lowercase returns no concepts: codes are
   * case-sensitive.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithLowercaseTargetCodeReturnsNoConcepts() throws Exception {
    final List<String> codes =
        fetchCodes(getHierarchyQuery(HAS_DESCENDANT, LOWERCASE_TARGET_CODE, ANY_LEVEL));

    assertThat(codes).isEmpty();
  }

  /**
   * Test HasDescendant with an empty target returns no concepts.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithEmptyTargetReturnsNoConcepts() throws Exception {
    final List<String> codes =
        fetchCodes(getHierarchyQuery(HAS_DESCENDANT, EMPTY_TARGET, ANY_LEVEL));

    assertThat(codes).isEmpty();
  }

  /**
   * Test HasDescendant with an unknown target inside an And returns no concepts: the And matches
   * only what every child matches.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithUnknownTargetInAndReturnsNoConcepts() throws Exception {
    final String unknownTargetInAndQuery =
        getLogicalQuery(
            AND, getHierarchyQuery(HAS_DESCENDANT, UNKNOWN_TARGET_CODE, ANY_LEVEL), TARGET_CODE);

    final List<String> codes = fetchCodes(unknownTargetInAndQuery);

    assertThat(codes).isEmpty();
  }

  /**
   * Test HasDescendant with an unknown target inside an Or returns only what the other child
   * matches.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithUnknownTargetInOrReturnsOtherChildMatches() throws Exception {
    final String unknownTargetInOrQuery =
        getLogicalQuery(
            OR, getHierarchyQuery(HAS_DESCENDANT, UNKNOWN_TARGET_CODE, ANY_LEVEL), TARGET_CODE);

    final List<String> codes = fetchCodes(unknownTargetInOrQuery);

    assertThat(codes).containsExactly(TARGET_CODE);
  }

  // ---------------------------------------------------------------------------------------------
  // maxLevel out of range: 400
  // ---------------------------------------------------------------------------------------------

  /**
   * Test HasDescendant with maxLevel 0, below the smallest allowed, is rejected as a bad request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithMaxLevelBelowMinimumReturnsBadRequest() throws Exception {
    final String belowMinimumQuery =
        getHierarchyQuery(HAS_DESCENDANT, TARGET_CODE, BELOW_MIN_MAX_LEVEL);

    postQuery(belowMinimumQuery).andExpect(status().isBadRequest());
  }

  /** Test HasDescendant with maxLevel 0 gets an error naming the maxLevel field. */
  @Test
  public void testHasDescendantWithMaxLevelBelowMinimumErrorNamesField() {
    final String belowMinimumQuery =
        getHierarchyQuery(HAS_DESCENDANT, TARGET_CODE, BELOW_MIN_MAX_LEVEL);

    final String message =
        getErrorMessage(exchangeQuery(belowMinimumQuery, FIRST_RECORD, SMALL_PAGE_SIZE));

    assertThat(message).contains("maxLevel");
  }

  /**
   * Test HasDescendant with maxLevel given as a word instead of a number is rejected as a bad
   * request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithNonNumericMaxLevelReturnsBadRequest() throws Exception {
    final String nonNumericQuery =
        """
        {"type": "HasDescendant", "target": "C4872", "maxLevel": "one"}
        """;

    postQuery(nonNumericQuery).andExpect(status().isBadRequest());
  }

  /**
   * Test HasDescendant with a maxLevel too large to be a whole number the API reads is rejected as
   * a bad request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithMaxLevelBeyondIntegerRangeReturnsBadRequest() throws Exception {
    final String beyondRangeQuery =
        "{\"type\": \"HasDescendant\", \"target\": \"C4872\", \"maxLevel\": "
            + BEYOND_INTEGER_MAX_LEVEL
            + "}";

    postQuery(beyondRangeQuery).andExpect(status().isBadRequest());
  }

  // ---------------------------------------------------------------------------------------------
  // Rejected
  // ---------------------------------------------------------------------------------------------

  /**
   * Test HasDescendant without a type is rejected as a bad request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithoutTypeReturnsBadRequest() throws Exception {
    final String withoutTypeQuery =
        """
        {"target": "C4872"}
        """;

    postQuery(withoutTypeQuery).andExpect(status().isBadRequest());
  }

  /**
   * Test HasDescendant without a target is rejected as a bad request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithoutTargetReturnsBadRequest() throws Exception {
    final String withoutTargetQuery =
        """
        {"type": "HasDescendant", "maxLevel": 1}
        """;

    postQuery(withoutTargetQuery).andExpect(status().isBadRequest());
  }

  /** Test HasDescendant without a target gets an error naming the target field. */
  @Test
  public void testHasDescendantWithoutTargetErrorNamesField() {
    final String withoutTargetQuery = "{\"type\": \"HasDescendant\", \"maxLevel\": 1}";

    final String message =
        getErrorMessage(exchangeQuery(withoutTargetQuery, FIRST_RECORD, SMALL_PAGE_SIZE));

    assertThat(message).contains("target");
  }

  /**
   * Test HasDescendant with a null target is rejected as a bad request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithNullTargetReturnsBadRequest() throws Exception {
    final String nullTargetQuery =
        """
        {"type": "HasDescendant", "target": null}
        """;

    postQuery(nullTargetQuery).andExpect(status().isBadRequest());
  }

  /**
   * Test HasDescendant with the target given as a query instead of a name or code is rejected as a
   * bad request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithTargetGivenAsQueryReturnsBadRequest() throws Exception {
    final String targetAsQueryQuery =
        """
        {"type": "HasDescendant", "target": {"type": "Exact", "term": "C4872"}}
        """;

    postQuery(targetAsQueryQuery).andExpect(status().isBadRequest());
  }

  /**
   * Test HasDescendant with the target given as a list instead of a name or code is rejected as a
   * bad request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithTargetGivenAsListReturnsBadRequest() throws Exception {
    final String targetAsListQuery =
        """
        {"type": "HasDescendant", "target": ["C4872"]}
        """;

    postQuery(targetAsListQuery).andExpect(status().isBadRequest());
  }

  /**
   * Test HasDescendant with a field it doesn't have is rejected as a bad request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasDescendantWithUnknownFieldReturnsBadRequest() throws Exception {
    final String unknownFieldQuery =
        """
        {"type": "HasDescendant", "target": "C4872", "includeSelf": false}
        """;

    postQuery(unknownFieldQuery).andExpect(status().isBadRequest());
  }
}
