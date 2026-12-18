package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.List;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Keep requests free of metadata lookups and data preparation so tests exercise normal endpoint
 * validation and search.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Execution(ExecutionMode.SAME_THREAD)
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
abstract class AbstractSearchControllerQueryNodeTests extends AbstractSearchControllerQueryTests {

  protected static final String NCIT = "ncit_25.12e";
  protected static final String EXPECTED_VERSION = "25.12e";

  protected ResultActions postNodeQuery(
      final String terminology,
      final JsonNode query,
      final String include,
      final int fromRecord,
      final int pageSize)
      throws Exception {
    final MockHttpServletRequestBuilder request =
        post(QUERY_URL, terminology)
            .contentType(MediaType.APPLICATION_JSON)
            .accept(MediaType.APPLICATION_JSON)
            .param("include", include)
            .param("fromRecord", Integer.toString(fromRecord))
            .param("pageSize", Integer.toString(pageSize))
            .content(query.toString());

    return mvc.perform(request);
  }

  protected JsonNode fetchNodeQuery(
      final String terminology,
      final JsonNode query,
      final String include,
      final int fromRecord,
      final int pageSize)
      throws Exception {
    final String content =
        postNodeQuery(terminology, query, include, fromRecord, pageSize)
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

    return ThreadLocalMapper.get().readTree(content);
  }

  /**
   * Use source-reviewed literal pages as an independent oracle; deriving expectations from the
   * response would allow an incorrect match set to validate itself.
   */
  protected void verifyExpectedPage(final JsonNode result, final ExpectedPage page) {
    assertThat(result.path("total").isIntegralNumber()).isTrue();
    assertThat(result.path("total").asLong()).isEqualTo(page.total());
    assertThat(result.path("parameters").path("fromRecord").asInt()).isEqualTo(page.fromRecord());
    assertThat(result.path("parameters").path("pageSize").asInt()).isEqualTo(page.pageSize());
    final List<String> codes =
        StreamSupport.stream(result.path("concepts").spliterator(), false)
            .map(concept -> concept.path("code").asText())
            .toList();
    assertThat(codes).containsExactlyElementsOf(page.codes());
    assertThat(result.path("concepts"))
        .allSatisfy(
            concept -> assertThat(concept.path("version").asText()).isEqualTo(EXPECTED_VERSION));
  }
}
