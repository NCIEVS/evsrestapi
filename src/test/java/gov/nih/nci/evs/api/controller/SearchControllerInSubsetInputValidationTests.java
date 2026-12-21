package gov.nih.nci.evs.api.controller;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.node.ObjectNode;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/** A missing target must not widen a single-subset predicate to membership in any subset. */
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
}
