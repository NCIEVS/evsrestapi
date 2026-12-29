package gov.nih.nci.evs.api.query;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;
import static org.assertj.core.api.Assertions.assertThat;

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
}
