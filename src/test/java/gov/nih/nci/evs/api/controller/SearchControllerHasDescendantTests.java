package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Tests the HasDescendant query node, which matches a target concept and the concepts above it,
 * through the query endpoint.
 *
 * <p>The tests check what holds as the terminology's data changes: results equal the concepts on
 * the target's paths to the root, or its parents, from the REST endpoints, a higher {@code
 * maxLevel} never finds fewer, and names find what codes find. The rules on {@code target} and
 * {@code maxLevel} are shared with HasAncestor and tested in {@link
 * SearchControllerHasAncestorTests}. HasDescendant finds its results two ways, a query on the
 * stored descendants without {@code maxLevel} and a lookup of the target's paths with it, so an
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

  /** A code no concept has. */
  private static final String UNKNOWN_TARGET_CODE = "C9999999";

  /** The smallest maxLevel allowed: direct parents. */
  private static final int MIN_MAX_LEVEL = 1;

  /** A maxLevel between the smallest and any distance: parents and grandparents. */
  private static final int BETWEEN_MAX_LEVEL = 2;

  /** No maxLevel: any distance above the target. */
  private static final Integer ANY_LEVEL = null;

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
}
