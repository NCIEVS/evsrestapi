package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import gov.nih.nci.evs.api.controller.QueryNodeIncludeData.IncludeEvidence;
import gov.nih.nci.evs.api.controller.QueryNodeIncludeData.NodeExample;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.Parameter;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Shared include projections across all registered node types, using fixed real NCIt evidence. */
@ParameterizedClass(name = "{0}")
@MethodSource("getNodeExamples")
class SearchControllerQueryIncludeTests extends AbstractSearchControllerQueryIncludeTests {

  private static final Set<String> SUMMARY_FIELDS = Set.of("synonyms", "definitions", "properties");
  private static final Set<String> FULL_EXCLUSIONS =
      Set.of("ancestors", "descendants", "paths", "extensions");

  @Parameter NodeExample example;

  static Stream<NodeExample> getNodeExamples() {
    return NcitQueryIncludeExpectations.getExpectedData().nodes().stream();
  }

  @Override
  protected QueryNodeIncludeData getIncludeData() {
    return NcitQueryIncludeExpectations.getExpectedData();
  }

  @Override
  protected QueryTestTerminology getTerminologyAccess() {
    return QueryTestTerminology.NCIT;
  }

  @BeforeParameterizedClassInvocation(injectArguments = false)
  void prepareIncludeTerminology() throws Exception {
    prepareReviewedTerminology();
  }

  private Stream<IncludeEvidence> getIncludeCases() {
    return getIncludeEvidence().stream();
  }

  private ObjectNode getIncludeQuery() {
    return getQueryAnchoredToWitness(example.query());
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("getIncludeCases")
  void testRequestedIncludeReturnsReviewedData(final IncludeEvidence evidence) throws Exception {
    final JsonNode concept = fetchIncludeWitness(getIncludeQuery(), evidence.field());

    verifyIncludedData(concept, evidence);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("getIncludeCases")
  void testUnrequestedIncludeOmitsData(final IncludeEvidence evidence) throws Exception {
    final JsonNode concept = fetchIncludeWitness(getIncludeQuery(), "minimal");

    verifyExcludedData(concept, evidence);
  }

  @Test
  void testRequestedHighlightsReturnReviewedMarkup() throws Exception {
    final JsonNode concept = fetchIncludeWitness(getIncludeQuery(), "minimal,highlights");

    assertThat(concept.path("highlight").asText()).isEqualTo(example.highlight());
    assertThat(concept.has("highlights")).isFalse();
  }

  @Test
  void testUnrequestedHighlightsAreAbsent() throws Exception {
    final JsonNode concept = fetchIncludeWitness(getIncludeQuery(), "minimal");

    assertThat(concept.has("highlight")).isFalse();
    assertThat(concept.has("highlights")).isFalse();
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"summary", "full", "*"})
  void testIncludeBundleReturnsItsReviewedProjection(final String include) throws Exception {
    final JsonNode concept = fetchIncludeWitness(getIncludeQuery(), include);
    getIncludeEvidence().forEach(evidence -> verifyBundleField(concept, evidence, include));

    final boolean shouldHighlight = !"summary".equals(include);
    assertThat(concept.has("highlight")).isEqualTo(shouldHighlight);
    if (shouldHighlight) {
      assertThat(concept.path("highlight").asText()).isEqualTo(example.highlight());
    }
  }

  private void verifyBundleField(
      final JsonNode concept, final IncludeEvidence evidence, final String include) {
    final boolean shouldInclude = getShouldIncludeField(include, evidence.field());
    if (!shouldInclude) {
      verifyExcludedData(concept, evidence);
      return;
    }

    verifyIncludedData(concept, evidence);
  }

  private boolean getShouldIncludeField(final String include, final String field) {
    if ("summary".equals(include)) {
      return SUMMARY_FIELDS.contains(field);
    }

    return "*".equals(include) || !FULL_EXCLUSIONS.contains(field);
  }
}
