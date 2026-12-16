package gov.nih.nci.evs.api.controller;

import static gov.nih.nci.evs.api.controller.QueryTestTerminology.MEDDRA;
import static gov.nih.nci.evs.api.controller.QueryTestTerminology.NCIT;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.fasterxml.jackson.databind.node.ObjectNode;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.Arrays;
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
  private static final ExpectedPage NCIT_TARGET_PAGE =
      new ExpectedPage(
          10,
          10,
          52,
          List.of(
              "C3161", "C3208", "C3224", "C3242", "C3267", "C3270", "C3359", "C3513", "C3539",
              "C35506"));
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
  private static final ExpectedPage MEDDRA_TARGET_PAGE =
      new ExpectedPage(1, 10, 4, List.of("10000096", "10042784", "10062972"));
  private static final ExpectedPage EMPTY_PAGE = new ExpectedPage(0, 10, 0, List.of());

  private QueryTestTerminology terminologyAccess;

  @Override
  protected QueryTestTerminology getTerminologyAccess() {
    return terminologyAccess;
  }

  /*
   * Tuple order: (terminology, association, target, expectedPage).
   * C = ({NCIT} × {A32, Is_Value_For_GDC_Property} × {omitted, null} × {NCIT_UNRESTRICTED_PAGE})
   *   ∪ ({NCIT} × {A32, Is_Value_For_GDC_Property}
   *        × {C178243, "Family Cancer History Relative Primary Diagnosis Question"} × {NCIT_TARGET_PAGE})
   *   ∪ ({MEDDRA} × {RQ} × {omitted, null} × {MEDDRA_UNRESTRICTED_PAGE})
   *   ∪ ({MEDDRA} × {RQ} × {10000647, "Acute abdomen"} × {MEDDRA_TARGET_PAGE})
   *   ∪ ({NCIT} × {A32, Is_Value_For_GDC_Property} × ncitNonmatches × {EMPTY_PAGE})
   *   ∪ ({MEDDRA} × {RQ} × meddraNonmatches × {EMPTY_PAGE}).
   * ncitNonmatches = {"family", "family cancer history relative primary diagnosis question",
   *     "__EVS_UNKNOWN_TARGET__", "Family Cancer History Relative Primary Diagnosis",
   *     "Cancer History Relative Primary Diagnosis Question",
   *     "Family Cancer History Relative Primary Diagnosis Questionx", "C9292",
   *     " Family Cancer History Relative Primary Diagnosis Question ", "", " ",
   *     "Family Cancer History Relative Primary Diagnosis Question*"}.
   * meddraNonmatches = {"acute", "acute abdomen", "__EVS_UNKNOWN_TARGET__", "Acute",
   *     "cute abdomen", "Acute abdomenx", "20000022", " Acute abdomen ", "", " ",
   *     "Acute abdomen*"}.
   * |C| = 4 + 4 + 2 + 2 + 1 × 2 × 11 × 1 + 1 × 1 × 11 × 1 = 45, across five fixed pages.
   * Full names share the code's page; words and full-name case/prefix/padding variants are empty.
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
            List.of(NCIT),
            List.of("A32", "Is_Value_For_GDC_Property"),
            List.of(
                getTargetFields("C178243"),
                getTargetFields("Family Cancer History Relative Primary Diagnosis Question")),
            List.of(NCIT_TARGET_PAGE)),
        cross(
            List.of(MEDDRA),
            List.of("RQ"),
            List.of(getOmittedTargetFields(), getTargetFields(null)),
            List.of(MEDDRA_UNRESTRICTED_PAGE)),
        cross(
            List.of(MEDDRA),
            List.of("RQ"),
            List.of(getTargetFields("10000647"), getTargetFields("Acute abdomen")),
            List.of(MEDDRA_TARGET_PAGE)),
        cross(
            List.of(NCIT),
            List.of("A32", "Is_Value_For_GDC_Property"),
            getTargetDomain(
                "family",
                "family cancer history relative primary diagnosis question",
                "__EVS_UNKNOWN_TARGET__",
                "Family Cancer History Relative Primary Diagnosis",
                "Cancer History Relative Primary Diagnosis Question",
                "Family Cancer History Relative Primary Diagnosis Questionx",
                "C9292",
                " Family Cancer History Relative Primary Diagnosis Question ",
                "",
                " ",
                "Family Cancer History Relative Primary Diagnosis Question*"),
            List.of(EMPTY_PAGE)),
        cross(
            List.of(MEDDRA),
            List.of("RQ"),
            getTargetDomain(
                "acute",
                "acute abdomen",
                "__EVS_UNKNOWN_TARGET__",
                "Acute",
                "cute abdomen",
                "Acute abdomenx",
                "20000022",
                " Acute abdomen ",
                "",
                " ",
                "Acute abdomen*"),
            List.of(EMPTY_PAGE)));
  }

  private static ObjectNode getOmittedTargetFields() {
    return ThreadLocalMapper.get().createObjectNode();
  }

  private static ObjectNode getTargetFields(final String target) {
    return ThreadLocalMapper.get().createObjectNode().put("target", target);
  }

  private static List<ObjectNode> getTargetDomain(final String... targets) {
    return Arrays.stream(targets).map(target -> getTargetFields(target)).toList();
  }

  private ObjectNode getAssociationQuery(final String association) {
    return ThreadLocalMapper.get()
        .createObjectNode()
        .put("type", "HasAssociation")
        .put("association", association);
  }
}
