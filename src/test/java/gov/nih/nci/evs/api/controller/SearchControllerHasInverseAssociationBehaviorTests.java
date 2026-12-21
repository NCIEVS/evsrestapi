package gov.nih.nci.evs.api.controller;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;

import com.fasterxml.jackson.databind.node.ObjectNode;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Compare with source-reviewed pages so HTTP 200 cannot hide incorrect matching. */
class SearchControllerHasInverseAssociationBehaviorTests
    extends AbstractSearchControllerQueryNodeTests {

  private static final ExpectedPage MATCHING_PAGE =
      new ExpectedPage(0, 10, 3, List.of("C176985", "C177621", "C178243"));
  private static final ExpectedPage MULTIWORD_MATCHING_PAGE =
      new ExpectedPage(0, 10, 1, List.of("C1909"));
  private static final ExpectedPage UNRESTRICTED_PAGE =
      new ExpectedPage(
          0,
          10,
          353,
          List.of(
              "C102562", "C102704", "C103339", "C104014", "C104015", "C104017", "C104018",
              "C104023", "C104027", "C105721"));
  private static final ExpectedPage EMPTY_PAGE = new ExpectedPage(0, 10, 0, List.of());

  // (terminology, selector, target fields, fixed page): 1 x 2 x 2 + 1 x 2 x 2 + 1 x 2 x 11 + 1 x 2
  // x 2 = 34
  // cases.
  // Keep omission/null outside the string product so optional-target behavior remains visible.
  private static Stream<Arguments> getReviewedInputsWithExpectedPages() {
    return union(
        cross(
            List.of(NCIT),
            List.of("A32", "Is_Value_For_GDC_Property"),
            List.of(getTargetFields("C3224"), getTargetFields("Melanoma")),
            List.of(MATCHING_PAGE)),
        cross(
            List.of(NCIT),
            List.of("A32", "Is_Value_For_GDC_Property"),
            List.of(getTargetFields("C101132"), getTargetFields("mTOR1/2 Kinase Inhibitor ME-344")),
            List.of(MULTIWORD_MATCHING_PAGE)),
        cross(
            List.of(NCIT),
            List.of("A32", "Is_Value_For_GDC_Property"),
            List.of(
                getTargetFields("melanoma"),
                getTargetFields("Melan"),
                getTargetFields("mTOR1/2 Kinase Inhibitor"),
                getTargetFields("Kinase Inhibitor ME-344"),
                getTargetFields("mTOR1/2 Kinase Inhibitor ME-344x"),
                getTargetFields("mTOR1/2 Kinase Inhibitor ME-344*"),
                // Diabetes Therapy has A32 and A12 entries from different sources; this target
                // exposes a query that incorrectly joins the selector and target across entries.
                getTargetFields("C101857"),
                getTargetFields(" Melanoma "),
                getTargetFields("__EVS_UNKNOWN_TARGET__"),
                getTargetFields(""),
                getTargetFields(" ")),
            List.of(EMPTY_PAGE)),
        cross(
            List.of(NCIT),
            List.of("A32", "Is_Value_For_GDC_Property"),
            List.of(ThreadLocalMapper.get().createObjectNode(), getTargetFields(null)),
            List.of(UNRESTRICTED_PAGE)));
  }

  @Tag("relationship-plan")
  @ParameterizedTest(name = "{index}: terminology={0}; selector={1}; target={2}; expected={3}")
  @MethodSource("getReviewedInputsWithExpectedPages")
  void testValidInputsReturnReviewedExpectedPage(
      final String terminology,
      final String selector,
      final ObjectNode targetFields,
      final ExpectedPage expectedPage)
      throws Exception {
    final ObjectNode query =
        ThreadLocalMapper.get()
            .createObjectNode()
            .put("type", "HasInverseAssociation")
            .put("association", selector);
    query.setAll(targetFields);

    final var response =
        fetchNodeQuery(
            terminology, query, "minimal", expectedPage.fromRecord(), expectedPage.pageSize());

    verifyExpectedPage(response, expectedPage);
  }

  private static ObjectNode getTargetFields(final String target) {
    return ThreadLocalMapper.get().createObjectNode().put("target", target);
  }
}
