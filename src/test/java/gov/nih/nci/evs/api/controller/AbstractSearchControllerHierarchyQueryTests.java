package gov.nih.nci.evs.api.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.core.type.TypeReference;
import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.ConceptMinimal;
import gov.nih.nci.evs.api.model.ConceptResultList;
import gov.nih.nci.evs.api.model.Path;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Base class for the hierarchy query node tests ({@link SearchControllerHasAncestorTests}, {@link
 * SearchControllerHasDescendantTests}). The integration tests compare each node's results with the
 * REST endpoints that answer the same question (children, parents, paths, and the {@code
 * descendantOf} and {@code ancestor} search parameters), so the two check each other.
 */
public abstract class AbstractSearchControllerHierarchyQueryTests
    extends AbstractSearchControllerQueryTests {

  /** The REST url of one NCIt concept, with its code as a path variable. */
  private static final String CONCEPT_URL = "/api/v1/concept/ncit/{code}";

  /** The REST url of an NCIt concept's children, with its code as a path variable. */
  private static final String CHILDREN_URL = CONCEPT_URL + "/children";

  /** The REST url of an NCIt concept's parents, with its code as a path variable. */
  private static final String PARENTS_URL = CONCEPT_URL + "/parents";

  /** The REST url of the NCIt concept search. */
  private static final String REST_SEARCH_URL = "/api/v1/concept/ncit/search";

  /** The include value that returns each concept's paths to the root. */
  private static final String PATHS_INCLUDE = "paths";

  /** The include value that returns each concept's code and name only. */
  private static final String REST_MINIMAL_INCLUDE = "minimal";

  /**
   * Returns a hierarchy query as JSON, without includeSelf.
   *
   * @param type the node type, HasAncestor or HasDescendant
   * @param target the target code or name
   * @param maxLevel the maximum distance, or null for any distance
   * @return the query JSON
   */
  protected static String getHierarchyQuery(
      final String type, final String target, final Integer maxLevel) {
    return getHierarchyQuery(type, target, maxLevel, null);
  }

  /**
   * Returns a hierarchy query as JSON.
   *
   * @param type the node type, HasAncestor or HasDescendant
   * @param target the target code or name
   * @param maxLevel the maximum distance, or null for any distance
   * @param includeSelf whether the target itself matches, or null to leave the field out
   * @return the query JSON
   */
  protected static String getHierarchyQuery(
      final String type, final String target, final Integer maxLevel, final Boolean includeSelf) {
    final boolean hasMaxLevel = maxLevel != null;
    final String maxLevelField = hasMaxLevel ? ", \"maxLevel\": " + maxLevel : "";
    final boolean hasIncludeSelf = includeSelf != null;
    final String includeSelfField = hasIncludeSelf ? ", \"includeSelf\": " + includeSelf : "";
    return "{\"type\": \""
        + type
        + "\", \"target\": \""
        + target
        + "\""
        + maxLevelField
        + includeSelfField
        + "}";
  }

  /**
   * Fetches the codes the REST concept search returns for one search parameter, e.g. {@code
   * descendantOf=C4872}.
   *
   * @param parameter the search parameter
   * @param code the code it takes
   * @return the codes
   * @throws Exception the exception
   */
  protected Set<String> fetchRestSearchCodes(final String parameter, final String code)
      throws Exception {
    final String content =
        fetchContent(
            get(REST_SEARCH_URL)
                .param(parameter, code)
                .param("pageSize", PAGE_SIZE)
                .param("include", REST_MINIMAL_INCLUDE));
    final ConceptResultList results =
        ThreadLocalMapper.get().readValue(content, ConceptResultList.class);
    return results.getConcepts().stream().map(Concept::getCode).collect(Collectors.toSet());
  }

  /**
   * Fetches the codes of a concept's children from the REST endpoint.
   *
   * @param code the concept code
   * @return the children's codes
   * @throws Exception the exception
   */
  protected Set<String> fetchChildCodes(final String code) throws Exception {
    return fetchRelatedCodes(CHILDREN_URL, code);
  }

  /**
   * Fetches the codes of a concept's parents from the REST endpoint.
   *
   * @param code the concept code
   * @return the parents' codes
   * @throws Exception the exception
   */
  protected Set<String> fetchParentCodes(final String code) throws Exception {
    return fetchRelatedCodes(PARENTS_URL, code);
  }

  /**
   * Fetches every concept on a concept's paths to the root, including the concept itself.
   *
   * @param code the concept code
   * @return the codes on its paths
   * @throws Exception the exception
   */
  protected Set<String> fetchPathCodes(final String code) throws Exception {
    final String content = fetchContent(get(CONCEPT_URL, code).param("include", PATHS_INCLUDE));
    final Concept concept = ThreadLocalMapper.get().readValue(content, Concept.class);

    final Set<String> pathCodes =
        concept.getPaths().getPaths().stream()
            .map(Path::getConcepts)
            .flatMap(List::stream)
            .map(ConceptMinimal::getCode)
            .collect(Collectors.toSet());
    pathCodes.add(code);
    return pathCodes;
  }

  /**
   * Fetches a list of related concepts, e.g. children, and returns their codes.
   *
   * @param url the REST url, with the code as a path variable
   * @param code the concept code
   * @return the related concepts' codes
   * @throws Exception the exception
   */
  private Set<String> fetchRelatedCodes(final String url, final String code) throws Exception {
    final String content = fetchContent(get(url, code));
    final List<Concept> concepts =
        ThreadLocalMapper.get().readValue(content, new TypeReference<List<Concept>>() {});
    return concepts.stream().map(Concept::getCode).collect(Collectors.toSet());
  }

  /**
   * Performs a REST request, asserts the response is OK, and returns its body.
   *
   * @param request the request
   * @return the response body
   * @throws Exception the exception
   */
  private String fetchContent(final MockHttpServletRequestBuilder request) throws Exception {
    return mvc.perform(request)
        .andExpect(status().isOk())
        .andReturn()
        .getResponse()
        .getContentAsString();
  }
}
