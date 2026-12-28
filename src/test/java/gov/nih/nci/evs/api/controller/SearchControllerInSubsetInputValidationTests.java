package gov.nih.nci.evs.api.controller;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.node.ObjectNode;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;

/** Invalid request shapes must fail before subset membership is searched. */
class SearchControllerInSubsetInputValidationTests extends AbstractSearchControllerQueryNodeTests {

  private static Stream<Arguments> getMissingTargetInputs() {
    return cross(
        List.of(NCIT),
        List.of(
            ThreadLocalMapper.get().createObjectNode(),
            ThreadLocalMapper.get().createObjectNode().putNull("target")));
  }

  @ParameterizedTest(name = "{index}: terminology={0}; target fields={1}")
  @MethodSource("getMissingTargetInputs")
  void testMissingTargetReturnsBadRequestNamingTarget(
      final String terminology, final ObjectNode targetFields) throws Exception {
    final ObjectNode query = ThreadLocalMapper.get().createObjectNode().put("type", "InSubset");
    query.setAll(targetFields);

    final ResponseEntity<String> response = exchangeQuery(terminology, query.toString(), 0, 10);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(getErrorMessage(response)).contains("target").contains("must not be null");
  }

  private static Stream<Arguments> getStructuredTargetInputs() {
    return cross(List.of(NCIT), List.of(Map.of(), List.of()));
  }

  @ParameterizedTest(name = "{index}: terminology={0}; target={1}")
  @MethodSource("getStructuredTargetInputs")
  void testStructuredTargetReturnsBadRequestWithTargetBindingError(
      final String terminology, final Object target) throws Exception {
    final ObjectNode query = ThreadLocalMapper.get().createObjectNode().put("type", "InSubset");
    query.set("target", ThreadLocalMapper.get().valueToTree(target));

    postNodeQuery(terminology, query, "minimal", 0, 10)
        .andExpect(status().isBadRequest())
        .andExpect(
            result ->
                assertThat(result.getResolvedException())
                    .isInstanceOf(HttpMessageNotReadableException.class)
                    .cause()
                    .isInstanceOfSatisfying(
                        JsonMappingException.class,
                        error ->
                            assertThat(error.getPath())
                                .extracting(JsonMappingException.Reference::getFieldName)
                                .contains("target")));
  }

  private static Stream<Arguments> getUnknownFieldTerminologies() {
    return cross(List.of(NCIT));
  }

  @ParameterizedTest(name = "{index}: terminology={0}")
  @MethodSource("getUnknownFieldTerminologies")
  void testUnknownFieldWithValidTargetReturnsBadRequestNamingField(final String terminology)
      throws Exception {
    final ObjectNode query =
        ThreadLocalMapper.get()
            .createObjectNode()
            .put("type", "InSubset")
            .put("target", "C81224")
            .put("subsetCode", "C81224");

    postNodeQuery(terminology, query, "minimal", 0, 10)
        .andExpect(status().isBadRequest())
        .andExpect(
            result ->
                assertThat(result.getResolvedException())
                    .isInstanceOf(HttpMessageNotReadableException.class)
                    .hasMessageContaining("subsetCode"));
  }
}
