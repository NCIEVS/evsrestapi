package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.node.ObjectNode;
import gov.nih.nci.evs.api.controller.QueryNodeTestData.ExpectedPage;
import gov.nih.nci.evs.api.model.IncludeParam;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;

/** Shared real requests and assertions; each concrete suite owns its fixed expected answers. */
abstract class AbstractHasAssociationMatchingTests extends AbstractSearchControllerQueryNodeTests {

  protected void verifyAssociationWitnesses(
      final String code,
      final String name,
      final String targetCode,
      final String targetName,
      final String excludedCode)
      throws Exception {
    assertThat(terminologyData.getAssociations(selectedTerminology, new IncludeParam("minimal")))
        .anySatisfy(
            association -> {
              assertThat(association.getCode()).isEqualTo(code);
              assertThat(association.getName()).isEqualTo(name);
            });

    final var target =
        terminologyData
            .getConcept(targetCode, selectedTerminology, new IncludeParam("minimal"))
            .orElseThrow();
    assertThat(target.getName()).isEqualTo(targetName);
    assertThat(target.getVersion()).isEqualTo(getExpectedData().version());
    assertThat(terminologyData.checkConceptExists(excludedCode, selectedTerminology))
        .as("Reviewed excluded witness is an actual concept")
        .isTrue();
  }

  protected ObjectNode getAssociationQuery(final String association) {
    return ThreadLocalMapper.get()
        .createObjectNode()
        .put("type", "HasAssociation")
        .put("association", association);
  }

  protected void assertExpectedAssociationResults(
      final ObjectNode query, final ExpectedPage expected, final String excludedCode)
      throws Exception {
    final var result = fetchNodeQuery(query, "minimal", expected.fromRecord(), expected.pageSize());
    verifyExpectedPage(result, expected);
    assertThat(result.path("concepts"))
        .extracting(concept -> concept.path("code").asText())
        .doesNotContain(excludedCode);
  }
}
