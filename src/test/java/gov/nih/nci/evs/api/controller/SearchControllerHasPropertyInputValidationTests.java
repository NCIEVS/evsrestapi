package gov.nih.nci.evs.api.controller;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;
import static gov.nih.nci.evs.api.testhelpers.PropertyQueryInputs.getFields;
import static gov.nih.nci.evs.api.testhelpers.PropertyQueryInputs.getLeaf;
import static gov.nih.nci.evs.api.testhelpers.PropertyQueryInputs.getOmittedFields;
import static gov.nih.nci.evs.api.testhelpers.PropertyQueryInputs.getPropertyQuery;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.node.ObjectNode;
import gov.nih.nci.evs.api.testhelpers.PropertyQueryInputs;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;

/** Reject one invalid input at a time so binding cannot mask a catalog check. */
@Tag("has-property-plan")
class SearchControllerHasPropertyInputValidationTests
    extends AbstractSearchControllerQueryNodeTests {

  private static Stream<Arguments> getBeanRejectedInputs() {
    return union(
        cross(
            List.of(NCIT),
            List.of(
                getPropertyQuery(
                    getFields("property", ""),
                    getFields("target", "DNA repair"),
                    getOmittedFields()),
                getPropertyQuery(
                    getFields("property", " "),
                    getFields("target", "DNA repair"),
                    getOmittedFields()),
                getPropertyQuery(
                    getOmittedFields(), getFields("target", "DNA repair"), getOmittedFields()),
                getPropertyQuery(
                    getFields("property", null),
                    getFields("target", "DNA repair"),
                    getOmittedFields())),
            List.of("property"),
            List.of("must not be blank")),
        cross(
                List.of(NCIT),
                List.of("P211"),
                List.of(getFields("target", "DNA repair")),
                cross(
                        List.of(
                            getOmittedFields(),
                            getFields("qualifier", null),
                            getFields("qualifier", ""),
                            getFields("qualifier", " ")),
                        List.of(getFields("target", "TAS")))
                    .map(SearchControllerHasPropertyInputValidationTests::getLeafCondition)
                    .toList(),
                List.of("qualifier"),
                List.of("must not be blank"))
            .map(SearchControllerHasPropertyInputValidationTests::getQualifierQueryInput),
        cross(
                List.of(NCIT),
                List.of("P211"),
                List.of(getFields("target", "DNA repair")),
                cross(
                        List.<Function<ObjectNode, ObjectNode>>of(
                            PropertyQueryInputs::getAll, PropertyQueryInputs::getAny),
                        List.of(getOmittedFields(), getFields("conditions", null)))
                    .map(SearchControllerHasPropertyInputValidationTests::getCondition)
                    .toList(),
                List.of("conditions"),
                List.of("must not be null"))
            .map(SearchControllerHasPropertyInputValidationTests::getQualifierQueryInput),
        cross(
                List.of(NCIT),
                List.of("P211"),
                List.of(getFields("target", "DNA repair")),
                cross(
                        List.<Function<ObjectNode, ObjectNode>>of(
                            PropertyQueryInputs::getAll, PropertyQueryInputs::getAny),
                        List.of(
                            getFields(
                                "conditions", ThreadLocalMapper.get().createArrayNode().addNull())))
                    .map(SearchControllerHasPropertyInputValidationTests::getCondition)
                    .toList(),
                List.of("conditions"),
                List.of("must not be null"))
            .map(SearchControllerHasPropertyInputValidationTests::getQualifierQueryInput),
        cross(
                List.of(NCIT),
                List.of("P211"),
                List.of(getFields("target", "DNA repair")),
                cross(
                        List.<Function<ObjectNode, ObjectNode>>of(PropertyQueryInputs::getNone),
                        List.of(getOmittedFields(), getFields("condition", null)))
                    .map(SearchControllerHasPropertyInputValidationTests::getCondition)
                    .toList(),
                List.of("condition"),
                List.of("must not be null"))
            .map(SearchControllerHasPropertyInputValidationTests::getQualifierQueryInput),
        cross(
                List.of(NCIT),
                List.of("P211"),
                List.of(getFields("target", "DNA repair")),
                union(
                        cross(
                            List.<Function<ObjectNode, ObjectNode>>of(
                                PropertyQueryInputs::getAll, PropertyQueryInputs::getAny),
                            cross(
                                    List.of(getFields("qualifier", null)),
                                    List.of(getFields("target", "TAS")))
                                .map(
                                    SearchControllerHasPropertyInputValidationTests
                                        ::getLeafCondition)
                                .map(leaf -> getFields("conditions", List.of(leaf)))
                                .toList()),
                        cross(
                            List.<Function<ObjectNode, ObjectNode>>of(PropertyQueryInputs::getNone),
                            cross(
                                    List.of(getFields("qualifier", null)),
                                    List.of(getFields("target", "TAS")))
                                .map(
                                    SearchControllerHasPropertyInputValidationTests
                                        ::getLeafCondition)
                                .map(leaf -> getFields("condition", leaf))
                                .toList()))
                    .map(SearchControllerHasPropertyInputValidationTests::getCondition)
                    .toList(),
                List.of("qualifier"),
                List.of("must not be blank"))
            .map(SearchControllerHasPropertyInputValidationTests::getQualifierQueryInput));
  }

  @ParameterizedTest(name = "{index}: terminology={0}; field={2}; query={1}")
  @MethodSource("getBeanRejectedInputs")
  void testInvalidRequiredFieldReturnsBadRequestWithConstraint(
      final String terminology,
      final ObjectNode query,
      final String field,
      final String constraint) {
    final var response = exchangeQuery(terminology, query.toString(), 0, 10);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(getErrorMessage(response)).contains(field).contains(constraint);
  }

  private static Stream<Arguments> getUnknownPropertySelectors() {
    return cross(
        List.of(NCIT),
        List.of(
            "__EVS_UNKNOWN_PROPERTY__",
            "R105",
            "go_annotation",
            "GO_Annotatio",
            "O_Annotation",
            "GO_Annotationx",
            " GO_Annotation ",
            "GO_Annotation*"));
  }

  @ParameterizedTest(name = "{index}: terminology={0}; selector={1}")
  @MethodSource("getUnknownPropertySelectors")
  void testUnknownPropertyReturnsBadRequestWithAvailableChoices(
      final String terminology, final String selector) {
    final ObjectNode query =
        getPropertyQuery(
            getFields("property", selector), getFields("target", "DNA repair"), getOmittedFields());
    final var response = exchangeQuery(terminology, query.toString(), 0, 10);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(getErrorMessage(response))
        .contains("property")
        .contains(selector)
        .contains("ncit 25.12e")
        .contains("P211 (GO_Annotation)");
  }

  private static Stream<Arguments> getUnknownQualifierSelectors() {
    return cross(
        List.of(NCIT),
        List.of(
            "__EVS_UNKNOWN_QUALIFIER__",
            "P211",
            "GO-EVI",
            "go-ev",
            "o-evi",
            "go-evix",
            " go-evi ",
            "go-evi*"));
  }

  @ParameterizedTest(name = "{index}: terminology={0}; selector={1}")
  @MethodSource("getUnknownQualifierSelectors")
  void testUnknownQualifierReturnsBadRequestWithAvailableChoices(
      final String terminology, final String selector) {
    final ObjectNode query =
        getPropertyQuery(
            getFields("property", "P211"),
            getFields("target", "DNA repair"),
            getFields("qualifiers", getLeaf(selector, "TAS")));
    final var response = exchangeQuery(terminology, query.toString(), 0, 10);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(getErrorMessage(response))
        .contains("qualifier")
        .contains(selector)
        .contains("ncit 25.12e")
        .contains("P389 (go-evi)");
  }

  private static Stream<Arguments> getNestedUnknownSelectors() {
    return cross(
            List.of(NCIT),
            List.of("P211"),
            List.of(getFields("target", "DNA repair")),
            union(
                    cross(
                        List.<Function<ObjectNode, ObjectNode>>of(
                            PropertyQueryInputs::getAll, PropertyQueryInputs::getAny),
                        cross(
                                cross(
                                        List.of(getFields("qualifier", "P389")),
                                        List.of(getFields("target", "TAS")))
                                    .map(
                                        SearchControllerHasPropertyInputValidationTests
                                            ::getLeafCondition)
                                    .toList(),
                                cross(
                                        List.of(
                                            getFields("qualifier", "__EVS_UNKNOWN_QUALIFIER__")),
                                        List.of(getFields("target", "TAS")))
                                    .map(
                                        SearchControllerHasPropertyInputValidationTests
                                            ::getLeafCondition)
                                    .toList())
                            .map(
                                pair ->
                                    getFields("conditions", List.of(pair.get()[0], pair.get()[1])))
                            .toList()),
                    cross(
                        List.<Function<ObjectNode, ObjectNode>>of(PropertyQueryInputs::getNone),
                        cross(
                                List.of(getFields("qualifier", "__EVS_UNKNOWN_QUALIFIER__")),
                                List.of(getFields("target", "TAS")))
                            .map(SearchControllerHasPropertyInputValidationTests::getLeafCondition)
                            .map(leaf -> getFields("condition", leaf))
                            .toList()))
                .map(SearchControllerHasPropertyInputValidationTests::getCondition)
                .toList())
        .map(SearchControllerHasPropertyInputValidationTests::getQualifierQueryInput);
  }

  @ParameterizedTest(name = "{index}: terminology={0}; query={1}")
  @MethodSource("getNestedUnknownSelectors")
  void testNestedUnknownQualifierReturnsBadRequestDespiteOtherBranches(
      final String terminology, final ObjectNode query) {
    final var response = exchangeQuery(terminology, query.toString(), 0, 10);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(getErrorMessage(response))
        .contains("qualifier")
        .contains("__EVS_UNKNOWN_QUALIFIER__")
        .contains("ncit 25.12e")
        .contains("P389 (go-evi)");
  }

  private static Stream<Arguments> getBindingRejectedInputs() {
    return union(
        cross(
            List.of(NCIT),
            List.of(
                getPropertyQuery(
                    getFields("property", Map.of()),
                    getFields("target", "DNA repair"),
                    getOmittedFields()),
                getPropertyQuery(
                    getFields("property", List.of()),
                    getFields("target", "DNA repair"),
                    getOmittedFields())),
            List.of("property")),
        cross(
            List.of(NCIT),
            List.of(
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", Map.of()),
                    getOmittedFields()),
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", List.of()),
                    getOmittedFields())),
            List.of("target")),
        cross(
            List.of(NCIT),
            List.of(
                getPropertyQuery(
                        getFields("property", "P211"),
                        getFields("target", "DNA repair"),
                        getOmittedFields())
                    .put("source", "NCI")),
            List.of("source")),
        cross(
                List.of(NCIT),
                List.of("P211"),
                List.of(getFields("target", "DNA repair")),
                List.<Object>of(
                    List.of(),
                    "not-an-object",
                    getOmittedFields(),
                    getFields("type", null),
                    getFields("type", "propertyqualifier")),
                List.of("qualifiers"))
            .map(SearchControllerHasPropertyInputValidationTests::getQualifierQueryInput),
        cross(
                List.of(NCIT),
                List.of("P211"),
                List.of(getFields("target", "DNA repair")),
                List.of(getLeaf("P389", "TAS").put("source", "NCI")),
                List.of("source"))
            .map(SearchControllerHasPropertyInputValidationTests::getQualifierQueryInput),
        cross(
                List.of(NCIT),
                List.of("P211"),
                List.of(getFields("target", "DNA repair")),
                cross(
                        List.of(
                            getFields("qualifier", Map.of()), getFields("qualifier", List.of())),
                        List.of(getFields("target", "TAS")))
                    .map(SearchControllerHasPropertyInputValidationTests::getLeafCondition)
                    .toList(),
                List.of("qualifier"))
            .map(SearchControllerHasPropertyInputValidationTests::getQualifierQueryInput),
        cross(
                List.of(NCIT),
                List.of("P211"),
                List.of(getFields("target", "DNA repair")),
                cross(
                        List.of(getFields("qualifier", "P389")),
                        List.of(getFields("target", Map.of()), getFields("target", List.of())))
                    .map(SearchControllerHasPropertyInputValidationTests::getLeafCondition)
                    .toList(),
                List.of("target"))
            .map(SearchControllerHasPropertyInputValidationTests::getQualifierQueryInput),
        cross(
                List.of(NCIT),
                List.of("P211"),
                List.of(getFields("target", "DNA repair")),
                cross(
                        List.<Function<ObjectNode, ObjectNode>>of(
                            PropertyQueryInputs::getAll, PropertyQueryInputs::getAny),
                        List.of(getFields("conditions", Map.of())))
                    .map(SearchControllerHasPropertyInputValidationTests::getCondition)
                    .toList(),
                List.of("conditions"))
            .map(SearchControllerHasPropertyInputValidationTests::getQualifierQueryInput),
        cross(
                List.of(NCIT),
                List.of("P211"),
                List.of(getFields("target", "DNA repair")),
                cross(
                        List.<Function<ObjectNode, ObjectNode>>of(PropertyQueryInputs::getNone),
                        List.of(getFields("condition", List.of())))
                    .map(SearchControllerHasPropertyInputValidationTests::getCondition)
                    .toList(),
                List.of("condition"))
            .map(SearchControllerHasPropertyInputValidationTests::getQualifierQueryInput));
  }

  @ParameterizedTest(name = "{index}: terminology={0}; field={2}; query={1}")
  @MethodSource("getBindingRejectedInputs")
  void testMalformedFieldReturnsBadRequestWithBindingPath(
      final String terminology, final ObjectNode query, final String field) throws Exception {
    postNodeQuery(terminology, query, "minimal", 0, 10)
        .andExpect(status().isBadRequest())
        .andExpect(
            result ->
                assertThat(result.getResolvedException())
                    .isInstanceOf(HttpMessageNotReadableException.class)
                    // Jackson's path identifies the field omitted by the outer parse error.
                    .cause()
                    .isInstanceOfSatisfying(
                        JsonMappingException.class,
                        error ->
                            assertThat(error.getPath())
                                .extracting(JsonMappingException.Reference::getFieldName)
                                .contains(field)));
  }

  private static ObjectNode getLeafCondition(final Arguments arguments) {
    final Object[] values = arguments.get();
    return getLeaf((ObjectNode) values[0], (ObjectNode) values[1]);
  }

  @SuppressWarnings("unchecked")
  private static ObjectNode getCondition(final Arguments arguments) {
    final Object[] values = arguments.get();
    return ((Function<ObjectNode, ObjectNode>) values[0]).apply((ObjectNode) values[1]);
  }

  private static Arguments getQualifierQueryInput(final Arguments arguments) {
    final Object[] values = arguments.get();
    final Object[] queryArguments = new Object[values.length - 2];
    queryArguments[0] = values[0];
    queryArguments[1] =
        getPropertyQuery(
            getFields("property", values[1]),
            (ObjectNode) values[2],
            getFields("qualifiers", values[3]));
    // Preserve each group's error assertions after composing its request from the product.
    System.arraycopy(values, 4, queryArguments, 2, values.length - 4);

    return Arguments.of(queryArguments);
  }
}
