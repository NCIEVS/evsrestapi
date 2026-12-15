package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import gov.nih.nci.evs.api.controller.QueryNodeTestData.ExpectedPage;
import gov.nih.nci.evs.api.model.IncludeParam;
import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.properties.ApplicationProperties;
import gov.nih.nci.evs.api.service.OpensearchQueryService;
import gov.nih.nci.evs.api.util.TerminologyUtils;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.List;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Shared real-endpoint execution, terminology/license setup and fixed-page assertions. */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Execution(ExecutionMode.SAME_THREAD)
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
abstract class AbstractSearchControllerQueryNodeTests extends AbstractSearchControllerQueryTests {

  @Autowired protected OpensearchQueryService terminologyData;
  @Autowired private TerminologyUtils terminologyUtils;
  @Autowired private ApplicationProperties applicationProperties;
  protected Terminology selectedTerminology;

  protected abstract QueryTestTerminology getTerminologyAccess();

  protected QueryNodeTestData getExpectedData() {
    return QueryNodeTestData.get(getTerminologyAccess());
  }

  protected boolean getHasConfiguredTerminologyAccess() {
    return getTerminologyAccess().getIsConfigured();
  }

  void prepareReviewedTerminology() throws Exception {
    selectedTerminology = null;
    if (!getHasConfiguredTerminologyAccess()) {
      return;
    }

    selectedTerminology =
        terminologyUtils.getIndexedTerminology(
            getTerminologyAccess().getRequestedTerminology(), terminologyData, true);
    assertThat(selectedTerminology.getTerminology()).isEqualTo(getExpectedData().terminology());
    assertThat(selectedTerminology.getVersion())
        .as("Terminology release drift: independently review the checked-in expectations")
        .isEqualTo(getExpectedData().version());
    getTerminologyAccess().verifyAccessMetadata(selectedTerminology, applicationProperties);
    terminologyUtils.checkLicense(selectedTerminology, getTerminologyAccess().getLicense());
    verifyExpectedDataPreconditions();
  }

  protected void verifyExpectedDataPreconditions() throws Exception {
    final var witness =
        terminologyData
            .getConcept(
                getExpectedData().witnessCode(), selectedTerminology, new IncludeParam("minimal"))
            .orElseThrow(
                () -> new AssertionError("Reviewed witness is absent from the actual release"));
    assertThat(witness.getName()).isEqualTo(getExpectedData().witnessName());
    assertThat(witness.getVersion()).isEqualTo(getExpectedData().version());
  }

  protected ResultActions postNodeQuery(
      final JsonNode query, final String include, final int fromRecord, final int pageSize)
      throws Exception {
    final MockHttpServletRequestBuilder request =
        post(QUERY_URL, selectedTerminology.getTerminologyVersion())
            .contentType(MediaType.APPLICATION_JSON)
            .accept(MediaType.APPLICATION_JSON)
            .param("include", include)
            .param("fromRecord", Integer.toString(fromRecord))
            .param("pageSize", Integer.toString(pageSize))
            .content(query.toString());
    addLicenseHeaderWhenPresent(request);

    return mvc.perform(request);
  }

  protected JsonNode fetchNodeQuery(
      final JsonNode query, final String include, final int fromRecord, final int pageSize)
      throws Exception {
    final String content =
        postNodeQuery(query, include, fromRecord, pageSize)
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

    return ThreadLocalMapper.get().readTree(content);
  }

  private void addLicenseHeaderWhenPresent(final MockHttpServletRequestBuilder request) {
    final String license = getTerminologyAccess().getLicense();
    final boolean hasLicense = license != null;
    if (!hasLicense) {
      return;
    }

    request.header("X-EVSRESTAPI-License-Key", license);
  }

  /** Compares only reviewed literal answers; it never derives matches from source records. */
  protected void verifyExpectedPage(final JsonNode result, final ExpectedPage page) {
    assertThat(result.path("total").asLong()).isEqualTo(page.total());
    final List<String> codes =
        StreamSupport.stream(result.path("concepts").spliterator(), false)
            .map(concept -> concept.path("code").asText())
            .toList();
    assertThat(codes).containsExactlyElementsOf(page.codes());
    assertThat(result.path("concepts"))
        .allSatisfy(
            concept ->
                assertThat(concept.path("version").asText())
                    .isEqualTo(getExpectedData().version()));
  }

}
