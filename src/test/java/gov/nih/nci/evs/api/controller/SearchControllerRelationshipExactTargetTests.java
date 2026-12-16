package gov.nih.nci.evs.api.controller;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;

import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Real NCIt relationships exercise the common query using explicit relationship-node input domains.
 */
class SearchControllerRelationshipExactTargetTests extends AbstractSearchControllerQueryNodeTests {

  // Reviewed against the original NCIt 25.12e OWL; see relationship-exact-targets.md.
  private static final ExpectedPage ROLE_PAGE =
      new ExpectedPage(
          178,
          10,
          308,
          List.of(
              "C3224", "C3510", "C35780", "C35781", "C35782", "C35783", "C37257", "C3802", "C4022",
              "C40239"));
  private static final ExpectedPage INVERSE_ROLE_PAGE =
      new ExpectedPage(0, 10, 4, List.of("C12917", "C12922", "C36862", "C36873"));
  private static final ExpectedPage INVERSE_ASSOCIATION_PAGE =
      new ExpectedPage(0, 10, 3, List.of("C176985", "C177621", "C178243"));
  private static final ExpectedPage EMPTY_PAGE = new ExpectedPage(0, 10, 0, List.of());

  @Override
  protected QueryTestTerminology getTerminologyAccess() {
    return QueryTestTerminology.NCIT;
  }

  /*
   * Tuple: (node, selector field, selector, target, expected page), all against NCIt 25.12e.
   * Nodes = {HasRole, HasInverseRole, HasInverseAssociation}.
   * C = union over Nodes of:
   *   ({node} × {selectorField} × {typeCode, typeName} × {targetCode, fullTargetName} × {reviewedPage})
   *   ∪ ({node} × {selectorField} × {typeCode, typeName} × {wrongCase, partialWord, paddedName} × {EMPTY_PAGE}).
   * |C| = 3 × (1 × 1 × 2 × 2 × 1 + 1 × 1 × 2 × 3 × 1) = 30.
   * Each node adds four matching and six nonmatching cases, with fixed reviewed pages.
   * HasAssociation behavior is covered separately in #553/#554, not repeated here.
   */
  @ParameterizedTest(name = "{index}: node={0}; selector={2}; target={3}; page={4}")
  @MethodSource("getRelationshipInputsWithExpectedPages")
  void testRelationshipTargetReturnsExactCodeOrFullNamePage(
      final String node,
      final String selectorField,
      final String selector,
      final String target,
      final ExpectedPage expectedPage)
      throws Exception {
    final var query =
        ThreadLocalMapper.get()
            .createObjectNode()
            .put("type", node)
            .put(selectorField, selector)
            .put("target", target);

    final var result =
        fetchNodeQuery(query, "minimal", expectedPage.fromRecord(), expectedPage.pageSize());

    verifyExpectedPage(result, expectedPage);
  }

  private static Stream<Arguments> getRelationshipInputsWithExpectedPages() {
    return union(
        cross(
            List.of("HasRole"),
            List.of("role"),
            List.of("R105", "Disease_Has_Abnormal_Cell"),
            List.of("C36873", "Melanoma Cell"),
            List.of(ROLE_PAGE)),
        cross(
            List.of("HasRole"),
            List.of("role"),
            List.of("R105", "Disease_Has_Abnormal_Cell"),
            List.of("melanoma cell", "melanoma", " Melanoma Cell "),
            List.of(EMPTY_PAGE)),
        cross(
            List.of("HasInverseRole"),
            List.of("role"),
            List.of("R105", "Disease_Has_Abnormal_Cell"),
            List.of("C3224", "Melanoma"),
            List.of(INVERSE_ROLE_PAGE)),
        cross(
            List.of("HasInverseRole"),
            List.of("role"),
            List.of("R105", "Disease_Has_Abnormal_Cell"),
            List.of("melanoma", "Melan", " Melanoma "),
            List.of(EMPTY_PAGE)),
        cross(
            List.of("HasInverseAssociation"),
            List.of("association"),
            List.of("A32", "Is_Value_For_GDC_Property"),
            List.of("C3224", "Melanoma"),
            List.of(INVERSE_ASSOCIATION_PAGE)),
        cross(
            List.of("HasInverseAssociation"),
            List.of("association"),
            List.of("A32", "Is_Value_For_GDC_Property"),
            List.of("melanoma", "Melan", " Melanoma "),
            List.of(EMPTY_PAGE)));
  }
}
