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
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.node.ObjectNode;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.List;
import java.util.Map;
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
            List.of(
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields(
                        "qualifiers", getLeaf(getOmittedFields(), getFields("target", "TAS")))),
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields(
                        "qualifiers",
                        getLeaf(getFields("qualifier", null), getFields("target", "TAS")))),
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields("qualifiers", getLeaf("", "TAS"))),
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields("qualifiers", getLeaf(" ", "TAS")))),
            List.of("qualifier"),
            List.of("must not be blank")),
        cross(
            List.of(NCIT),
            List.of(
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields("qualifiers", getAll(getOmittedFields()))),
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields("qualifiers", getAll(getFields("conditions", null)))),
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields("qualifiers", getAny(getOmittedFields()))),
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields("qualifiers", getAny(getFields("conditions", null))))),
            List.of("conditions"),
            List.of("must not be null")),
        cross(
            List.of(NCIT),
            List.of(
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields(
                        "qualifiers",
                        getAll(
                            getFields(
                                "conditions",
                                ThreadLocalMapper.get().createArrayNode().addNull())))),
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields(
                        "qualifiers",
                        getAny(
                            getFields(
                                "conditions",
                                ThreadLocalMapper.get().createArrayNode().addNull()))))),
            List.of("conditions"),
            List.of("must not be null")),
        cross(
            List.of(NCIT),
            List.of(
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields("qualifiers", getNone(getOmittedFields()))),
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields("qualifiers", getNone(getFields("condition", null))))),
            List.of("condition"),
            List.of("must not be null")),
        cross(
            List.of(NCIT),
            List.of(
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields(
                        "qualifiers",
                        getAll(
                            getFields(
                                "conditions",
                                List.of(
                                    getLeaf(
                                        getFields("qualifier", null),
                                        getFields("target", "TAS"))))))),
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields(
                        "qualifiers",
                        getAny(
                            getFields(
                                "conditions",
                                List.of(
                                    getLeaf(
                                        getFields("qualifier", null),
                                        getFields("target", "TAS"))))))),
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields(
                        "qualifiers",
                        getNone(
                            getFields(
                                "condition",
                                getLeaf(
                                    getFields("qualifier", null), getFields("target", "TAS"))))))),
            List.of("qualifier"),
            List.of("must not be blank")));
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
        List.of(
            getPropertyQuery(
                getFields("property", "P211"),
                getFields("target", "DNA repair"),
                getFields(
                    "qualifiers",
                    getAll(
                        getFields(
                            "conditions",
                            List.of(
                                getLeaf("P389", "TAS"),
                                getLeaf("__EVS_UNKNOWN_QUALIFIER__", "TAS")))))),
            getPropertyQuery(
                getFields("property", "P211"),
                getFields("target", "DNA repair"),
                getFields(
                    "qualifiers",
                    getAny(
                        getFields(
                            "conditions",
                            List.of(
                                getLeaf("P389", "TAS"),
                                getLeaf("__EVS_UNKNOWN_QUALIFIER__", "TAS")))))),
            getPropertyQuery(
                getFields("property", "P211"),
                getFields("target", "DNA repair"),
                getFields(
                    "qualifiers",
                    getNone(
                        getFields("condition", getLeaf("__EVS_UNKNOWN_QUALIFIER__", "TAS")))))));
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
            List.of(
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields("qualifiers", List.of())),
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields("qualifiers", "not-an-object")),
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields("qualifiers", getOmittedFields())),
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields("qualifiers", getFields("type", null))),
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields("qualifiers", getFields("type", "propertyqualifier")))),
            List.of("qualifiers")),
        cross(
            List.of(NCIT),
            List.of(
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields("qualifiers", getLeaf("P389", "TAS").put("source", "NCI")))),
            List.of("source")),
        cross(
            List.of(NCIT),
            List.of(
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields(
                        "qualifiers",
                        getLeaf(getFields("qualifier", Map.of()), getFields("target", "TAS")))),
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields(
                        "qualifiers",
                        getLeaf(getFields("qualifier", List.of()), getFields("target", "TAS"))))),
            List.of("qualifier")),
        cross(
            List.of(NCIT),
            List.of(
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields("qualifiers", getLeaf("P389", Map.of()))),
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields("qualifiers", getLeaf("P389", List.of())))),
            List.of("target")),
        cross(
            List.of(NCIT),
            List.of(
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields("qualifiers", getAll(getFields("conditions", Map.of())))),
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields("qualifiers", getAny(getFields("conditions", Map.of()))))),
            List.of("conditions")),
        cross(
            List.of(NCIT),
            List.of(
                getPropertyQuery(
                    getFields("property", "P211"),
                    getFields("target", "DNA repair"),
                    getFields("qualifiers", getNone(getFields("condition", List.of()))))),
            List.of("condition")));
  }

  @ParameterizedTest(name = "{index}: terminology={0}; field={2}; query={1}")
  @MethodSource("getBindingRejectedInputs")
  void testMalformedFieldReturnsBadRequestWithBindingPath(
      final String terminology, final ObjectNode query, final String field) throws Exception {
    postNodeQuery(terminology, query, "minimal", 0, 10)
        .andExpect(status().isBadRequest())
        .andExpect(
            result -> {
              assertThat(result.getResolvedException())
                  .isInstanceOf(HttpMessageNotReadableException.class);
              // Spring's wrapper omits the field, so use the Jackson path to identify the bad
              // input.
              final JsonMappingException error =
                  (JsonMappingException) result.getResolvedException().getCause();
              assertThat(error.getPath())
                  .extracting(JsonMappingException.Reference::getFieldName)
                  .contains(field);
            });
  }
}
