package gov.nih.nci.evs.api.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.ConceptResultList;
import gov.nih.nci.evs.api.model.Role;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.List;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Base class for the per-node tests of the query endpoint ({@code POST
 * /concept/{terminology}/search} with a JSON body). Each subclass tests one query node with two
 * kinds of test:
 *
 * <ol>
 *   <li><b>Integration test</b>: posts a query tree as the literal JSON a client would write, using
 *       {@link #fetchCodes(String)} or {@link #fetchQueryResults(String, String)}, and checks the
 *       concepts that come back.
 *   <li><b>Mistake test</b>: posts JSON with a mistake a client could make using {@link
 *       #postQuery(String)}, and expects a bad request.
 * </ol>
 *
 * <p>Integration tests run against the test OpenSearch with NCIt loaded, as the concept search
 * tests do. The expected concepts are from the NCIt version {@code ncit} resolves to (25.12e, the
 * latest monthly). Most tests use a small part of the hierarchy: Breast (C12971) has exactly four
 * children, Female Breast (C12851), Male Breast (C33048), Left Breast (C47855), and Right Breast
 * (C47856), and Female Breast's only parent is Breast.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@AutoConfigureTestRestTemplate
public abstract class AbstractSearchControllerQueryTests {

  /** The logger. */
  private static final Logger log =
      LoggerFactory.getLogger(AbstractSearchControllerQueryTests.class);

  /** The query endpoint url, with the terminology as a path variable. */
  protected static final String QUERY_URL = "/api/v1/concept/{terminology}/search";

  /** The terminology the tests search unless they name another. */
  protected static final String TERMINOLOGY = "ncit";

  /**
   * The fake terminology in {@code src/test/resources/evstest}, whose data the tests control, so
   * they can expect exact results. See its README for loading it.
   */
  protected static final String EVSTEST = "evstest";

  /** A page large enough to hold every match in these tests. */
  protected static final String PAGE_SIZE = "1000";

  /** The fields returned for each concept unless a test asks for more. */
  private static final String MINIMAL_INCLUDE = "minimal";

  /** Breast, the target of most hierarchy tests. */
  protected static final String BREAST = "C12971";

  /** The four children of Breast. */
  protected static final List<String> BREAST_CHILDREN =
      List.of("C12851", "C33048", "C47855", "C47856");

  /** Female Breast, whose only parent is Breast. */
  protected static final String FEMALE_BREAST = "C12851";

  /** Left Breast, the only child of Breast with a synonym starting "left". */
  protected static final String LEFT_BREAST = "C47855";

  /** Breast Carcinoma, whose primary anatomic site is Breast. */
  protected static final String BREAST_CARCINOMA = "C4872";

  /** Melanoma, the only concept with an NCI preferred term normalized to "melanoma". */
  protected static final String MELANOMA = "C3224";

  /** The role from a disease to its primary anatomic site (Disease_Has_Primary_Anatomic_Site). */
  protected static final String PRIMARY_ANATOMIC_SITE_ROLE = "R101";

  /** Autowired mock MVC. */
  @Autowired protected MockMvc mvc;

  /** The client for real HTTP requests to the running server. */
  @Autowired private TestRestTemplate restTemplate;

  /**
   * Posts a query tree and returns the codes of the concepts it matches, in the order returned.
   *
   * @param queryJson the query tree as JSON
   * @return the codes
   * @throws Exception the exception
   */
  protected List<String> fetchCodes(final String queryJson) throws Exception {
    return fetchCodes(TERMINOLOGY, queryJson);
  }

  /**
   * Posts a query tree to search the terminology and returns the codes of the concepts it matches,
   * in the order returned.
   *
   * @param terminology the terminology to search
   * @param queryJson the query tree as JSON
   * @return the codes
   * @throws Exception the exception
   */
  protected List<String> fetchCodes(final String terminology, final String queryJson)
      throws Exception {
    return fetchQueryResults(terminology, queryJson, MINIMAL_INCLUDE).getConcepts().stream()
        .map(Concept::getCode)
        .toList();
  }

  /**
   * Posts a query tree, asserts the response is OK, and reads the concepts it returns.
   *
   * @param queryJson the query tree as JSON
   * @param include the fields to return for each concept
   * @return the result list
   * @throws Exception the exception
   */
  protected ConceptResultList fetchQueryResults(final String queryJson, final String include)
      throws Exception {
    return fetchQueryResults(TERMINOLOGY, queryJson, include);
  }

  /**
   * Posts a query tree to search the terminology, asserts the response is OK, and reads the
   * concepts it returns.
   *
   * @param terminology the terminology to search
   * @param queryJson the query tree as JSON
   * @param include the fields to return for each concept
   * @return the result list
   * @throws Exception the exception
   */
  protected ConceptResultList fetchQueryResults(
      final String terminology, final String queryJson, final String include) throws Exception {
    final MvcResult result =
        postQuery(terminology, queryJson, PAGE_SIZE, include)
            .andExpect(status().isOk())
            .andReturn();
    final String content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    return ThreadLocalMapper.get().readValue(content, ConceptResultList.class);
  }

  /**
   * Posts a query tree with the default page size, returning minimal concepts. Mistake tests use
   * this and expect a bad request.
   *
   * @param queryJson the query tree as JSON
   * @return the result actions
   * @throws Exception the exception
   */
  protected ResultActions postQuery(final String queryJson) throws Exception {
    return postQuery(queryJson, PAGE_SIZE, MINIMAL_INCLUDE);
  }

  /**
   * Posts a query tree to the query endpoint, searching NCIt.
   *
   * @param queryJson the query tree as JSON
   * @param pageSize the maximum number of concepts to return
   * @param include the fields to return for each concept
   * @return the result actions
   * @throws Exception the exception
   */
  protected ResultActions postQuery(
      final String queryJson, final String pageSize, final String include) throws Exception {
    return postQuery(TERMINOLOGY, queryJson, pageSize, include);
  }

  /**
   * Posts a query tree to the query endpoint, searching the terminology.
   *
   * @param terminology the terminology to search
   * @param queryJson the query tree as JSON
   * @param pageSize the maximum number of concepts to return
   * @param include the fields to return for each concept
   * @return the result actions
   * @throws Exception the exception
   */
  protected ResultActions postQuery(
      final String terminology, final String queryJson, final String pageSize, final String include)
      throws Exception {
    log.info(
        "Testing url - " + QUERY_URL + " (terminology=" + terminology + "), body = " + queryJson);
    return mvc.perform(
        post(QUERY_URL, terminology)
            .param("pageSize", pageSize)
            .param("include", include)
            .contentType(MediaType.APPLICATION_JSON)
            .content(queryJson));
  }

  /**
   * Indicates whether a concept's primary anatomic site is Breast.
   *
   * @param concept the concept, with its roles
   * @return whether it has the role to Breast
   */
  protected static boolean getHasPrimaryAnatomicSiteBreast(final Concept concept) {
    return concept.getRoles().stream()
        .anyMatch(
            (Role role) ->
                PRIMARY_ANATOMIC_SITE_ROLE.equals(role.getCode())
                    && BREAST.equals(role.getRelatedCode()));
  }

  /**
   * Returns the codes with Breast added.
   *
   * @param codes the codes
   * @return the codes and Breast
   */
  protected static List<String> getWithBreast(final List<String> codes) {
    return Stream.concat(codes.stream(), Stream.of(BREAST)).toList();
  }

  /**
   * Posts a query to search NCIt over real HTTP, asking for a JSON response, including on error.
   * Use this rather than MockMvc to check an error's message: the error controller adds it, and
   * MockMvc skips the error controller.
   *
   * @param queryJson the query tree as JSON
   * @param fromRecord the index of the first concept to return
   * @param pageSize the maximum number of concepts to return
   * @return the response
   */
  protected ResponseEntity<String> exchangeQuery(
      final String queryJson, final int fromRecord, final int pageSize) {
    return exchangeQuery(TERMINOLOGY, queryJson, fromRecord, pageSize);
  }

  /**
   * Posts a query to search a terminology over real HTTP, asking for a JSON response, including on
   * error.
   *
   * @param terminology the terminology to search
   * @param queryJson the query tree as JSON
   * @param fromRecord the index of the first concept to return
   * @param pageSize the maximum number of concepts to return
   * @return the response
   */
  protected ResponseEntity<String> exchangeQuery(
      final String terminology, final String queryJson, final int fromRecord, final int pageSize) {
    final HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.setAccept(List.of(MediaType.APPLICATION_JSON));

    return restTemplate.exchange(
        QUERY_URL + "?fromRecord={fromRecord}&pageSize={pageSize}",
        HttpMethod.POST,
        new HttpEntity<>(queryJson, headers),
        String.class,
        terminology,
        fromRecord,
        pageSize);
  }

  /**
   * Reads the message from an error response.
   *
   * @param response the error response
   * @return the message
   */
  protected static String getErrorMessage(final ResponseEntity<String> response) {
    try {
      return ThreadLocalMapper.get()
          .readValue(response.getBody(), RestException.class)
          .getMessage();
    } catch (final Exception e) {
      throw new IllegalStateException("Not an error response: " + response.getBody(), e);
    }
  }
}
