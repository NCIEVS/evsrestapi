package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import gov.nih.nci.evs.api.controller.QueryNodeIncludeData.IncludeEvidence;
import gov.nih.nci.evs.api.controller.QueryNodeTestData.ExpectedPage;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.List;
import java.util.stream.StreamSupport;
import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;

/** Include-only evidence, witness projection and overridable inclusion/exclusion assertions. */
abstract class AbstractSearchControllerQueryIncludeTests
    extends AbstractSearchControllerQueryNodeTests {

  protected abstract QueryNodeIncludeData getIncludeData();

  protected ObjectNode getQueryAnchoredToWitness(final ObjectNode node) {
    final ObjectNode query = ThreadLocalMapper.get().createObjectNode().put("type", "And");
    query
        .putArray("children")
        .addObject()
        .put("type", "Exact")
        .put("term", getExpectedData().witnessCode());
    query.withArray("children").add(node);

    return query;
  }

  protected JsonNode fetchIncludeWitness(final ObjectNode query, final String include)
      throws Exception {
    final ExpectedPage page = getIncludeData().includePage();
    final JsonNode result = fetchNodeQuery(query, include, page.fromRecord(), page.pageSize());
    verifyExpectedPage(result, page);
    final JsonNode concept = result.path("concepts").get(0);
    assertThat(concept.path("code").asText()).isEqualTo(getExpectedData().witnessCode());
    assertThat(concept.path("name").asText()).isEqualTo(getExpectedData().witnessName());
    assertThat(concept.path("version").asText()).isEqualTo(getExpectedData().version());

    return concept;
  }

  /** Nodes may supply different known, nonempty evidence without duplicating the include suite. */
  protected List<IncludeEvidence> getIncludeEvidence() {
    return getIncludeData().includes();
  }

  /** Nodes may override this hook when an included field has a different representation. */
  protected void verifyIncludedData(final JsonNode concept, final IncludeEvidence evidence) {
    final JsonNode field = concept.path(evidence.field());
    assertThat(field.isMissingNode() || field.isNull())
        .as(evidence.field() + " is present")
        .isFalse();
    final JsonNode value = field.at(evidence.pointer());
    assertThat(getCandidateEntries(value))
        .as("Reviewed nonempty evidence for include=%s", evidence.field())
        .anySatisfy(
            candidate ->
                JSONAssert.assertEquals(
                    evidence.expected().toString(), candidate.toString(), JSONCompareMode.LENIENT));
  }

  private List<JsonNode> getCandidateEntries(final JsonNode value) {
    if (!value.isArray()) {
      return List.of(value);
    }

    return StreamSupport.stream(value.spliterator(), false).toList();
  }

  /** Checks raw wire JSON, so an absent field is distinguished from an empty or null field. */
  protected void verifyExcludedData(final JsonNode concept, final IncludeEvidence evidence) {
    assertThat(concept.has(evidence.field())).as("Excluded field %s", evidence.field()).isFalse();
  }
}
