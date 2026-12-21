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
import gov.nih.nci.evs.api.testhelpers.PropertyQueryInputs;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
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
  private static final ExpectedPage LOGICAL_DEFINITION_PAGE =
      new ExpectedPage(
          0,
          10,
          23423,
          List.of(
              "C100051", "C100054", "C100093", "C1005", "C101090", "C101091", "C101093", "C101097",
              "C101106", "C101109"));
  private static final ExpectedPage EMPTY_PAGE = new ExpectedPage(0, 10, 0, List.of());

  // These literal source-reviewed pages remain independent of the operator implementation.
  private static final Map<List<String>, ExpectedPage> REVIEWED_OPERATOR_PAGES =
      Map.of(
          List.of("AllQualifiers", "GO:0006281", "TAS"), MATCHING_TAS_PAGE,
          List.of("AllQualifiers", "GO:0006281", "__EVS_UNKNOWN_VALUE__"), EMPTY_PAGE,
          List.of("AllQualifiers", "__EVS_UNKNOWN_VALUE__", "TAS"), EMPTY_PAGE,
          List.of("AllQualifiers", "__EVS_UNKNOWN_VALUE__", "__EVS_UNKNOWN_VALUE__"), EMPTY_PAGE,
          List.of("AnyQualifiers", "GO:0006281", "TAS"), MATCHING_PAGE,
          List.of("AnyQualifiers", "GO:0006281", "__EVS_UNKNOWN_VALUE__"), MATCHING_PAGE,
          List.of("AnyQualifiers", "__EVS_UNKNOWN_VALUE__", "TAS"), MATCHING_TAS_PAGE,
          List.of("AnyQualifiers", "__EVS_UNKNOWN_VALUE__", "__EVS_UNKNOWN_VALUE__"), EMPTY_PAGE);
  private static final Map<String, ExpectedPage> REVIEWED_NEGATION_PAGES =
      Map.of("TAS", WITHOUT_TAS_PAGE, "__EVS_UNKNOWN_VALUE__", MATCHING_PAGE);
  private static final Map<String, ExpectedPage> REVIEWED_EMPTY_CONDITION_PAGES =
      Map.of("AllQualifiers", MATCHING_PAGE, "AnyQualifiers", EMPTY_PAGE);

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
            cross(List.of("P389"), List.of(getFields("target", "TAS")))
                .map(SearchControllerHasPropertyBehaviorTests::getLeafFields)
                .toList(),
            List.of(MATCHING_TAS_PAGE)),
        cross(
            List.of(NCIT),
            List.of("P211", "GO_Annotation"),
            List.of(getOmittedFields(), getFields("target", null)),
            cross(List.of("P389"), List.of(getFields("target", "TAS")))
                .map(SearchControllerHasPropertyBehaviorTests::getLeafFields)
                .toList(),
            List.of(UNRESTRICTED_TAS_PAGE)),
        cross(
            List.of(NCIT),
            List.of("P211", "GO_Annotation"),
            List.of(
                getFields("target", "DNA repair"), getOmittedFields(), getFields("target", null)),
            cross(List.of("P389"), List.of(getFields("target", "__EVS_UNKNOWN_VALUE__")))
                .map(SearchControllerHasPropertyBehaviorTests::getLeafFields)
                .toList(),
            List.of(EMPTY_PAGE)));
  }

  // getQualifiedInputs covers property code/name integration. Fixing P211 and DNA repair here
  // keeps this matrix focused on qualifier selector/value handling.
  private static Stream<Arguments> getQualifierLeafInputs() {
    return union(
        cross(
            List.of(NCIT),
            List.of("P211"),
            List.of(getFields("target", "DNA repair")),
            cross(List.of("go-evi"), List.of(getFields("target", "TAS")))
                .map(SearchControllerHasPropertyBehaviorTests::getLeafFields)
                .toList(),
            List.of(MATCHING_TAS_PAGE)),
        cross(
            List.of(NCIT),
            List.of("P211"),
            List.of(getFields("target", "DNA repair")),
            cross(
                    List.of("P389"),
                    List.of(
                        getFields("target", "tas"),
                        getFields("target", ""),
                        getFields("target", " ")))
                .map(SearchControllerHasPropertyBehaviorTests::getLeafFields)
                .toList(),
            List.of(EMPTY_PAGE)),
        cross(
            List.of(NCIT),
            List.of("P211"),
            List.of(getFields("target", "DNA repair")),
            cross(List.of("P389"), List.of(getOmittedFields(), getFields("target", null)))
                .map(SearchControllerHasPropertyBehaviorTests::getLeafFields)
                .toList(),
            List.of(MATCHING_PAGE)));
  }

  // Qualifier operators do not read the outer property selector. Keep it fixed so this truth
  // table isolates qualifier composition; getQualifiedInputs covers both property forms.
  private static Stream<Arguments> getQualifierOperatorInputs() {
    return union(
        // Keep the complete 2 × 2 × 2 product visible instead of spelling out eight trees.
        cross(
                List.of(NCIT),
                List.of("P211"),
                List.of(getFields("target", "DNA repair")),
                List.<Function<ObjectNode, ObjectNode>>of(
                    PropertyQueryInputs::getAll, PropertyQueryInputs::getAny),
                List.of("P387"),
                List.of("GO:0006281", "__EVS_UNKNOWN_VALUE__"),
                List.of("P389"),
                List.of("TAS", "__EVS_UNKNOWN_VALUE__"))
            .map(SearchControllerHasPropertyBehaviorTests::getOperatorInput),
        cross(
                List.of(NCIT),
                List.of("P211"),
                List.of(getFields("target", "DNA repair")),
                List.of("P389"),
                List.of("TAS", "__EVS_UNKNOWN_VALUE__"))
            .map(SearchControllerHasPropertyBehaviorTests::getNegationInput),
        cross(
                List.of(NCIT),
                List.of("P211"),
                List.of(getFields("target", "DNA repair")),
                List.<Function<ObjectNode, ObjectNode>>of(
                    PropertyQueryInputs::getAll, PropertyQueryInputs::getAny),
                List.of(getFields("conditions", List.of())))
            .map(SearchControllerHasPropertyBehaviorTests::getEmptyConditionInput),
        cross(
                List.of(NCIT),
                List.of("P211"),
                List.of(getFields("target", "DNA repair")),
                cross(List.of("P387"), List.of(getFields("target", "GO:0006281")))
                    .map(SearchControllerHasPropertyBehaviorTests::getLeafCondition)
                    .toList(),
                cross(
                        List.of("P389"),
                        List.of(
                            getFields("target", "TAS"),
                            getFields("target", "__EVS_UNKNOWN_VALUE__")))
                    .map(SearchControllerHasPropertyBehaviorTests::getLeafCondition)
                    .toList(),
                cross(List.of("P387"), List.of(getFields("target", "__EVS_UNKNOWN_VALUE__")))
                    .map(SearchControllerHasPropertyBehaviorTests::getLeafCondition)
                    .toList())
            .map(SearchControllerHasPropertyBehaviorTests::getNestedConditionInput));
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
            union(
                    cross(List.of("P387"), List.of(getFields("target", "GO:0003678"))),
                    cross(List.of("P389"), List.of(getFields("target", "GO:0006281"))))
                .map(SearchControllerHasPropertyBehaviorTests::getLeafFields)
                .toList(),
            List.of(EMPTY_PAGE)));
  }

  private static ObjectNode getLeafCondition(final Arguments arguments) {
    final Object[] values = arguments.get();
    return getLeaf(getFields("qualifier", values[0]), (ObjectNode) values[1]);
  }

  private static ObjectNode getLeafFields(final Arguments arguments) {
    return getFields("qualifiers", getLeafCondition(arguments));
  }

  private static Arguments getOperatorInput(final Arguments arguments) {
    final Object[] values = arguments.get();
    final ObjectNode condition =
        getCondition(
            values[3],
            getFields(
                "conditions",
                List.of(
                    getLeaf((String) values[4], values[5]),
                    getLeaf((String) values[6], values[7]))));
    final ExpectedPage page =
        REVIEWED_OPERATOR_PAGES.get(
            List.of(condition.path("type").asText(), (String) values[5], (String) values[7]));

    return getBehaviorInput(values, condition, page);
  }

  private static Arguments getNegationInput(final Arguments arguments) {
    final Object[] values = arguments.get();
    final ObjectNode condition =
        getNone(getFields("condition", getLeaf((String) values[3], values[4])));

    return getBehaviorInput(values, condition, REVIEWED_NEGATION_PAGES.get((String) values[4]));
  }

  private static Arguments getEmptyConditionInput(final Arguments arguments) {
    final Object[] values = arguments.get();
    final ObjectNode condition = getCondition(values[3], (ObjectNode) values[4]);

    return getBehaviorInput(
        values, condition, REVIEWED_EMPTY_CONDITION_PAGES.get(condition.path("type").asText()));
  }

  private static Arguments getNestedConditionInput(final Arguments arguments) {
    final Object[] values = arguments.get();
    final ObjectNode evidence = (ObjectNode) values[4];
    final ObjectNode condition =
        getAll(
            getFields(
                "conditions",
                List.of(
                    values[3],
                    getNone(
                        getFields(
                            "condition",
                            getAny(getFields("conditions", List.of(evidence, values[5]))))))));

    return getBehaviorInput(
        values, condition, REVIEWED_NEGATION_PAGES.get(evidence.path("target").asText()));
  }

  @SuppressWarnings("unchecked")
  private static ObjectNode getCondition(final Object factory, final ObjectNode fields) {
    return ((Function<ObjectNode, ObjectNode>) factory).apply(fields);
  }

  private static Arguments getBehaviorInput(
      final Object[] values, final ObjectNode condition, final ExpectedPage page) {
    return Arguments.of(values[0], values[1], values[2], getFields("qualifiers", condition), page);
  }

  private static Stream<Arguments> getPropertyInputs() {
    return union(
        getBasicInputs(),
        getQualifiedInputs(),
        getSameEntryInputs(),
        // The loader adds this searchable type without adding it to property metadata.
        cross(
            List.of(NCIT),
            List.of("Logical_Definition"),
            List.of(getOmittedFields()),
            List.of(getOmittedFields()),
            List.of(LOGICAL_DEFINITION_PAGE)));
  }

  @ParameterizedTest(
      name = "{index}: terminology={0}; property={1}; target={2}; qualifiers={3}; expected={4}")
  @MethodSource("getPropertyInputs")
  void testPropertyInputsReturnReviewedExpectedPage(
      final String terminology,
      final String property,
      final ObjectNode targetFields,
      final ObjectNode qualifierFields,
      final ExpectedPage page)
      throws Exception {
    verifyReviewedQuery(terminology, property, targetFields, qualifierFields, page);
  }

  @ParameterizedTest(
      name = "{index}: terminology={0}; property={1}; target={2}; qualifiers={3}; expected={4}")
  @MethodSource("getQualifierLeafInputs")
  void testQualifierLeafInputsReturnReviewedExpectedPage(
      final String terminology,
      final String property,
      final ObjectNode targetFields,
      final ObjectNode qualifierFields,
      final ExpectedPage page)
      throws Exception {
    verifyReviewedQuery(terminology, property, targetFields, qualifierFields, page);
  }

  @ParameterizedTest(
      name = "{index}: terminology={0}; property={1}; target={2}; qualifiers={3}; expected={4}")
  @MethodSource("getQualifierOperatorInputs")
  void testQualifierOperatorsReturnReviewedExpectedPage(
      final String terminology,
      final String property,
      final ObjectNode targetFields,
      final ObjectNode qualifierFields,
      final ExpectedPage page)
      throws Exception {
    verifyReviewedQuery(terminology, property, targetFields, qualifierFields, page);
  }

  private void verifyReviewedQuery(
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
