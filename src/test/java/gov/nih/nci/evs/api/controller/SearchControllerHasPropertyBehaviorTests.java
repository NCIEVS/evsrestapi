package gov.nih.nci.evs.api.controller;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;
import static gov.nih.nci.evs.api.testhelpers.PropertyQueryInputs.getAll;
import static gov.nih.nci.evs.api.testhelpers.PropertyQueryInputs.getAny;
import static gov.nih.nci.evs.api.testhelpers.PropertyQueryInputs.getFields;
import static gov.nih.nci.evs.api.testhelpers.PropertyQueryInputs.getLeaf;
import static gov.nih.nci.evs.api.testhelpers.PropertyQueryInputs.getNone;
import static gov.nih.nci.evs.api.testhelpers.PropertyQueryInputs.getOmittedFields;
import static gov.nih.nci.evs.api.testhelpers.PropertyQueryInputs.getPropertyQuery;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Literal pages reviewed from original NCIt distinguish matching from merely accepting a query. */
@Tag("has-property-plan")
class SearchControllerHasPropertyBehaviorTests extends AbstractSearchControllerQueryNodeTests {
  private static final ExpectedPage MATCHING_PAGE =
      new ExpectedPage(
          0,
          10,
          24,
          List.of(
              "C49409", "C49410", "C49411", "C49440", "C49534", "C50977", "C50979", "C50980",
              "C50982", "C50985"));
  private static final ExpectedPage UNRESTRICTED_PAGE =
      new ExpectedPage(
          0,
          10,
          1320,
          List.of(
              "C19799", "C19810", "C20353", "C20358", "C20657", "C24282", "C24460", "C24565",
              "C28602", "C45688"));
  private static final ExpectedPage MATCHING_TAS_PAGE =
      new ExpectedPage(
          0,
          10,
          22,
          List.of(
              "C49409", "C49410", "C49411", "C49440", "C50977", "C50979", "C50980", "C50982",
              "C50985", "C50986"));
  private static final ExpectedPage UNRESTRICTED_TAS_PAGE =
      new ExpectedPage(
          0,
          10,
          1178,
          List.of(
              "C19799", "C19810", "C20358", "C24460", "C24565", "C45688", "C49348", "C49350",
              "C49351", "C49352"));
  private static final ExpectedPage WITHOUT_TAS_PAGE =
      new ExpectedPage(0, 10, 2, List.of("C49534", "C50994"));
  private static final ExpectedPage EMPTY_PAGE = new ExpectedPage(0, 10, 0, List.of());

  private static Stream<Arguments> getBasicInputs() {
    return union(
        cross(
            List.of(NCIT),
            List.of("P211", "GO_Annotation"),
            List.of(getFields("target", "DNA repair")),
            List.of(getOmittedFields()),
            List.of(MATCHING_PAGE)),
        cross(
            List.of(NCIT),
            List.of("P211", "GO_Annotation"),
            List.of(
                getFields("target", "DNA REPAIR"),
                getFields("target", "DNA"),
                getFields("target", "repair"),
                getFields("target", "DNA repairx"),
                getFields("target", "DNA repair*"),
                getFields("target", " DNA repair "),
                getFields("target", "__EVS_UNKNOWN_VALUE__"),
                getFields("target", ""),
                getFields("target", " ")),
            List.of(getOmittedFields()),
            List.of(EMPTY_PAGE)),
        cross(
            List.of(NCIT),
            List.of("P211", "GO_Annotation"),
            List.of(getOmittedFields(), getFields("target", null)),
            List.of(getOmittedFields()),
            List.of(UNRESTRICTED_PAGE)),
        cross(
            List.of(NCIT),
            List.of("P211", "GO_Annotation"),
            List.of(getFields("target", "DNA repair")),
            List.of(getFields("qualifiers", null)),
            List.of(MATCHING_PAGE)));
  }

  private static Stream<Arguments> getQualifiedInputs() {
    return union(
        cross(
            List.of(NCIT),
            List.of("P211", "GO_Annotation"),
            List.of(getFields("target", "DNA repair")),
            List.of(getFields("qualifiers", getLeaf("P389", "TAS"))),
            List.of(MATCHING_TAS_PAGE)),
        cross(
            List.of(NCIT),
            List.of("P211", "GO_Annotation"),
            List.of(getOmittedFields(), getFields("target", null)),
            List.of(getFields("qualifiers", getLeaf("P389", "TAS"))),
            List.of(UNRESTRICTED_TAS_PAGE)),
        cross(
            List.of(NCIT),
            List.of("P211", "GO_Annotation"),
            List.of(
                getFields("target", "DNA repair"), getOmittedFields(), getFields("target", null)),
            List.of(getFields("qualifiers", getLeaf("P389", "__EVS_UNKNOWN_VALUE__"))),
            List.of(EMPTY_PAGE)));
  }

  private static Stream<Arguments> getLeafInputs() {
    return union(
        cross(
            List.of(NCIT),
            List.of("P211"),
            List.of(getFields("target", "DNA repair")),
            List.of(getFields("qualifiers", getLeaf("go-evi", "TAS"))),
            List.of(MATCHING_TAS_PAGE)),
        cross(
            List.of(NCIT),
            List.of("P211"),
            List.of(getFields("target", "DNA repair")),
            List.of(
                getFields("qualifiers", getLeaf("P389", "tas")),
                getFields("qualifiers", getLeaf("P389", "")),
                getFields("qualifiers", getLeaf("P389", " "))),
            List.of(EMPTY_PAGE)),
        cross(
            List.of(NCIT),
            List.of("P211"),
            List.of(getFields("target", "DNA repair")),
            List.of(
                getFields(
                    "qualifiers", getLeaf(getFields("qualifier", "P389"), getOmittedFields())),
                getFields(
                    "qualifiers",
                    getLeaf(getFields("qualifier", "P389"), getFields("target", null)))),
            List.of(MATCHING_PAGE)));
  }

  private static Stream<Arguments> getOperatorInputs() {
    return union(
        cross(
            List.of(NCIT),
            List.of("P211"),
            List.of(getFields("target", "DNA repair")),
            List.of(
                getFields(
                    "qualifiers",
                    getAll(
                        getFields(
                            "conditions",
                            List.of(getLeaf("P387", "GO:0006281"), getLeaf("P389", "TAS"))))),
                getFields(
                    "qualifiers",
                    getAny(
                        getFields(
                            "conditions",
                            List.of(
                                getLeaf("P387", "__EVS_UNKNOWN_VALUE__"),
                                getLeaf("P389", "TAS")))))),
            List.of(MATCHING_TAS_PAGE)),
        cross(
            List.of(NCIT),
            List.of("P211"),
            List.of(getFields("target", "DNA repair")),
            List.of(
                getFields(
                    "qualifiers",
                    getAll(
                        getFields(
                            "conditions",
                            List.of(
                                getLeaf("P387", "GO:0006281"),
                                getLeaf("P389", "__EVS_UNKNOWN_VALUE__"))))),
                getFields(
                    "qualifiers",
                    getAll(
                        getFields(
                            "conditions",
                            List.of(
                                getLeaf("P387", "__EVS_UNKNOWN_VALUE__"),
                                getLeaf("P389", "TAS"))))),
                getFields(
                    "qualifiers",
                    getAll(
                        getFields(
                            "conditions",
                            List.of(
                                getLeaf("P387", "__EVS_UNKNOWN_VALUE__"),
                                getLeaf("P389", "__EVS_UNKNOWN_VALUE__"))))),
                getFields(
                    "qualifiers",
                    getAny(
                        getFields(
                            "conditions",
                            List.of(
                                getLeaf("P387", "__EVS_UNKNOWN_VALUE__"),
                                getLeaf("P389", "__EVS_UNKNOWN_VALUE__"))))),
                getFields("qualifiers", getAny(getFields("conditions", List.of())))),
            List.of(EMPTY_PAGE)),
        cross(
            List.of(NCIT),
            List.of("P211"),
            List.of(getFields("target", "DNA repair")),
            List.of(
                getFields(
                    "qualifiers",
                    getAny(
                        getFields(
                            "conditions",
                            List.of(getLeaf("P387", "GO:0006281"), getLeaf("P389", "TAS"))))),
                getFields(
                    "qualifiers",
                    getAny(
                        getFields(
                            "conditions",
                            List.of(
                                getLeaf("P387", "GO:0006281"),
                                getLeaf("P389", "__EVS_UNKNOWN_VALUE__"))))),
                getFields(
                    "qualifiers",
                    getNone(getFields("condition", getLeaf("P389", "__EVS_UNKNOWN_VALUE__")))),
                getFields("qualifiers", getAll(getFields("conditions", List.of()))),
                getFields(
                    "qualifiers",
                    getAll(
                        getFields(
                            "conditions",
                            List.of(
                                getLeaf("P387", "GO:0006281"),
                                getNone(
                                    getFields(
                                        "condition",
                                        getAny(
                                            getFields(
                                                "conditions",
                                                List.of(
                                                    getLeaf("P389", "__EVS_UNKNOWN_VALUE__"),
                                                    getLeaf(
                                                        "P387", "__EVS_UNKNOWN_VALUE__"))))))))))),
            List.of(MATCHING_PAGE)),
        cross(
            List.of(NCIT),
            List.of("P211"),
            List.of(getFields("target", "DNA repair")),
            List.of(
                getFields("qualifiers", getNone(getFields("condition", getLeaf("P389", "TAS")))),
                getFields(
                    "qualifiers",
                    getAll(
                        getFields(
                            "conditions",
                            List.of(
                                getLeaf("P387", "GO:0006281"),
                                getNone(
                                    getFields(
                                        "condition",
                                        getAny(
                                            getFields(
                                                "conditions",
                                                List.of(
                                                    getLeaf("P389", "TAS"),
                                                    getLeaf(
                                                        "P387", "__EVS_UNKNOWN_VALUE__"))))))))))),
            List.of(WITHOUT_TAS_PAGE)));
  }

  private static Stream<Arguments> getSameEntryInputs() {
    return union(
        cross(
            List.of(NCIT),
            List.of("P211", "GO_Annotation"),
            List.of(getFields("target", "Gene or Genome")),
            List.of(getOmittedFields()),
            List.of(EMPTY_PAGE)),
        cross(
            List.of(NCIT),
            List.of("P211", "GO_Annotation"),
            List.of(getFields("target", "DNA repair")),
            List.of(
                getFields("qualifiers", getLeaf("P387", "GO:0003678")),
                getFields("qualifiers", getLeaf("P389", "GO:0006281"))),
            List.of(EMPTY_PAGE)));
  }

  private static Stream<Arguments> getReviewedInputs() {
    return union(
        getBasicInputs(),
        getQualifiedInputs(),
        getLeafInputs(),
        getOperatorInputs(),
        getSameEntryInputs());
  }

  @ParameterizedTest(
      name = "{index}: terminology={0}; property={1}; target={2}; qualifiers={3}; expected={4}")
  @MethodSource("getReviewedInputs")
  void testValidInputsReturnReviewedExpectedPage(
      final String terminology,
      final String property,
      final ObjectNode targetFields,
      final ObjectNode qualifierFields,
      final ExpectedPage page)
      throws Exception {
    final ObjectNode query =
        getPropertyQuery(getFields("property", property), targetFields, qualifierFields);

    final var result =
        fetchNodeQuery(terminology, query, "minimal", page.fromRecord(), page.pageSize());

    verifyExpectedPage(result, page);
  }
}
