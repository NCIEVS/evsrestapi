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

/** Fixed NCIt pages protect relationship matching independently of endpoint response options. */
public class SearchControllerHasRoleBehaviorTests extends AbstractSearchControllerQueryNodeTests {

  private static final ExpectedPage MATCHING_PAGE =
      new ExpectedPage(
          178,
          10,
          308,
          List.of(
              "C3224", "C3510", "C35780", "C35781", "C35782", "C35783", "C37257", "C3802", "C4022",
              "C40239"));
  private static final ExpectedPage UNRESTRICTED_PAGE =
      new ExpectedPage(
          0,
          10,
          15360,
          List.of(
              "C100051", "C100054", "C100093", "C101539", "C101540", "C101541", "C101542",
              "C102570", "C102845", "C102846"));
  private static final ExpectedPage EMPTY_PAGE = new ExpectedPage(0, 10, 0, List.of());

  // (terminology, selector, target fields, fixed page): 1 x 2 x 2 + 1 x 2 x 6 + 1 x 2 x 2 = 20
  // cases.
  // Keep omission/null outside the string product so optional-target behavior remains visible.
  private static Stream<Arguments> getReviewedInputsWithExpectedPages() {
    return union(
        cross(
            List.of(NCIT),
            List.of("R105", "Disease_Has_Abnormal_Cell"),
            List.of(getTargetFields("C36873"), getTargetFields("Melanoma Cell")),
            List.of(MATCHING_PAGE)),
        cross(
            List.of(NCIT),
            List.of("R105", "Disease_Has_Abnormal_Cell"),
            List.of(
                getTargetFields("melanoma cell"),
                getTargetFields("melanoma"),
                getTargetFields(" Melanoma Cell "),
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
        ThreadLocalMapper.get().createObjectNode().put("type", "HasRole").put("role", selector);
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
