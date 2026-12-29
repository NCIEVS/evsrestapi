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

  private static Stream<Arguments> getQueryStringFields() {
    return union(
        cross(
            List.of("{\"type\":\"HasRole\",\"role\":\"\\u2003\",\"target\":\"C36873\"}"),
            List.of(HasRole.class),
            List.<Function<HasRole, String>>of(HasRole::getRole)),
        cross(
            List.of("{\"type\":\"HasRole\",\"role\":\"R105\",\"target\":\"\\u2003\"}"),
            List.of(HasRole.class),
            List.<Function<HasRole, String>>of(HasRole::getTarget)),
        cross(
            List.of("{\"type\":\"HasInverseRole\",\"role\":\"\\u2003\",\"target\":\"C3224\"}"),
            List.of(HasInverseRole.class),
            List.<Function<HasInverseRole, String>>of(HasInverseRole::getRole)),
        cross(
            List.of("{\"type\":\"HasInverseRole\",\"role\":\"R105\",\"target\":\"\\u2003\"}"),
            List.of(HasInverseRole.class),
            List.<Function<HasInverseRole, String>>of(HasInverseRole::getTarget)),
        cross(
            List.of(
                "{\"type\":\"HasAssociation\",\"association\":\"\\u2003\",\"target\":\"C178243\"}"),
            List.of(HasAssociation.class),
            List.<Function<HasAssociation, String>>of(HasAssociation::getAssociation)),
        cross(
            List.of("{\"type\":\"HasAssociation\",\"association\":\"A32\",\"target\":\"\\u2003\"}"),
            List.of(HasAssociation.class),
            List.<Function<HasAssociation, String>>of(HasAssociation::getTarget)),
        cross(
            List.of(
                "{\"type\":\"HasInverseAssociation\",\"association\":\"\\u2003\",\"target\":\"C3224\"}"),
            List.of(HasInverseAssociation.class),
            List.<Function<HasInverseAssociation, String>>of(
                HasInverseAssociation::getAssociation)),
        cross(
            List.of(
                "{\"type\":\"HasInverseAssociation\",\"association\":\"A32\",\"target\":\"\\u2003\"}"),
            List.of(HasInverseAssociation.class),
            List.<Function<HasInverseAssociation, String>>of(HasInverseAssociation::getTarget)),
        cross(
            List.of(
                "{\"type\":\"HasProperty\",\"property\":\"\\u2003\",\"target\":\"DNA repair\"}"),
            List.of(HasProperty.class),
            List.<Function<HasProperty, String>>of(HasProperty::getProperty)),
        cross(
            List.of("{\"type\":\"HasProperty\",\"property\":\"P211\",\"target\":\"\\u2003\"}"),
            List.of(HasProperty.class),
            List.<Function<HasProperty, String>>of(HasProperty::getTarget)),
        cross(
            List.of(
                "{\"type\":\"HasProperty\",\"property\":\"P211\",\"qualifiers\":{\"type\":\"PropertyQualifier\",\"qualifier\":\"\\u2003\",\"target\":\"TAS\"}}"),
            List.of(HasProperty.class),
            List.<Function<HasProperty, String>>of(
                query -> PropertyQualifier.class.cast(query.getQualifiers()).getQualifier())),
        cross(
            List.of(
                "{\"type\":\"HasProperty\",\"property\":\"P211\",\"qualifiers\":{\"type\":\"PropertyQualifier\",\"qualifier\":\"P389\",\"target\":\"\\u2003\"}}"),
            List.of(HasProperty.class),
            List.<Function<HasProperty, String>>of(
                query -> PropertyQualifier.class.cast(query.getQualifiers()).getTarget())),
        cross(
            List.of("{\"type\":\"InSubset\",\"target\":\"\\u2003\"}"),
            List.of(InSubset.class),
            List.<Function<InSubset, String>>of(InSubset::getTarget)));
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

  @ParameterizedTest(name = "{index}: JSON={0}; node={1}")
  @MethodSource("getQueryStringFields")
  <T extends EvsQuery> void testQueryStringFieldPreservesEmSpace(
      final String json, final Class<T> queryType, final Function<T, String> field)
      throws Exception {
    final EvsQuery query = mapper.readValue(json, EvsQuery.class);

    assertThat(query).isExactlyInstanceOf(queryType);
    assertThat(field.apply(queryType.cast(query))).isEqualTo("\u2003");
  }

  private static Stream<Arguments> getMissingQueryChildren() {
    return union(
        cross(
            List.of("{\"type\":\"And\"}", "{\"type\":\"And\",\"children\":null}"),
            List.of(And.class),
            List.<Function<And, Object>>of(And::getChildren)),
        cross(
            List.of("{\"type\":\"Or\"}", "{\"type\":\"Or\",\"children\":null}"),
            List.of(Or.class),
            List.<Function<Or, Object>>of(Or::getChildren)),
        cross(
            List.of("{\"type\":\"Not\"}", "{\"type\":\"Not\",\"child\":null}"),
            List.of(Not.class),
            List.<Function<Not, Object>>of(Not::getChild)));
  }

  @ParameterizedTest(name = "{index}: JSON={0}; node={1}")
  @MethodSource("getMissingQueryChildren")
  <T extends EvsQuery> void testOmittedAndExplicitNullChildrenBindToNull(
      final String json, final Class<T> queryType, final Function<T, Object> field)
      throws Exception {
    assertThat(field.apply(queryType.cast(mapper.readValue(json, EvsQuery.class)))).isNull();
  }

  private static Stream<Arguments> getMalformedQueryChildren() {
    return union(
        cross(
            List.of("And", "Or"),
            List.of("children"),
            List.of(
                "\"\"",
                "\" \"",
                "1",
                "true",
                "{}",
                "[1]",
                "[true]",
                "[\"Exact\"]",
                "[{}]",
                "[{\"type\":\"Unknown\"}]")),
        cross(
            List.of("Not"),
            List.of("child"),
            List.of("\"\"", "\" \"", "1", "true", "[]", "{}", "{\"type\":\"Unknown\"}")));
  }

  @ParameterizedTest(name = "{index}: node={0}; field={1}; value={2}")
  @MethodSource("getMalformedQueryChildren")
  void testMalformedQueryChildFailsBinding(
      final String type, final String field, final String value) {
    final String json = "{\"type\":\"%s\",\"%s\":%s}".formatted(type, field, value);
    assertThatThrownBy(() -> mapper.readValue(json, EvsQuery.class))
        .isInstanceOf(JsonProcessingException.class);
  }

  private static Stream<Arguments> getQueryRoundTripInputs() {
    return cross(
        List.of(
            "{\"type\":\"And\",\"children\":[]}",
            "{\"type\":\"Or\",\"children\":[]}",
            "{\"type\":\"Not\",\"child\":{\"type\":\"Exact\",\"term\":\"C12971\"}}",
            "{\"type\":\"And\",\"children\":[{\"type\":\"Or\",\"children\":[]},{\"type\":\"Not\",\"child\":{\"type\":\"And\",\"children\":[]}}]}"));
  }

  @ParameterizedTest
  @MethodSource("getQueryRoundTripInputs")
  void testValidTreeRoundTripPreservesLiteralShape(final String json) throws Exception {
    final String serialized = mapper.writeValueAsString(mapper.readValue(json, EvsQuery.class));
    assertThat(mapper.readTree(serialized)).isEqualTo(mapper.readTree(json));
    assertThat(mapper.<JsonNode>valueToTree(mapper.readValue(serialized, EvsQuery.class)))
        .isEqualTo(mapper.readTree(json));
  }
}
