package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.node.ObjectNode;
import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.IncludeParam;
import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.junit.jupiter.params.Parameter;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Validates HasAssociation inputs under actual unrestricted NCIt and genuine licensed MedDRA
 * access.
 */
@ParameterizedClass(name = "{0}")
@MethodSource("getTerminologyAccessCases")
class SearchControllerHasAssociationInputValidationTests
    extends AbstractSearchControllerQueryNodeTests {

  @Parameter QueryTestTerminology terminologyAccess;

  private static final String UNKNOWN_ASSOCIATION = "__EVS_UNKNOWN_ASSOCIATION__";
  private static final String UNKNOWN_TARGET = "__EVS_UNKNOWN_TARGET__";

  @Override
  protected QueryTestTerminology getTerminologyAccess() {
    return terminologyAccess;
  }

  private QueryNodeTestData.AssociationData getAssociationData() {
    return getExpectedData().association();
  }

  static Stream<QueryTestTerminology> getTerminologyAccessCases() {
    return QueryTestTerminology.getCases();
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @ParameterizedTest(name = "{index}: {0}")
  @MethodSource("getInvalidAssociationCases")
  void testHasAssociationWithInvalidAssociationWithoutTargetReturnsBadRequest(
      final String description, final String association) throws Exception {
    assertRejectedAssociation(getHasAssociationQuery(association));
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @ParameterizedTest(name = "{index}: {0}")
  @MethodSource("getSuppliedTargetCases")
  void testHasAssociationWithUnknownAssociationAndSuppliedTargetReturnsBadRequest(
      final String description, final String target) throws Exception {
    assertRejectedAssociation(getHasAssociationQuery(UNKNOWN_ASSOCIATION).put("target", target));
  }

  protected Stream<Arguments> getInvalidAssociationCases() throws Exception {
    final List<Concept> associations = fetchDeclaredAssociations();
    final String name = getSelectedAssociationName(associations);
    final List<String> invalidSelectors =
        List.of(
            UNKNOWN_ASSOCIATION,
            name.toLowerCase(Locale.ROOT),
            name.substring(0, name.length() - 1),
            name.substring(1),
            name + "x",
            " " + name + " ",
            "",
            " ",
            name + "*");
    assertThat(invalidSelectors)
        .allSatisfy(selector -> assertAbsentFromMetadata(selector, associations));

    return invalidSelectors.stream().map(selector -> Arguments.of(selector, selector));
  }

  protected Stream<Arguments> getSuppliedTargetCases() throws Exception {
    final Terminology terminology = selectedTerminology;
    assertThat(terminologyData.checkConceptExists(getAssociationData().targetCode(), terminology))
        .isTrue();
    assertThat(terminologyData.checkConceptExists(UNKNOWN_TARGET, terminology)).isFalse();
    assertAbsentFromMetadata(UNKNOWN_ASSOCIATION, fetchDeclaredAssociations());

    return Stream.of(
        Arguments.of("explicit null target", (String) null),
        Arguments.of("existing target", getAssociationData().targetCode()),
        Arguments.of("nonexistent target", UNKNOWN_TARGET));
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @ParameterizedTest(name = "{index}: association={0}")
  @MethodSource("getDeclaredAssociationSelectors")
  void testHasAssociationWithDeclaredAssociationReturnsOk(final String association)
      throws Exception {
    assertAcceptedQuery(
        getHasAssociationQuery(association).put("target", getAssociationData().targetCode()));
  }

  protected Stream<String> getDeclaredAssociationSelectors() throws Exception {
    final String name = getSelectedAssociationName(fetchDeclaredAssociations());

    assertThat(name).isEqualTo(getAssociationData().name());

    return getAssociationData().selectors().stream();
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @Test
  void testHasAssociationWithoutAssociationReturnsBadRequest() throws Exception {
    final ObjectNode query = getHasAssociationQueryWithTarget(getAssociationData().targetCode());
    query.remove("association");

    assertRejectedAssociation(query);
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @Test
  void testHasAssociationWithNullAssociationReturnsBadRequest() throws Exception {
    assertRejectedAssociation(
        getHasAssociationQuery(null).put("target", getAssociationData().targetCode()));
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @Test
  void testHasAssociationWithEmptyAssociationReturnsBadRequest() throws Exception {
    assertRejectedAssociation(
        getHasAssociationQuery("").put("target", getAssociationData().targetCode()));
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @Test
  void testHasAssociationWithWhitespaceAssociationReturnsBadRequest() throws Exception {
    assertRejectedAssociation(
        getHasAssociationQuery("   ").put("target", getAssociationData().targetCode()));
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @Test
  void testHasAssociationWithUnknownAssociationReturnsBadRequest() throws Exception {
    assertAbsentFromMetadata("UNKNOWN_ASSOCIATION", fetchDeclaredAssociations());

    assertRejectedAssociation(
        getHasAssociationQuery("UNKNOWN_ASSOCIATION")
            .put("target", getAssociationData().targetCode()));
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @Test
  void testHasAssociationWithRoleCodeReturnsBadRequest() throws Exception {
    assertAbsentFromMetadata("R101", fetchDeclaredAssociations());

    assertRejectedAssociation(
        getHasAssociationQuery("R101").put("target", getAssociationData().targetCode()));
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @Test
  void testHasAssociationWithExistingTargetReturnsOk() throws Exception {
    assertThat(
            terminologyData.checkConceptExists(
                getAssociationData().targetCode(), selectedTerminology))
        .isTrue();

    assertAcceptedQuery(getHasAssociationQueryWithTarget(getAssociationData().targetCode()));
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @Test
  void testHasAssociationWithTargetNameWordReturnsOk() throws Exception {
    assertAcceptedQuery(getHasAssociationQueryWithTarget(getAssociationData().targetWord()));
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @Test
  void testHasAssociationWithoutTargetReturnsOk() throws Exception {
    assertAcceptedQuery(getHasAssociationQuery(getAssociationData().code()));
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @Test
  void testHasAssociationWithNullTargetReturnsOk() throws Exception {
    assertAcceptedQuery(getHasAssociationQueryWithTarget(null));
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @Test
  void testHasAssociationWithEmptyTargetReturnsOk() throws Exception {
    assertAcceptedQuery(getHasAssociationQueryWithTarget(""));
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @Test
  void testHasAssociationWithNonexistentTargetReturnsOk() throws Exception {
    assertThat(terminologyData.checkConceptExists(UNKNOWN_TARGET, selectedTerminology)).isFalse();

    assertAcceptedQuery(getHasAssociationQueryWithTarget(UNKNOWN_TARGET));
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @ParameterizedTest(name = "{index}: whitespace target={0}")
  @ValueSource(strings = {"   ", "\t", "\n", "\u2003"})
  void testHasAssociationWithWhitespaceTargetReturnsOk(final String target) throws Exception {
    assertAcceptedQuery(getHasAssociationQueryWithTarget(target));
  }

  private List<Concept> fetchDeclaredAssociations() throws Exception {
    return terminologyData.getAssociations(selectedTerminology, new IncludeParam("minimal"));
  }

  private String getSelectedAssociationName(final List<Concept> associations) {
    return associations.stream()
        .filter(association -> getAssociationData().code().equals(association.getCode()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("Selected association is absent from real metadata"))
        .getName();
  }

  private void assertAbsentFromMetadata(final String selector, final List<Concept> associations) {
    assertThat(associations)
        .as("invalid selector must be absent from real terminology metadata: %s", selector)
        .noneMatch(
            association ->
                selector.equals(association.getCode()) || selector.equals(association.getName()));
  }

  private void assertRejectedAssociation(final ObjectNode query) throws Exception {
    final ResultActions response =
        postHasAssociationQuery(query).andExpect(status().isBadRequest());
    if (!getHasNonblankAssociation(query)) {
      return;
    }

    response.andExpect(status().reason(containsString("isn't an association of")));
  }

  private boolean getHasNonblankAssociation(final ObjectNode query) {
    return query.path("association").isTextual() && !query.path("association").asText().isBlank();
  }

  private void assertAcceptedQuery(final ObjectNode query) throws Exception {
    postHasAssociationQuery(query).andExpect(status().isOk());
  }

  private ResultActions postHasAssociationQuery(final ObjectNode query) throws Exception {
    return postNodeQuery(query, "minimal", 0, 10);
  }

  private ObjectNode getHasAssociationQueryWithTarget(final String target) {
    return getHasAssociationQuery(getAssociationData().code()).put("target", target);
  }

  private ObjectNode getHasAssociationQuery(final String association) {
    return ThreadLocalMapper.get()
        .createObjectNode()
        .put("type", "HasAssociation")
        .put("association", association);
  }
}
