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
class SearchControllerHasInverseRoleBehaviorTests extends AbstractSearchControllerQueryNodeTests {

  private static final ExpectedPage MATCHING_PAGE =
      new ExpectedPage(0, 10, 4, List.of("C12917", "C12922", "C36862", "C36873"));
  private static final ExpectedPage UNRESTRICTED_PAGE =
      new ExpectedPage(
          0,
          10,
          528,
          List.of(
              "C12487", "C12560", "C12607", "C12660", "C12847", "C12914", "C12917", "C12922",
              "C154337", "C154338"));
  private static final ExpectedPage EMPTY_PAGE = new ExpectedPage(0, 10, 0, List.of());

  // (terminology, selector, target fields, fixed page): 1 x 2 x 4 + 1 x 2 x 14 + 1 x 2 x 2 = 40
  // cases.
  // Keep omission/null outside the string product so optional-target behavior remains visible.
  private static Stream<Arguments> getReviewedInputsWithExpectedPages() {
    return union(
        cross(
            List.of(NCIT),
            List.of("R105", "Disease_Has_Abnormal_Cell"),
            List.of(
                getTargetFields("C3224"),
                getTargetFields("Melanoma"),
                getTargetFields("C111020"),
                getTargetFields("Uveal Class 1 Melanoma")),
            List.of(MATCHING_PAGE)),
        cross(
            List.of(NCIT),
            List.of("R105", "Disease_Has_Abnormal_Cell"),
            List.of(
                getTargetFields("melanoma"),
                getTargetFields("Melan"),
                getTargetFields("Melanom"),
                getTargetFields("elanoma"),
                getTargetFields("Melanomax"),
                getTargetFields("Melanoma*"),
                getTargetFields("Uveal"),
                getTargetFields("Uveal Class 1"),
                getTargetFields("Class 1 Melanoma"),
                // C2442 reaches Melanoma Cell through R150, so joining different inverse-role
                // entries would incorrectly satisfy R105 and this target.
                getTargetFields("C2442"),
                getTargetFields(" Melanoma "),
                getTargetFields("__EVS_UNKNOWN_TARGET__"),
                getTargetFields(""),
                getTargetFields(" ")),
            List.of(EMPTY_PAGE)),
        cross(
            List.of(NCIT),
            List.of("R105", "Disease_Has_Abnormal_Cell"),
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
            .put("type", "HasInverseRole")
            .put("role", selector);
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
