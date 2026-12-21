package gov.nih.nci.evs.api.query;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import gov.nih.nci.evs.api.configuration.JacksonConfiguration;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Concrete wiring supplements the shared string matrix without duplicating its whitespace cases.
 */
class HasPropertyJsonDeserializationTests {
  private final ObjectMapper mapper = new JacksonConfiguration().objectMapper();

  private static Stream<Arguments> getStringFields() {
    return union(
        cross(
            List.of(
                "{\"type\":\"HasProperty\",\"property\":\"\\u2003\",\"target\":\"DNA repair\"}"),
            List.<Function<HasProperty, String>>of(HasProperty::getProperty)),
        cross(
            List.of("{\"type\":\"HasProperty\",\"property\":\"P211\",\"target\":\"\\u2003\"}"),
            List.<Function<HasProperty, String>>of(HasProperty::getTarget)),
        cross(
            List.of(
                "{\"type\":\"HasProperty\",\"property\":\"P211\",\"qualifiers\":{\"type\":\"PropertyQualifier\",\"qualifier\":\"\\u2003\",\"target\":\"TAS\"}}"),
            List.<Function<HasProperty, String>>of(
                query -> ((PropertyQualifier) query.getQualifiers()).getQualifier())),
        cross(
            List.of(
                "{\"type\":\"HasProperty\",\"property\":\"P211\",\"qualifiers\":{\"type\":\"PropertyQualifier\",\"qualifier\":\"P389\",\"target\":\"\\u2003\"}}"),
            List.<Function<HasProperty, String>>of(
                query -> ((PropertyQualifier) query.getQualifiers()).getTarget())));
  }

  @ParameterizedTest(name = "{index}: JSON={0}")
  @MethodSource("getStringFields")
  void testStringFieldPreservesEmSpace(final String json, final Function<HasProperty, String> field)
      throws Exception {
    final EvsQuery query = mapper.readValue(json, EvsQuery.class);

    assertThat(query).isExactlyInstanceOf(HasProperty.class);
    assertThat(field.apply((HasProperty) query)).isEqualTo("\u2003");
  }
}
