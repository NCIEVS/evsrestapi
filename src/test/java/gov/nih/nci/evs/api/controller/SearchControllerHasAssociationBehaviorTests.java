package gov.nih.nci.evs.api.controller;

import static gov.nih.nci.evs.api.controller.QueryTestTerminology.MEDDRA;
import static gov.nih.nci.evs.api.controller.QueryTestTerminology.NCIT;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.fasterxml.jackson.databind.node.ObjectNode;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Literal reviewed pages are supplied alongside each terminology-specific input combination. */
class SearchControllerHasAssociationBehaviorTests extends AbstractSearchControllerQueryNodeTests {

  private static final ExpectedPage NCIT_PAGE =
      new ExpectedPage(
          17,
          10,
          105,
          List.of(
              "C3224", "C3230", "C3264", "C3267", "C3268", "C3270", "C3359", "C3403", "C3411",
              "C3422"));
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

  private static final Map<QueryTestTerminology, String> EXCLUDED_CODES =
      Map.of(NCIT, "C12971", MEDDRA, "20000022");

  private QueryTestTerminology terminologyAccess;

  @Override
  protected QueryTestTerminology getTerminologyAccess() {
    return terminologyAccess;
  }

  /*
   * Tuple order: (terminology, association, target, expectedPage).
   * A_N = {A14, Neoplasm_Has_Special_Category}; A_M = {RQ}.
   * O = {omitted, null}; each P below is the fixed ExpectedPage constant named in the product.
   * C = ({NCIT} × A_N × O × {NCIT_PAGE})
   *   ∪ ({MEDDRA} × A_M × O × {MEDDRA_UNRESTRICTED_PAGE}).
   * |C| = 1 × 2 × 2 × 1 + 1 × 1 × 2 × 1 = 6.
   * The expected page is part of every row; the union does not cross unrelated pages with inputs.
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

    assertExpectedAssociationResults(query, expectedPage, EXCLUDED_CODES.get(terminology));
  }

  private static Stream<Arguments> getAssociationCasesWithExpectedPages() {
    return union(
        cross(
            List.of(NCIT),
            List.of("A14", "Neoplasm_Has_Special_Category"),
            List.of(getOmittedTargetFields(), getTargetFields(null)),
            List.of(NCIT_PAGE)),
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

  private void assertExpectedAssociationResults(
      final ObjectNode query, final ExpectedPage expected, final String excludedCode)
      throws Exception {
    final var result = fetchNodeQuery(query, "minimal", expected.fromRecord(), expected.pageSize());
    verifyExpectedPage(result, expected);
    assertThat(result.path("concepts"))
        .extracting(concept -> concept.path("code").asText())
        .doesNotContain(excludedCode);
  }
}
