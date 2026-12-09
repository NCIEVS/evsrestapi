package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Assertions shared by the NCIt HasAncestor and HasDescendant paging and include behavior cases.
 */
final class HierarchyBehaviorAssertions {

  /** The node matching the targets and the concepts below them. */
  static final String HAS_ANCESTOR = "HasAncestor";

  /** The node matching the targets and the concepts above them. */
  static final String HAS_DESCENDANT = "HasDescendant";

  private static final String DEFAULT_INCLUDE = "minimal";
  private static final String SUMMARY_INCLUDE = "summary";
  private static final String FULL_INCLUDE = "full";
  private static final String ALL_FIELDS_INCLUDE = "*";
  private static final int DEFAULT_FROM_RECORD = 0;
  private static final int DEFAULT_PAGE_SIZE = 10;
  private static final int KNOWN_CONCEPT_PAGE_SIZE = 1000;

  private static final String[] MINIMAL_EXCLUDED_FIELDS = {
    "roles", "synonyms", "definitions", "properties"
  };
  private static final String[] SUMMARY_EXCLUDED_FIELDS = {
    "roles",
    "children",
    "parents",
    "associations",
    "inverseAssociations",
    "inverseRoles",
    "maps",
    "history",
    "disjointWith",
    "subsetLink",
    "mapsetLink",
    "paths",
    "ancestors",
    "descendants",
    "extensions"
  };
  private static final String[] FULL_EXCLUDED_FIELDS = {
    "paths", "ancestors", "descendants", "extensions"
  };

  private HierarchyBehaviorAssertions() {}

  /**
   * Posts one hierarchy query and checks the returned page and echoed parameters. The total must be
   * the number of expected concepts, and every concept on the page must be one of them, without
   * relying on result order or a fixed NCIt release.
   *
   * <p>Each concept on the page must have the include's projection. With {@code summary}, the
   * target must have synonyms. With {@code full}, every concept other than the target must link
   * toward it: a parent for HasAncestor, a child for HasDescendant. With {@code *}, it must list
   * the target among its ancestors or descendants. Raw highlights are cleared by the controller.
   * Empty pages omit {@code concepts} because the response uses NON_EMPTY serialization.
   *
   * @param mvc the configured MockMvc
   * @param type the node type, {@link #HAS_ANCESTOR} or {@link #HAS_DESCENDANT}
   * @param target the target code
   * @param maxLevel the maximum distance, or null to omit it
   * @param fromRecord the requested offset, or null for the default
   * @param include the requested projection, or null for the default
   * @param pageSize the requested page size, or null for the default
   * @param expectedCodes the codes of every concept the query should match
   * @throws Exception if the request or JSON parsing fails
   */
  static void assertExpectedContent(
      final MockMvc mvc,
      final String type,
      final String target,
      final Integer maxLevel,
      final Integer fromRecord,
      final String include,
      final Integer pageSize,
      final Set<String> expectedCodes)
      throws Exception {
    final int effectiveFromRecord = fromRecord == null ? DEFAULT_FROM_RECORD : fromRecord;
    final int effectivePageSize = pageSize == null ? DEFAULT_PAGE_SIZE : pageSize;
    final String effectiveInclude = include == null ? DEFAULT_INCLUDE : include;

    final JsonNode response =
        fetchResponse(mvc, type, target, maxLevel, fromRecord, include, pageSize);

    final JsonNode totalNode = response.path("total");
    assertThat(totalNode.isIntegralNumber()).as("total is an integer").isTrue();
    final long total = totalNode.asLong();
    assertThat(total).as("%s %s match count", type, target).isEqualTo(expectedCodes.size());

    final JsonNode parameters = response.path("parameters");
    assertThat(parameters.isObject()).as("echoed parameters").isTrue();
    assertThat(parameters.path("fromRecord").isIntegralNumber()).isTrue();
    assertThat(parameters.path("fromRecord").asInt()).isEqualTo(effectiveFromRecord);
    assertThat(parameters.path("pageSize").isIntegralNumber()).isTrue();
    assertThat(parameters.path("pageSize").asInt()).isEqualTo(effectivePageSize);
    assertThat(parameters.path("include").asText()).isEqualTo(effectiveInclude);
    final JsonNode terminologies = parameters.path("terminology");
    assertThat(terminologies.isArray()).isTrue();
    assertThat(terminologies.size()).isEqualTo(1);
    assertThat(terminologies.get(0).asText())
        .isEqualTo(AbstractSearchControllerQueryTests.TERMINOLOGY);

    final long remaining = Math.max(0L, total - effectiveFromRecord);
    final int expectedPageLength = (int) Math.min(effectivePageSize, remaining);
    final JsonNode concepts = response.path("concepts");
    final boolean hasExpectedEmptyPage = expectedPageLength == 0;
    if (hasExpectedEmptyPage) {
      assertThat(response.has("concepts")).as("empty concepts are omitted").isFalse();
      return;
    }
    assertThat(concepts.isArray()).as("concepts page").isTrue();
    assertThat(concepts.size()).as("concepts page length").isEqualTo(expectedPageLength);

    final Set<String> pageCodes = new HashSet<>();
    for (final JsonNode concept : concepts) {
      final String code = concept.path("code").asText();
      assertThat(code).as("concept code").isNotBlank();
      assertThat(pageCodes.add(code)).as("%s appears once on the page", code).isTrue();
      assertThat(expectedCodes).as("%s %s matches", type, target).contains(code);
      assertThat(concept.path("name").asText()).as("concept name for %s", code).isNotBlank();
      assertThat(concept.path("terminology").asText())
          .isEqualTo(AbstractSearchControllerQueryTests.TERMINOLOGY);
      assertThat(concept.path("version").asText()).isNotBlank();
      assertThat(concept.has("highlights")).as("raw highlights for %s", code).isFalse();

      assertProjection(concept, code, effectiveInclude, type, target);
    }
  }

  /** Posts a hierarchy query and returns its JSON response for cross-page behavior checks. */
  static JsonNode fetchResponse(
      final MockMvc mvc,
      final String type,
      final String target,
      final Integer maxLevel,
      final Integer fromRecord,
      final String include,
      final Integer pageSize)
      throws Exception {
    final String queryJson =
        AbstractSearchControllerHierarchyQueryTests.getHierarchyQuery(type, target, maxLevel);
    return fetchResponse(mvc, queryJson, fromRecord, include, pageSize);
  }

  /** Posts any query and returns its JSON response. */
  static JsonNode fetchResponse(
      final MockMvc mvc,
      final String queryJson,
      final Integer fromRecord,
      final String include,
      final Integer pageSize)
      throws Exception {
    MockHttpServletRequestBuilder request =
        post(
                AbstractSearchControllerQueryTests.QUERY_URL,
                AbstractSearchControllerQueryTests.TERMINOLOGY)
            .contentType(MediaType.APPLICATION_JSON)
            .content(queryJson);
    if (fromRecord != null) {
      request = request.param("fromRecord", fromRecord.toString());
    }
    if (include != null) {
      request = request.param("include", include);
    }
    if (pageSize != null) {
      request = request.param("pageSize", pageSize.toString());
    }

    final String content =
        mvc.perform(request)
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return ThreadLocalMapper.get().readTree(content);
  }

  /**
   * Fetches one known concept through a hierarchy query so included fields have a stable witness.
   *
   * @param mvc the configured MockMvc
   * @param type the node type
   * @param target the target code
   * @param maxLevel the maximum distance, or null to omit it
   * @param include the requested projection
   * @param code the code of the concept to return
   * @return the concept as JSON
   * @throws Exception if the request or JSON parsing fails
   */
  static JsonNode fetchKnownConcept(
      final MockMvc mvc,
      final String type,
      final String target,
      final Integer maxLevel,
      final String include,
      final String code)
      throws Exception {
    final JsonNode concepts =
        fetchResponse(mvc, type, target, maxLevel, null, include, KNOWN_CONCEPT_PAGE_SIZE)
            .path("concepts");
    for (final JsonNode concept : concepts) {
      final boolean isKnownConcept = code.equals(concept.path("code").asText());
      if (isKnownConcept) {
        return concept;
      }
    }
    throw new AssertionError("Expected " + code + " among " + type + " " + target + " matches");
  }

  /**
   * Fetches the codes of every concept a query matches, in result order, one page at a time.
   *
   * @param mvc the configured MockMvc
   * @param queryJson the query as JSON
   * @return the codes, in result order
   * @throws Exception if the request or JSON parsing fails
   */
  static List<String> fetchAllCodes(final MockMvc mvc, final String queryJson) throws Exception {
    final List<String> codes = new ArrayList<>();
    long total = 0;
    do {
      final JsonNode response =
          fetchResponse(mvc, queryJson, codes.size(), DEFAULT_INCLUDE, KNOWN_CONCEPT_PAGE_SIZE);
      total = response.path("total").asLong();
      for (final JsonNode concept : response.path("concepts")) {
        codes.add(concept.path("code").asText());
      }
    } while (codes.size() < total);

    return codes;
  }

  /**
   * Checks that a response is an empty page: a total of zero and no {@code concepts} field.
   *
   * @param response the response as JSON
   */
  static void assertEmptyPage(final JsonNode response) {
    assertThat(response.path("total").isIntegralNumber()).as("total is an integer").isTrue();
    assertThat(response.path("total").asLong()).isZero();
    assertThat(response.has("concepts")).as("empty concepts are omitted").isFalse();
  }

  /**
   * Returns the codes of a concept's entries in one list field, e.g. its ancestors.
   *
   * @param concept the concept as JSON
   * @param field the list field
   * @return the entries' codes
   */
  static Set<String> getEntryCodes(final JsonNode concept, final String field) {
    final Set<String> codes = new HashSet<>();
    for (final JsonNode entry : concept.path(field)) {
      codes.add(entry.path("code").asText());
    }
    return codes;
  }

  private static void assertProjection(
      final JsonNode concept,
      final String code,
      final String include,
      final String type,
      final String target) {
    final boolean isMinimal = DEFAULT_INCLUDE.equals(include);
    if (isMinimal) {
      assertFieldsAbsent(concept, code, MINIMAL_EXCLUDED_FIELDS);
      assertFieldsAbsent(concept, code, SUMMARY_EXCLUDED_FIELDS);
      return;
    }

    final boolean isTarget = target.equals(code);
    final boolean isSummary = SUMMARY_INCLUDE.equals(include);
    if (isSummary) {
      assertFieldsAbsent(concept, code, SUMMARY_EXCLUDED_FIELDS);
      if (isTarget) {
        assertThat(concept.path("synonyms").size()).as("synonyms of %s", code).isPositive();
      }
      return;
    }

    final boolean isFull = FULL_INCLUDE.equals(include);
    final boolean isAllFields = ALL_FIELDS_INCLUDE.equals(include);
    assertThat(isFull || isAllFields).as("supported include value %s", include).isTrue();
    if (isFull) {
      assertFieldsAbsent(concept, code, FULL_EXCLUDED_FIELDS);
      if (!isTarget) {
        assertLinksTowardTarget(concept, code, type);
      }
      return;
    }

    if (!isTarget) {
      assertListsTarget(concept, code, type, target);
    }
  }

  private static void assertLinksTowardTarget(
      final JsonNode concept, final String code, final String type) {
    final boolean isBelowTarget = HAS_ANCESTOR.equals(type);
    final String towardTargetField = isBelowTarget ? "parents" : "children";
    assertThat(concept.path(towardTargetField).size())
        .as("%s of %s", towardTargetField, code)
        .isPositive();
  }

  private static void assertListsTarget(
      final JsonNode concept, final String code, final String type, final String target) {
    final boolean isBelowTarget = HAS_ANCESTOR.equals(type);
    final String relativesField = isBelowTarget ? "ancestors" : "descendants";
    assertThat(getEntryCodes(concept, relativesField))
        .as("%s of %s", relativesField, code)
        .contains(target);
  }

  private static void assertFieldsAbsent(
      final JsonNode concept, final String code, final String[] fields) {
    for (final String field : fields) {
      assertThat(concept.has(field)).as("%s excluded for %s", field, code).isFalse();
    }
  }
}
