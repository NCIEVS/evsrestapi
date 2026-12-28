package gov.nih.nci.evs.api.controller;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Projection belongs to the endpoint contract, so vary it once with a stable concept rather than
 * multiplying every node's matching cases by response options.
 */
class SearchControllerQueryResponseBehaviorTests extends AbstractSearchControllerQueryTests {

  private static final String NCIT = "ncit_25.12e";

  private static Stream<Arguments> getIncludesWithExpectedFields() {
    return union(
        cross(
            List.of(NCIT),
            List.of("minimal"),
            List.of(List.<String>of()),
            List.of(
                List.of(
                    "roles",
                    "synonyms",
                    "definitions",
                    "properties",
                    "children",
                    "parents",
                    "associations",
                    "inverseAssociations",
                    "inverseRoles",
                    "maps",
                    "history",
                    "disjointWith",
                    "subsetLink",
                    "mapsetLink",
                    "paths",
                    "ancestors",
                    "descendants",
                    "extensions"))),
        cross(
            List.of(NCIT),
            List.of("summary"),
            List.of(List.of("synonyms")),
            List.of(
                List.of(
                    "roles",
                    "children",
                    "parents",
                    "associations",
                    "inverseAssociations",
                    "inverseRoles",
                    "maps",
                    "history",
                    "disjointWith",
                    "subsetLink",
                    "mapsetLink",
                    "paths",
                    "ancestors",
                    "descendants",
                    "extensions"))),
        cross(
            List.of(NCIT),
            List.of("full"),
            List.of(List.of("roles", "synonyms")),
            List.of(List.of("ancestors", "descendants", "paths", "extensions"))),
        cross(
            List.of(NCIT),
            List.of("*"),
            List.of(List.of("roles", "synonyms", "ancestors")),
            List.of(List.<String>of())));
  }

  @ParameterizedTest(name = "{index}: terminology={0}; include={1}")
  @MethodSource("getIncludesWithExpectedFields")
  void testIncludeReturnsExpectedConceptFields(
      final String terminology,
      final String include,
      final List<String> includedFields,
      final List<String> excludedFields)
      throws Exception {
    // Breast Carcinoma has populated synonyms, roles and ancestors, making omissions observable.
    final JsonNode query =
        ThreadLocalMapper.get().createObjectNode().put("type", "Exact").put("term", "C4872");
    final String content =
        postQuery(terminology, query.toString(), "10", include)
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    final JsonNode response = ThreadLocalMapper.get().readTree(content);
    final JsonNode concepts = response.path("concepts");
    assertThat(concepts).hasSize(1);
    final JsonNode concept = concepts.get(0);
    assertThat(concept.path("code").asText()).isEqualTo("C4872");
    assertThat(concept.has("highlights")).isFalse();

    assertThat(includedFields)
        .allSatisfy(
            field -> {
              assertThat(concept.path(field).isArray()).as(field).isTrue();
              assertThat(concept.path(field).size()).as(field).isPositive();
            });
    assertThat(excludedFields)
        .allSatisfy(field -> assertThat(concept.has(field)).as(field).isFalse());
  }
}
