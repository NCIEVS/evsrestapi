package gov.nih.nci.evs.api.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.core.type.TypeReference;
import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.ConceptMinimal;
import gov.nih.nci.evs.api.model.ConceptResultList;
import gov.nih.nci.evs.api.model.Path;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.HashSet;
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

  /** The logical node that matches what every child matches. */
  protected static final String AND = "And";

  /** The logical node that matches what any child matches. */
  protected static final String OR = "Or";

  /**
   * Returns a hierarchy query as JSON.
   *
   * @param type the node type, HasAncestor or HasDescendant
   * @param target the target code or name
   * @param maxLevel the maximum distance, or null for any distance
   * @return the query JSON
   */
  protected static String getHierarchyQuery(
      final String type, final String target, final Integer maxLevel) {
    final boolean hasMaxLevel = maxLevel != null;
    final String maxLevelField = hasMaxLevel ? ", \"maxLevel\": " + maxLevel : "";
    return "{\"type\": \"" + type + "\", \"target\": \"" + target + "\"" + maxLevelField + "}";
  }

  /**
   * Returns a query as JSON that leaves one concept out of another query's matches: an And of the
   * query and a Not of an Exact on the code. The hierarchy nodes match their target too, so this is
   * how to ask for only the concepts below or above a target code.
   *
   * @param queryJson the query as JSON
   * @param code the code of the concept to leave out
   * @return the query JSON
   */
  protected static String getWithoutConceptQuery(final String queryJson, final String code) {
    return "{\"type\": \"And\", \"children\": ["
        + queryJson
        + ", {\"type\": \"Not\", \"child\": {\"type\": \"Exact\", \"term\": \""
        + code
        + "\"}}]}";
  }

  /**
   * Returns a query as JSON that combines another query with an Exact on one code, in an And or an
   * Or.
   *
   * @param logicalType the logical node type, {@link #AND} or {@link #OR}
   * @param queryJson the query as JSON
   * @param code the code the Exact matches
   * @return the query JSON
   */
  protected static String getLogicalQuery(
      final String logicalType, final String queryJson, final String code) {
    return "{\"type\": \""
        + logicalType
        + "\", \"children\": ["
        + queryJson
        + ", {\"type\": \"Exact\", \"term\": \""
        + code
        + "\"}]}";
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
   * Fetches a concept and every concept below it within {@code maxLevel} levels, by shortest
   * distance, walking the REST children endpoint.
   *
   * @param code the concept code
   * @param maxLevel the maximum distance, or null for any distance
   * @return the concept's code and the codes below it
   * @throws Exception the exception
   */
  protected Set<String> fetchCodesBelow(final String code, final Integer maxLevel)
      throws Exception {
    return fetchCodesWithin(code, maxLevel, this::fetchChildCodes);
  }

  /**
   * Fetches a concept and every concept above it within {@code maxLevel} levels, by shortest
   * distance, walking the REST parents endpoint.
   *
   * @param code the concept code
   * @param maxLevel the maximum distance, or null for any distance
   * @return the concept's code and the codes above it
   * @throws Exception the exception
   */
  protected Set<String> fetchCodesAbove(final String code, final Integer maxLevel)
      throws Exception {
    return fetchCodesWithin(code, maxLevel, this::fetchParentCodes);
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
   * Fetches a concept and its relatives within {@code maxLevel} levels, one level at a time, so
   * each relative is reached by its shortest distance.
   *
   * @param code the concept code
   * @param maxLevel the maximum distance, or null for any distance
   * @param relativesFetcher fetches one concept's direct relatives, e.g. its children
   * @return the concept's code and its relatives' codes
   * @throws Exception the exception
   */
  private static Set<String> fetchCodesWithin(
      final String code, final Integer maxLevel, final RelativesFetcher relativesFetcher)
      throws Exception {
    final Set<String> codes = new HashSet<>(Set.of(code));
    Set<String> levelCodes = Set.of(code);
    int level = 0;
    while (!levelCodes.isEmpty()) {
      final boolean isAtMaxLevel = maxLevel != null && level >= maxLevel;
      if (isAtMaxLevel) {
        break;
      }

      final Set<String> nextLevelCodes = new HashSet<>();
      for (final String levelCode : levelCodes) {
        for (final String relativeCode : relativesFetcher.fetch(levelCode)) {
          final boolean isNewRelative = codes.add(relativeCode);
          if (isNewRelative) {
            nextLevelCodes.add(relativeCode);
          }
        }
      }
      levelCodes = nextLevelCodes;
      level++;
    }

    return codes;
  }

  /** Fetches one concept's direct relatives, e.g. its children, as codes. */
  @FunctionalInterface
  private interface RelativesFetcher {

    /**
     * Fetches the codes of a concept's direct relatives.
     *
     * @param code the concept code
     * @return the relatives' codes
     * @throws Exception the exception
     */
    Set<String> fetch(String code) throws Exception;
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
