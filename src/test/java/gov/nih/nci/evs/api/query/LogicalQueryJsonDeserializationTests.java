package gov.nih.nci.evs.api.query;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import gov.nih.nci.evs.api.configuration.JacksonConfiguration;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Prove representation equivalence here, then use one null representative in endpoint tests. */
class LogicalQueryJsonDeserializationTests {
  private final ObjectMapper mapper = new JacksonConfiguration().objectMapper();

  private record Binding(String type, String field, Function<EvsQuery, Object> value) {
    @Override
    public String toString() {
      return type;
    }

    String getJson(final String fields) {
      return "{\"type\":\"" + type + "\"" + fields + "}";
    }
  }

  private static final Binding AND =
      new Binding("And", "children", query -> ((And) query).getChildren());
  private static final Binding OR =
      new Binding("Or", "children", query -> ((Or) query).getChildren());
  private static final Binding NOT = new Binding("Not", "child", query -> ((Not) query).getChild());

  private static Stream<Arguments> getMissingInputs() {
    return cross(List.of(AND, OR, NOT), List.of(false, true));
  }

  @ParameterizedTest(name = "{index}: {0}; explicit null={1}")
  @MethodSource("getMissingInputs")
  void testOmissionAndExplicitNullBindToNull(final Binding binding, final boolean hasExplicitNull)
      throws Exception {
    final String fields = hasExplicitNull ? ",\"" + binding.field() + "\":null" : "";
    assertThat(binding.value().apply(mapper.readValue(binding.getJson(fields), EvsQuery.class)))
        .isNull();
  }

  private static Stream<Arguments> getMalformedInputs() {
    return union(
        cross(
            List.of(AND, OR),
            List.of(
                "\"\"",
                "\" \"",
                "\"\\t\"",
                "1",
                "true",
                "{}",
                "[1]",
                "[true]",
                "[\"Exact\"]",
                "[{}]",
                "[{\"type\":\"Unknown\"}]")),
        cross(
            List.of(NOT),
            List.of(
                "\"\"", "\" \"", "\"\\t\"", "1", "true", "[]", "{}", "{\"type\":\"Unknown\"}")));
  }

  @ParameterizedTest(name = "{index}: {0}; malformed value={1}")
  @MethodSource("getMalformedInputs")
  void testMalformedChildFailsBinding(final Binding binding, final String value) {
    final String json = binding.getJson(",\"" + binding.field() + "\":" + value);
    assertThatThrownBy(() -> mapper.readValue(json, EvsQuery.class))
        .isInstanceOf(JsonProcessingException.class);
  }

  private static Stream<Arguments> getRoundTripInputs() {
    return cross(
        List.of(
            "{\"type\":\"And\",\"children\":[]}",
            "{\"type\":\"Or\",\"children\":[]}",
            "{\"type\":\"Not\",\"child\":{\"type\":\"Exact\",\"term\":\"C12971\"}}",
            "{\"type\":\"And\",\"children\":[{\"type\":\"Or\",\"children\":[]},{\"type\":\"Not\",\"child\":{\"type\":\"And\",\"children\":[]}}]}"));
  }

  @ParameterizedTest
  @MethodSource("getRoundTripInputs")
  void testValidTreeRoundTripPreservesLiteralShape(final String json) throws Exception {
    final String serialized = mapper.writeValueAsString(mapper.readValue(json, EvsQuery.class));
    assertThat(mapper.readTree(serialized)).isEqualTo(mapper.readTree(json));
    assertThat(mapper.<JsonNode>valueToTree(mapper.readValue(serialized, EvsQuery.class)))
        .isEqualTo(mapper.readTree(json));
  }
}
