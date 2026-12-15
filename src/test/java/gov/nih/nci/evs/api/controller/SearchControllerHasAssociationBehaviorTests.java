package gov.nih.nci.evs.api.controller;

import static gov.nih.nci.evs.api.controller.QueryTestTerminology.MEDDRA;
import static gov.nih.nci.evs.api.controller.QueryTestTerminology.NCIT;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.fasterxml.jackson.databind.node.ObjectNode;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Literal reviewed pages are supplied alongside each terminology-specific input combination. */
class SearchControllerHasAssociationBehaviorTests extends AbstractSearchControllerQueryNodeTests {

  private static final ExpectedPage NCIT_UNRESTRICTED_PAGE =
      new ExpectedPage(
          6334,
          10,
          10260,
          List.of(
              "C3224", "C32298", "C3230", "C3231", "C3233", "C3237", "C3239", "C3242", "C3246",
              "C3247"));
  private static final ExpectedPage MEDDRA_UNRESTRICTED_PAGE =
      new ExpectedPage(
          34,
          10,
          3672,
          List.of(
              "10000096",
              "10000097",
              "10000098",
              "10000102",
              "10000105",
              "10000107",
              "10000109",
              "10000119",
              "10000167",
              "10000170"));

  private QueryTestTerminology terminologyAccess;

  @Override
  protected QueryTestTerminology getTerminologyAccess() {
    return terminologyAccess;
  }

  /*
   * Tuple order: (terminology, association, target, expectedPage).
   * A_N = {A32, Is_Value_For_GDC_Property}; A_M = {RQ}; O = {omitted, null}.
   * C = ({NCIT} × A_N × O × {NCIT_UNRESTRICTED_PAGE})
   *   ∪ ({MEDDRA} × A_M × O × {MEDDRA_UNRESTRICTED_PAGE}).
   * |C| = (1 × 2 × 2 × 1) + (1 × 1 × 2 × 1) = 6.
   * Each product carries its own fixed page; unrelated input/result groups are not crossed.
   */
  @ParameterizedTest(name = "{index}: terminology={0}; association={1}; target={2}; page={3}")
  @MethodSource("getAssociationCasesWithExpectedPages")
  void testHasAssociationReturnsReviewedExpectedPage(
      final QueryTestTerminology terminology,
      final String association,
      final ObjectNode targetFields,
      final ExpectedPage expectedPage)
      throws Exception {
    assumeTrue(terminology.getIsConfigured(), "Configure genuine MEDDRA_LICENSE_KEY for MedDRA");
    terminologyAccess = terminology;
    final ObjectNode query = getAssociationQuery(association);
    query.setAll(targetFields);

    final var result =
        fetchNodeQuery(query, "minimal", expectedPage.fromRecord(), expectedPage.pageSize());

    verifyExpectedPage(result, expectedPage);
  }

  private static Stream<Arguments> getAssociationCasesWithExpectedPages() {
    return union(
        cross(
            List.of(NCIT),
            List.of("A32", "Is_Value_For_GDC_Property"),
            List.of(getOmittedTargetFields(), getTargetFields(null)),
            List.of(NCIT_UNRESTRICTED_PAGE)),
        cross(
            List.of(MEDDRA),
            List.of("RQ"),
            List.of(getOmittedTargetFields(), getTargetFields(null)),
            List.of(MEDDRA_UNRESTRICTED_PAGE)));
  }

  private static ObjectNode getOmittedTargetFields() {
    return ThreadLocalMapper.get().createObjectNode();
  }

  private static ObjectNode getTargetFields(final String target) {
    return ThreadLocalMapper.get().createObjectNode().put("target", target);
  }

  private ObjectNode getAssociationQuery(final String association) {
    return ThreadLocalMapper.get()
        .createObjectNode()
        .put("type", "HasAssociation")
        .put("association", association);
  }
}
