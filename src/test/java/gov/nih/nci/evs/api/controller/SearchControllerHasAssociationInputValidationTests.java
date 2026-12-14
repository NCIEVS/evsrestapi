package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.node.ObjectNode;
import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.IncludeParam;
import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.service.OpensearchQueryService;
import gov.nih.nci.evs.api.util.TerminologyUtils;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIf;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.Parameter;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Validates HasAssociation inputs under actual unrestricted NCIt and genuine licensed MedDRA
 * access.
 */
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Execution(ExecutionMode.SAME_THREAD)
@ParameterizedClass(name = "{0}")
@MethodSource("getTerminologyAccessCases")
class SearchControllerHasAssociationInputValidationTests
    extends AbstractSearchControllerQueryTests {

  @Parameter HasAssociationTerminologyAccess terminologyAccess;

  private static final String UNKNOWN_ASSOCIATION = "__EVS_UNKNOWN_ASSOCIATION__";
  private static final String UNKNOWN_TARGET = "__EVS_UNKNOWN_TARGET__";

  private Terminology selectedTerminology;

  @Autowired private OpensearchQueryService terminologyData;
  @Autowired private TerminologyUtils terminologyUtils;

  @BeforeParameterizedClassInvocation(injectArguments = false)
  void prepareSelectedTerminology() throws Exception {
    selectedTerminology = null;
    if (!getHasConfiguredTerminologyAccess()) {
      return;
    }

    selectedTerminology = fetchSelectedTerminology();
  }

  boolean getHasConfiguredTerminologyAccess() {
    return terminologyAccess.getIsConfigured();
  }

  static Stream<HasAssociationTerminologyAccess> getTerminologyAccessCases() {
    return HasAssociationTerminologyAccess.getCases();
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
    assertThat(terminologyData.checkConceptExists(terminologyAccess.getTargetCode(), terminology))
        .isTrue();
    assertThat(terminologyData.checkConceptExists(UNKNOWN_TARGET, terminology)).isFalse();
    assertAbsentFromMetadata(UNKNOWN_ASSOCIATION, fetchDeclaredAssociations());

    return Stream.of(
        Arguments.of("explicit null target", (String) null),
        Arguments.of("existing target", terminologyAccess.getTargetCode()),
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
        getHasAssociationQuery(association).put("target", terminologyAccess.getTargetCode()));
  }

  protected Stream<String> getDeclaredAssociationSelectors() throws Exception {
    final String name = getSelectedAssociationName(fetchDeclaredAssociations());

    return Stream.of(terminologyAccess.getAssociationCode(), name).distinct();
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @Test
  void testHasAssociationWithoutAssociationReturnsBadRequest() throws Exception {
    final ObjectNode query = getHasAssociationQueryWithTarget(terminologyAccess.getTargetCode());
    query.remove("association");

    assertRejectedAssociation(query);
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @Test
  void testHasAssociationWithNullAssociationReturnsBadRequest() throws Exception {
    assertRejectedAssociation(
        getHasAssociationQuery(null).put("target", terminologyAccess.getTargetCode()));
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @Test
  void testHasAssociationWithEmptyAssociationReturnsBadRequest() throws Exception {
    assertRejectedAssociation(
        getHasAssociationQuery("").put("target", terminologyAccess.getTargetCode()));
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @Test
  void testHasAssociationWithWhitespaceAssociationReturnsBadRequest() throws Exception {
    assertRejectedAssociation(
        getHasAssociationQuery("   ").put("target", terminologyAccess.getTargetCode()));
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @Test
  void testHasAssociationWithUnknownAssociationReturnsBadRequest() throws Exception {
    assertAbsentFromMetadata("UNKNOWN_ASSOCIATION", fetchDeclaredAssociations());

    assertRejectedAssociation(
        getHasAssociationQuery("UNKNOWN_ASSOCIATION")
            .put("target", terminologyAccess.getTargetCode()));
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @Test
  void testHasAssociationWithRoleCodeReturnsBadRequest() throws Exception {
    assertAbsentFromMetadata("R101", fetchDeclaredAssociations());

    assertRejectedAssociation(
        getHasAssociationQuery("R101").put("target", terminologyAccess.getTargetCode()));
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @Test
  void testHasAssociationWithExistingTargetReturnsOk() throws Exception {
    assertThat(
            terminologyData.checkConceptExists(
                terminologyAccess.getTargetCode(), selectedTerminology))
        .isTrue();

    assertAcceptedQuery(getHasAssociationQueryWithTarget(terminologyAccess.getTargetCode()));
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @Test
  void testHasAssociationWithTargetNameWordReturnsOk() throws Exception {
    assertAcceptedQuery(getHasAssociationQueryWithTarget(terminologyAccess.getTargetNameWord()));
  }

  @EnabledIf(
      value = "getHasConfiguredTerminologyAccess",
      disabledReason = "Configure genuine MEDDRA_LICENSE_KEY for MedDRA")
  @Test
  void testHasAssociationWithoutTargetReturnsOk() throws Exception {
    assertAcceptedQuery(getHasAssociationQuery(terminologyAccess.getAssociationCode()));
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
        .filter(association -> terminologyAccess.getAssociationCode().equals(association.getCode()))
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

  private Terminology fetchSelectedTerminology() throws Exception {
    final Terminology terminology =
        terminologyUtils.getIndexedTerminology(
            terminologyAccess.getRequestedTerminology(), terminologyData, true);
    terminologyAccess.verifyLicenseConfiguration(terminology);

    return terminology;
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
    final MockHttpServletRequestBuilder request =
        post(QUERY_URL, selectedTerminology.getTerminologyVersion())
            .param("pageSize", "10")
            .param("include", "minimal")
            .contentType(MediaType.APPLICATION_JSON)
            .content(query.toString());
    addLicenseHeaderWhenPresent(request);

    return mvc.perform(request);
  }

  private ObjectNode getHasAssociationQueryWithTarget(final String target) {
    return getHasAssociationQuery(terminologyAccess.getAssociationCode()).put("target", target);
  }

  private ObjectNode getHasAssociationQuery(final String association) {
    return ThreadLocalMapper.get()
        .createObjectNode()
        .put("type", "HasAssociation")
        .put("association", association);
  }

  private void addLicenseHeaderWhenPresent(final MockHttpServletRequestBuilder request) {
    final String license = terminologyAccess.getLicense();
    final boolean hasLicense = license != null;
    if (!hasLicense) {
      return;
    }

    request.header("X-EVSRESTAPI-License-Key", license);
  }
}
