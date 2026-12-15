package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import gov.nih.nci.evs.api.controller.QueryNodeIncludeData.IncludeEvidence;
import java.util.List;
import java.util.stream.StreamSupport;
import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;

/** Include evidence and overridable assertions on returned response fields. */
abstract class AbstractSearchControllerQueryIncludeTests
    extends AbstractSearchControllerQueryNodeTests {

  protected abstract QueryNodeIncludeData getIncludeData();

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
