package gov.nih.nci.evs.api.query;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import gov.nih.nci.evs.api.configuration.JacksonConfiguration;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Use independent JSON and Java literals so a shared conversion cannot hide trimming or escape
 * decoding errors in both the input and its expectation.
 */
@Tag("relationship-plan")
class JsonStringDeserializationTests {
  private final ObjectMapper mapper = new JacksonConfiguration().objectMapper();

  private static Stream<Arguments> getWhitespaceInputs() {
    return union(
        cross(List.of("\"\""), List.of("")),
        cross(List.of("\" \""), List.of(" ")),
        cross(List.of("\"   \""), List.of("   ")),
        cross(List.of("\"\\t\""), List.of("\t")),
        cross(List.of("\"\\n\""), List.of("\n")),
        cross(List.of("\"\\u2003\""), List.of("\u2003")));
  }

  @ParameterizedTest(name = "{index}: JSON={0}")
  @MethodSource("getWhitespaceInputs")
  void testWhitespaceStringPreservesExactValue(final String json, final String expected)
      throws Exception {
    final String actual = mapper.readValue(json, String.class);

    assertThat(actual).isEqualTo(expected);
    assertThat(actual.length()).isEqualTo(expected.length());
    assertThat(actual.codePoints().toArray()).containsExactly(expected.codePoints().toArray());
  }
}
