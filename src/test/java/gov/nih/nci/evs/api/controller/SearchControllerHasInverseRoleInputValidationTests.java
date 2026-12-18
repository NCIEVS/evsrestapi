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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;

/** Seventeen rejected standalone HasInverseRole requests against NCIt 25.12e. */
@Tag("relationship-plan")
class SearchControllerHasInverseRoleInputValidationTests
    extends AbstractSearchControllerQueryNodeTests {

  private static Stream<Arguments> getInvalidSelectorInputs() {
    return cross(
        List.of(
            "",
            " ",
            "__EVS_UNKNOWN_ROLE__",
            "A32",
            "disease_has_abnormal_cell",
            "Disease_Has_Abnormal_Cel",
            "isease_Has_Abnormal_Cell",
            "Disease_Has_Abnormal_Cellx",
            " Disease_Has_Abnormal_Cell ",
            "Disease_Has_Abnormal_Cell*"),
        List.of("C3224"));
  }

  @ParameterizedTest(name = "{index}: selector={0}; target={1}")
  @MethodSource("getInvalidSelectorInputs")
  void testInvalidSelectorReturnsBadRequestWithFieldError(
      final String selector, final String target) {
    final ObjectNode query =
        getQuery(getInputFields("role", selector), getInputFields("target", target));

    final ResponseEntity<String> response =
        exchangeQuery(REQUESTED_TERMINOLOGY, query.toString(), 0, 10);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(getErrorMessage(response))
        .contains("role")
        .contains(selector)
        .contains("ncit 25.12e")
        .contains("isn't a role of")
        .contains("R105 (Disease_Has_Abnormal_Cell)");
  }

  private static Stream<Arguments> getMissingSelectorInputs() {
    return cross(
        List.of(ThreadLocalMapper.get().createObjectNode(), getInputFields("role", null)),
        List.of("C3224"));
  }

  @ParameterizedTest(name = "{index}: selector fields={0}")
  @MethodSource("getMissingSelectorInputs")
  void testMissingSelectorReturnsBadRequestNamingField(
      final ObjectNode selectorFields, final String target) {
    final ObjectNode query = getQuery(selectorFields, getInputFields("target", target));

    final ResponseEntity<String> response =
        exchangeQuery(REQUESTED_TERMINOLOGY, query.toString(), 0, 10);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(getErrorMessage(response)).contains("role");
  }

  private static Stream<Arguments> getStructuredInputs() {
    return union(
        cross(
            List.of(getInputFields("role", Map.of()), getInputFields("role", List.of())),
            List.of(getInputFields("target", "C3224")),
            List.of("role")),
        cross(
            List.of(getInputFields("role", "R105")),
            List.of(getInputFields("target", Map.of()), getInputFields("target", List.of())),
            List.of("target")));
  }

  @ParameterizedTest(name = "{index}: invalid field={2}; selector={0}; target={1}")
  @MethodSource("getStructuredInputs")
  void testStructuredStringFieldReturnsBadRequestWithBindingError(
      final ObjectNode selectorFields, final ObjectNode targetFields, final String field)
      throws Exception {
    postNodeQuery(getQuery(selectorFields, targetFields), "minimal", 0, 10)
        .andExpect(status().isBadRequest())
        .andExpect(
            result -> {
              assertThat(result.getResolvedException())
                  .isInstanceOf(HttpMessageNotReadableException.class);
              final JsonMappingException error =
                  (JsonMappingException) result.getResolvedException().getCause();
              assertThat(error.getPath())
                  .extracting(JsonMappingException.Reference::getFieldName)
                  .contains(field);
            });
  }

  @Test
  void testUnknownFieldReturnsBadRequestNamingField() throws Exception {
    final ObjectNode query =
        getQuery(getInputFields("role", "R105"), getInputFields("target", "C3224"));
    query.put("source", "NCI");

    postNodeQuery(query, "minimal", 0, 10)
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
        ThreadLocalMapper.get().createObjectNode().put("type", "HasInverseRole");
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
