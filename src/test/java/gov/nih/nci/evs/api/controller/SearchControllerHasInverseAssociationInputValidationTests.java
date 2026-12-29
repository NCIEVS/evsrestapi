package gov.nih.nci.evs.api.controller;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;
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
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;

/** Vary one invalid field at a time so a binding failure cannot mask selector validation. */
@Tag("relationship-plan")
class SearchControllerHasInverseAssociationInputValidationTests
    extends AbstractSearchControllerQueryNodeTests {

  private static Stream<Arguments> getBlankSelectorInputs() {
    return cross(List.of(NCIT), List.of("", " "), List.of("C3224"));
  }

  @ParameterizedTest(name = "{index}: terminology={0}; selector={1}; target={2}")
  @MethodSource("getBlankSelectorInputs")
  void testBlankSelectorReturnsBadRequestWithFieldError(
      final String terminology, final String selector, final String target) {
    final ObjectNode query =
        getQuery(getInputFields("association", selector), getInputFields("target", target));

    final ResponseEntity<String> response = exchangeQuery(terminology, query.toString(), 0, 10);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(getErrorMessage(response)).contains("association").contains("must not be blank");
  }

  private static Stream<Arguments> getUnknownSelectorInputs() {
    return cross(
        List.of(NCIT),
        List.of(
            "__EVS_UNKNOWN_ASSOCIATION__",
            "R105",
            "is_value_for_gdc_property",
            "Is_Value_For_GDC_Propert",
            "s_Value_For_GDC_Property",
            "Is_Value_For_GDC_Propertyx",
            " Is_Value_For_GDC_Property ",
            "Is_Value_For_GDC_Property*"),
        List.of("C3224"));
  }

  @ParameterizedTest(name = "{index}: terminology={0}; selector={1}; target={2}")
  @MethodSource("getUnknownSelectorInputs")
  void testUnknownSelectorReturnsBadRequestWithFieldError(
      final String terminology, final String selector, final String target) {
    final ObjectNode query =
        getQuery(getInputFields("association", selector), getInputFields("target", target));

    final ResponseEntity<String> response = exchangeQuery(terminology, query.toString(), 0, 10);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(getErrorMessage(response))
        .contains("association")
        .contains(selector)
        .contains("ncit 25.12e")
        .contains("isn't an association of")
        .contains("; its associations are ")
        .contains("A32 (Is_Value_For_GDC_Property)");
  }

  private static Stream<Arguments> getMissingSelectorInputs() {
    return cross(
        List.of(NCIT),
        List.of(ThreadLocalMapper.get().createObjectNode(), getInputFields("association", null)),
        List.of("C3224"));
  }

  @ParameterizedTest(name = "{index}: terminology={0}; selector fields={1}")
  @MethodSource("getMissingSelectorInputs")
  void testMissingSelectorReturnsBadRequestNamingField(
      final String terminology, final ObjectNode selectorFields, final String target) {
    final ObjectNode query = getQuery(selectorFields, getInputFields("target", target));

    final ResponseEntity<String> response = exchangeQuery(terminology, query.toString(), 0, 10);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(getErrorMessage(response)).contains("association").contains("must not be blank");
  }

  private static Stream<Arguments> getStructuredInputs() {
    return union(
        cross(
            List.of(NCIT),
            List.of(
                getInputFields("association", Map.of()), getInputFields("association", List.of())),
            List.of(getInputFields("target", "C3224")),
            List.of("association")),
        cross(
            List.of(NCIT),
            List.of(getInputFields("association", "A32")),
            List.of(getInputFields("target", Map.of()), getInputFields("target", List.of())),
            List.of("target")));
  }

  @ParameterizedTest(name = "{index}: terminology={0}; invalid field={3}; selector={1}; target={2}")
  @MethodSource("getStructuredInputs")
  void testStructuredStringFieldReturnsBadRequestWithBindingError(
      final String terminology,
      final ObjectNode selectorFields,
      final ObjectNode targetFields,
      final String field)
      throws Exception {
    postNodeQuery(terminology, getQuery(selectorFields, targetFields), "minimal", 0, 10)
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

  private static Stream<Arguments> getUnknownFieldTerminologies() {
    return cross(List.of(NCIT));
  }

  @ParameterizedTest(name = "{index}: terminology={0}")
  @MethodSource("getUnknownFieldTerminologies")
  void testUnknownFieldReturnsBadRequestNamingField(final String terminology) throws Exception {
    final ObjectNode query =
        getQuery(getInputFields("association", "A32"), getInputFields("target", "C3224"));
    query.put("source", "NCI");

    postNodeQuery(terminology, query, "minimal", 0, 10)
        .andExpect(status().isBadRequest())
        .andExpect(
            result ->
                assertThat(result.getResolvedException())
                    .isInstanceOf(HttpMessageNotReadableException.class)
                    .hasMessageContaining("source"));
  }

  private static ObjectNode getQuery(
      final ObjectNode selectorFields, final ObjectNode targetFields) {
    final ObjectNode query =
        ThreadLocalMapper.get().createObjectNode().put("type", "HasInverseAssociation");
    query.setAll(selectorFields);
    query.setAll(targetFields);

    return query;
  }

  private static ObjectNode getInputFields(final String field, final Object value) {
    return ThreadLocalMapper.get()
        .createObjectNode()
        .set(field, ThreadLocalMapper.get().valueToTree(value));
  }
}
