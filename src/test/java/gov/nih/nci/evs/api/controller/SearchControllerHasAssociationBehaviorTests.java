package gov.nih.nci.evs.api.controller;

import static gov.nih.nci.evs.api.controller.QueryTestTerminology.MEDDRA;
import static gov.nih.nci.evs.api.controller.QueryTestTerminology.NCIT;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.fasterxml.jackson.databind.node.ObjectNode;
import gov.nih.nci.evs.api.controller.QueryNodeTestData.ExpectedPage;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Literal reviewed pages are supplied alongside each terminology-specific input combination. */
class SearchControllerHasAssociationBehaviorTests extends AbstractHasAssociationMatchingTests {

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
  private static final ExpectedPage MEDDRA_CODE_PAGE =
      new ExpectedPage(1, 10, 4, List.of("10000096", "10042784", "10062972"));
  private static final ExpectedPage MEDDRA_WORD_PAGE =
      new ExpectedPage(
          1,
          10,
          29,
          List.of(
              "10000096",
              "10000647",
              "10000807",
              "10000811",
              "10000891",
              "10000928",
              "10000929",
              "10000971",
              "10003011",
              "10009802"));
  private static final ExpectedPage EMPTY_PAGE = new ExpectedPage(0, 10, 0, List.of());

  private static final Map<QueryTestTerminology, AssociationWitness> ASSOCIATION_WITNESSES =
      Map.of(
          NCIT,
          new AssociationWitness(
              "A14", "Neoplasm_Has_Special_Category", "C9292", "Solid Neoplasm", "C12971"),
          MEDDRA,
          new AssociationWitness("RQ", "RQ", "10000647", "Acute abdomen", "20000022"));

  private QueryTestTerminology terminologyAccess;

  @Override
  protected QueryTestTerminology getTerminologyAccess() {
    return terminologyAccess;
  }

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
    prepareReviewedTerminology();

    final AssociationWitness witness = ASSOCIATION_WITNESSES.get(terminology);
    verifyAssociationWitnesses(
        witness.code(),
        witness.name(),
        witness.targetCode(),
        witness.targetName(),
        witness.excludedCode());

    final ObjectNode query = getAssociationQuery(association);
    query.setAll(targetFields);

    assertExpectedAssociationResults(query, expectedPage, witness.excludedCode());
  }

  private static Stream<Arguments> getAssociationCasesWithExpectedPages() {
    return union(
        cross(
            List.of(NCIT),
            List.of("A14", "Neoplasm_Has_Special_Category"),
            List.of(
                getOmittedTargetFields(),
                getTargetFields(null),
                getTargetFields("C9292"),
                getTargetFields("solid")),
            List.of(NCIT_PAGE)),
        cross(
            List.of(MEDDRA),
            List.of("RQ"),
            List.of(getOmittedTargetFields(), getTargetFields(null)),
            List.of(MEDDRA_UNRESTRICTED_PAGE)),
        cross(
            List.of(MEDDRA), List.of("RQ"),
            List.of(getTargetFields("10000647")), List.of(MEDDRA_CODE_PAGE)),
        cross(
            List.of(MEDDRA), List.of("RQ"),
            List.of(getTargetFields("acute")), List.of(MEDDRA_WORD_PAGE)),
        cross(
            List.of(NCIT),
            List.of("A14", "Neoplasm_Has_Special_Category"),
            getTargetDomain(
                "Solid Neoplasm",
                "SOLID",
                "__EVS_UNKNOWN_TARGET__",
                "soli",
                "olid",
                "solidx",
                "tumor",
                " solid ",
                "",
                " ",
                "solid*"),
            List.of(EMPTY_PAGE)),
        cross(
            List.of(MEDDRA),
            List.of("RQ"),
            getTargetDomain(
                "Acute abdomen",
                "ACUTE",
                "__EVS_UNKNOWN_TARGET__",
                "acut",
                "cute",
                "acutex",
                "20000022",
                " acute ",
                "",
                " ",
                "acute*"),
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

  private record AssociationWitness(
      String code, String name, String targetCode, String targetName, String excludedCode) {}
}
