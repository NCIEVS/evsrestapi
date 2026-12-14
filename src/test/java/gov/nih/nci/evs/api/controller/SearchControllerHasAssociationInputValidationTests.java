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
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIf;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.params.Parameter;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Rejects invalid selectors previously included in HasAssociation matching groups. */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Execution(ExecutionMode.SAME_THREAD)
@ParameterizedClass(name = "{0}")
@MethodSource("getTerminologyAccessCases")
class SearchControllerHasAssociationInputValidationTests
    extends AbstractSearchControllerQueryTests {

  @Parameter HasAssociationTerminologyAccess terminologyAccess;

  private static final String UNKNOWN_ASSOCIATION = "__EVS_UNKNOWN_ASSOCIATION__";
  private static final String UNKNOWN_TARGET = "__EVS_UNKNOWN_TARGET__";

  @Autowired private OpensearchQueryService terminologyData;
  @Autowired private TerminologyUtils terminologyUtils;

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
    final Terminology terminology = fetchSelectedTerminology();
    assertThat(terminologyData.checkConceptExists(terminologyAccess.getTargetCode(), terminology))
        .isTrue();
    assertThat(terminologyData.checkConceptExists(UNKNOWN_TARGET, terminology)).isFalse();
    assertAbsentFromMetadata(UNKNOWN_ASSOCIATION, fetchDeclaredAssociations());

    return Stream.of(
        Arguments.of("explicit null target", (String) null),
        Arguments.of("existing target", terminologyAccess.getTargetCode()),
        Arguments.of("nonexistent target", UNKNOWN_TARGET));
  }

  private List<Concept> fetchDeclaredAssociations() throws Exception {
    return terminologyData.getAssociations(fetchSelectedTerminology(), new IncludeParam("minimal"));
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
    final Terminology terminology = fetchSelectedTerminology();
    final MockHttpServletRequestBuilder request =
        post(QUERY_URL, terminology.getTerminologyVersion())
            .param("pageSize", "10")
            .param("include", "minimal")
            .contentType(MediaType.APPLICATION_JSON)
            .content(query.toString());
    addLicenseHeaderWhenPresent(request);

    final ResultActions response = mvc.perform(request).andExpect(status().isBadRequest());
    final boolean hasNonblankAssociation = !query.path("association").asText().isBlank();
    if (!hasNonblankAssociation) {
      return;
    }

    response.andExpect(status().reason(containsString("isn't an association of")));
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
