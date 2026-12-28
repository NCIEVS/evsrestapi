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
class SearchControllerHasAssociationBehaviorTests extends AbstractSearchControllerQueryNodeTests {

  private static final ExpectedPage MATCHING_PAGE =
      new ExpectedPage(
          10,
          10,
          52,
          List.of(
              "C3161", "C3208", "C3224", "C3242", "C3267", "C3270", "C3359", "C3513", "C3539",
              "C35506"));
  private static final ExpectedPage UNRESTRICTED_PAGE =
      new ExpectedPage(
          0,
          10,
          10260,
          List.of(
              "C100089", "C100101", "C1004", "C1005", "C1007", "C1008", "C100805", "C100806",
              "C100809", "C1009"));
  private static final ExpectedPage EMPTY_PAGE = new ExpectedPage(0, 10, 0, List.of());

  // (terminology, selector, target fields, fixed page): 1 x 2 x 2 + 1 x 2 x 11 + 1 x 2 x 2 = 30
  // cases.
  // Keep omission/null outside the string product so optional-target behavior remains visible.
  private static Stream<Arguments> getReviewedInputsWithExpectedPages() {
    return union(
        cross(
            List.of(NCIT),
            List.of("A32", "Is_Value_For_GDC_Property"),
            List.of(
                getTargetFields("C178243"),
                getTargetFields("Family Cancer History Relative Primary Diagnosis Question")),
            List.of(MATCHING_PAGE)),
        cross(
            List.of(NCIT),
            List.of("A32", "Is_Value_For_GDC_Property"),
            List.of(
                getTargetFields("family"),
                getTargetFields("family cancer history relative primary diagnosis question"),
                getTargetFields("Family Cancer History Relative Primary Diagnosis"),
                getTargetFields("Cancer History Relative Primary Diagnosis Question"),
                getTargetFields("Family Cancer History Relative Primary Diagnosis Questionx"),
                getTargetFields(" Family Cancer History Relative Primary Diagnosis Question "),
                getTargetFields("Family Cancer History Relative Primary Diagnosis Question*"),
                getTargetFields("C9292"),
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
            .put("type", "HasAssociation")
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
