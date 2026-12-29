package gov.nih.nci.evs.api.query;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import gov.nih.nci.evs.api.configuration.JacksonConfiguration;
import gov.nih.nci.evs.api.testhelpers.QueryJsonExamples;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.BeanWrapperImpl;

/** Use registered node types and literal fixtures to keep the shared JSON contract explicit. */
class QueryJsonCodecTests {

  private static final Map<String, String> SAMPLE_BODY_BY_NODE_TYPE =
      QueryJsonExamples.getBodyByNodeType();

  private final ObjectMapper mapper = new JacksonConfiguration().objectMapper();

  // Test global mapping classes once, rather than crossing them with every node's input matrix.
  // docs/README.md records their values and the field-wiring/controller coverage kept separately.
  private record StringField(String value) {}

  private static Stream<Arguments> getStringFieldMappings() {
    return Stream.of(
        Arguments.of("{}", null, "{}", null),
        Arguments.of("{\"value\":null}", null, "{}", null),
        Arguments.of("{\"value\":\"\"}", "", "{}", null),
        Arguments.of("{\"value\":0}", "0", "{\"value\":\"0\"}", "0"),
        Arguments.of("{\"value\":1.5}", "1.5", "{\"value\":\"1.5\"}", "1.5"),
        Arguments.of("{\"value\":true}", "true", "{\"value\":\"true\"}", "true"),
        Arguments.of("{\"value\":false}", "false", "{\"value\":\"false\"}", "false"));
  }

  private static Stream<Arguments> getStructuredStringFieldInputs() {
    return cross(List.of("{\"value\":{}}", "{\"value\":[]}"));
  }

  private static Stream<JsonSubTypes.Type> getQueryRegistrations() {
    return Arrays.stream(EvsQuery.class.getAnnotation(JsonSubTypes.class).value());
  }

  private static Stream<Arguments> getRegisteredQueryExamples() {
    return getQueryRegistrations()
        .map(
            registration ->
                Arguments.of(
                    registration.name(),
                    registration.value().asSubclass(EvsQuery.class),
                    SAMPLE_BODY_BY_NODE_TYPE.get(registration.name())));
  }

  private static Class<? extends EvsQuery> getRegisteredQueryType(final String name) {
    return getQueryRegistrations()
        .filter(registration -> registration.name().equals(name))
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("Unregistered query type: " + name))
        .value()
        .asSubclass(EvsQuery.class);
  }

  private static Stream<Arguments> getWhitespaceInputs() {
    return union(
        cross(List.of("\"\""), List.of("")),
        cross(List.of("\" \""), List.of(" ")),
        cross(List.of("\"   \""), List.of("   ")),
        cross(List.of("\"\\t\""), List.of("\t")),
        cross(List.of("\"\\n\""), List.of("\n")),
        cross(List.of("\"\\u2003\""), List.of("\u2003")));
  }

  private static Stream<Arguments> getQueryStringFields() {
    return union(
        cross(
            List.of("{\"type\":\"HasRole\",\"role\":\"\\u2003\",\"target\":\"C36873\"}"),
            List.of("role")),
        cross(
            List.of("{\"type\":\"HasRole\",\"role\":\"R105\",\"target\":\"\\u2003\"}"),
            List.of("target")),
        cross(
            List.of("{\"type\":\"HasInverseRole\",\"role\":\"\\u2003\",\"target\":\"C3224\"}"),
            List.of("role")),
        cross(
            List.of("{\"type\":\"HasInverseRole\",\"role\":\"R105\",\"target\":\"\\u2003\"}"),
            List.of("target")),
        cross(
            List.of(
                "{\"type\":\"HasAssociation\",\"association\":\"\\u2003\",\"target\":\"C178243\"}"),
            List.of("association")),
        cross(
            List.of("{\"type\":\"HasAssociation\",\"association\":\"A32\",\"target\":\"\\u2003\"}"),
            List.of("target")),
        cross(
            List.of(
                "{\"type\":\"HasInverseAssociation\",\"association\":\"\\u2003\",\"target\":\"C3224\"}"),
            List.of("association")),
        cross(
            List.of(
                "{\"type\":\"HasInverseAssociation\",\"association\":\"A32\",\"target\":\"\\u2003\"}"),
            List.of("target")),
        cross(
            List.of(
                "{\"type\":\"HasProperty\",\"property\":\"\\u2003\",\"target\":\"DNA repair\"}"),
            List.of("property")),
        cross(
            List.of("{\"type\":\"HasProperty\",\"property\":\"P211\",\"target\":\"\\u2003\"}"),
            List.of("target")),
        cross(
            List.of(
                "{\"type\":\"HasProperty\",\"property\":\"P211\",\"qualifiers\":{\"type\":\"PropertyQualifier\",\"qualifier\":\"\\u2003\",\"target\":\"TAS\"}}"),
            List.of("qualifiers.qualifier")),
        cross(
            List.of(
                "{\"type\":\"HasProperty\",\"property\":\"P211\",\"qualifiers\":{\"type\":\"PropertyQualifier\",\"qualifier\":\"P389\",\"target\":\"\\u2003\"}}"),
            List.of("qualifiers.target")),
        cross(List.of("{\"type\":\"InSubset\",\"target\":\"\\u2003\"}"), List.of("target")));
  }

  @Test
  void testRegisteredQueryNamesMatchExampleBodies() {
    final List<String> names = getQueryRegistrations().map(JsonSubTypes.Type::name).toList();

    assertThat(names)
        .doesNotHaveDuplicates()
        .containsExactlyInAnyOrderElementsOf(SAMPLE_BODY_BY_NODE_TYPE.keySet());
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("getRegisteredQueryExamples")
  void testRegisteredQueryPreservesItsTypeAndJson(
      final String name, final Class<? extends EvsQuery> expectedType, final String json)
      throws Exception {
    assertThat(json).as("Example JSON for %s", name).isNotNull();
    final JsonNode expected = mapper.readTree(json);

    final EvsQuery query = mapper.readValue(json, EvsQuery.class);

    assertThat(query).isExactlyInstanceOf(expectedType);

    final String serialized = mapper.writerFor(EvsQuery.class).writeValueAsString(query);

    assertThat(mapper.readTree(serialized)).isEqualTo(expected);
    assertThat(mapper.readValue(serialized, EvsQuery.class)).isExactlyInstanceOf(expectedType);
  }

  @ParameterizedTest(name = "{index}: JSON={0}; decoded={1}; serialized={2}; round trip={3}")
  @MethodSource("getStringFieldMappings")
  void testStringFieldUsesExpectedNullOrScalarMapping(
      final String json,
      final String expectedValue,
      final String expectedSerialized,
      final String expectedRoundTripValue)
      throws Exception {
    final StringField field = mapper.readValue(json, StringField.class);

    assertThat(field.value()).isEqualTo(expectedValue);

    final String serialized = mapper.writeValueAsString(field);

    assertThat(mapper.readTree(serialized)).isEqualTo(mapper.readTree(expectedSerialized));
    assertThat(mapper.readValue(serialized, StringField.class).value())
        .isEqualTo(expectedRoundTripValue);
  }

  @ParameterizedTest(name = "{index}: JSON={0}")
  @MethodSource("getStructuredStringFieldInputs")
  void testStructuredStringFieldThrowsMappingErrorNamingField(final String json) {
    assertThatThrownBy(() -> mapper.readValue(json, StringField.class))
        .isInstanceOfSatisfying(
            MismatchedInputException.class,
            error -> {
              assertThat(error.getTargetType()).isEqualTo(String.class);
              assertThat(error.getPath())
                  .extracting(JsonMappingException.Reference::getFieldName)
                  .containsExactly("value");
            });
  }

  @Tag("relationship-plan")
  @ParameterizedTest(name = "{index}: JSON={0}")
  @MethodSource("getWhitespaceInputs")
  void testWhitespaceStringPreservesExactValue(final String json, final String expected)
      throws Exception {
    final String actual = mapper.readValue(json, String.class);

    assertThat(actual).isEqualTo(expected);
    assertThat(actual.length()).isEqualTo(expected.length());
    assertThat(actual.codePoints().toArray()).containsExactly(expected.codePoints().toArray());
  }

  @Tag("relationship-plan")
  @ParameterizedTest(name = "{index}: field={1}; JSON={0}")
  @MethodSource("getQueryStringFields")
  void testQueryStringFieldPreservesEmSpace(final String json, final String field)
      throws Exception {
    final String name = mapper.readTree(json).path("type").asText();

    final EvsQuery query = mapper.readValue(json, EvsQuery.class);

    assertThat(query).isExactlyInstanceOf(getRegisteredQueryType(name));
    assertThat(new BeanWrapperImpl(query).getPropertyValue(field)).isEqualTo("\u2003");

    final String serialized = mapper.writerFor(EvsQuery.class).writeValueAsString(query);

    assertThat(mapper.readTree(serialized).at("/" + field.replace('.', '/')).textValue())
        .isEqualTo("\u2003");
  }
}
