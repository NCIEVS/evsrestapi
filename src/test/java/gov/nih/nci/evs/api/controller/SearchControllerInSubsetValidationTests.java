package gov.nih.nci.evs.api.controller;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/** Invalid request shapes must fail before subset membership is searched. */
class SearchControllerInSubsetValidationTests extends AbstractSearchControllerQueryNodeTests {

  private static Stream<Arguments> getRejectedQueriesWithExpectedErrors() {
    return union(
        // A missing target cannot identify a subset; reject it before query construction fails.
        cross(
            List.of(NCIT),
            List.of("{\"type\":\"InSubset\"}", "{\"type\":\"InSubset\",\"target\":null}"),
            List.of(List.of("target", "must not be null"))),
        // Objects and arrays cannot name a subset; the error must identify the target field.
        cross(
            List.of(NCIT),
            List.of(
                "{\"type\":\"InSubset\",\"target\":{}}", "{\"type\":\"InSubset\",\"target\":[]}"),
            List.of(List.of("target", "Cannot deserialize"))),
        // A valid target prevents a required-field error from masking an unsupported field.
        cross(
            List.of(NCIT),
            List.of("{\"type\":\"InSubset\",\"target\":\"C81224\",\"subsetCode\":\"C81224\"}"),
            List.of(List.of("subsetCode", "Unrecognized field"))));
  }

  @ParameterizedTest(name = "{index}: terminology={0}; query={1}; expected error={2}")
  @MethodSource("getRejectedQueriesWithExpectedErrors")
  void testRejectedQueryReturnsBadRequestWithExpectedError(
      final String terminology, final String query, final List<String> expectedErrorParts)
      throws Exception {
    final ResponseEntity<String> response = exchangeQuery(terminology, query, 0, 10);

    // Field and reason make the response useful; Jackson's surrounding wording may change.
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(getErrorMessage(response)).contains(expectedErrorParts.toArray(String[]::new));
  }
}
