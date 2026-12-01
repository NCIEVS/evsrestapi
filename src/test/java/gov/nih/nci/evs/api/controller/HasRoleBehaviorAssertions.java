package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Assertions shared by the NCIt HasRole paging and include behavior cases. */
final class HasRoleBehaviorAssertions {

  private static final String DEFAULT_INCLUDE = "minimal";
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

  private HasRoleBehaviorAssertions() {}

  /**
   * Posts one HasRole query and checks the returned page and echoed parameters. For a nonempty
   * page, checks the first concept's projection and matching role without relying on its identity,
   * result order, or a fixed NCIt release.
   *
   * <p>Summary and full fields other than roles may be empty for a particular concept, so their
   * presence is not required. Raw highlights are cleared by the controller even for full and *.
   * Empty pages omit {@code concepts} because the response uses NON_EMPTY serialization.
   *
   * @param mvc the configured MockMvc
   * @param target the target code, or null to omit the target field
   * @param fromRecord the requested offset, or null for the default
   * @param include the requested projection, or null for the default
   * @param pageSize the requested page size, or null for the default
   * @throws Exception if the request or JSON parsing fails
   */
  static void assertExpectedContent(
      final MockMvc mvc,
      final String target,
      final Integer fromRecord,
      final String include,
      final Integer pageSize)
      throws Exception {
    final int effectiveFromRecord = fromRecord == null ? DEFAULT_FROM_RECORD : fromRecord;
    final int effectivePageSize = pageSize == null ? DEFAULT_PAGE_SIZE : pageSize;
    final String effectiveInclude = include == null ? DEFAULT_INCLUDE : include;

    final JsonNode response = fetchResponse(mvc, target, fromRecord, include, pageSize);

    final JsonNode totalNode = response.path("total");
    assertThat(totalNode.isIntegralNumber()).as("total is an integer").isTrue();
    final long total = totalNode.asLong();
    assertThat(total).as("HasRole match count").isPositive();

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

    final JsonNode concept = concepts.get(0);
    final String code = concept.path("code").asText();
    final String name = concept.path("name").asText();
    assertThat(code).as("first concept code").isNotBlank();
    assertThat(name).as("first concept name for %s", code).isNotBlank();
    assertThat(concept.path("terminology").asText())
        .isEqualTo(AbstractSearchControllerQueryTests.TERMINOLOGY);
    assertThat(concept.path("version").asText()).isNotBlank();
    assertThat(concept.has("highlights")).as("raw highlights for %s", code).isFalse();

    assertProjection(concept, code, effectiveInclude, target);
  }

  /** Posts a HasRole query and returns its JSON response for cross-page behavior checks. */
  static JsonNode fetchResponse(
      final MockMvc mvc,
      final String target,
      final Integer fromRecord,
      final String include,
      final Integer pageSize)
      throws Exception {
    final String targetField = target == null ? "" : ", \"target\": \"" + target + "\"";
    final String queryJson =
        "{\"type\": \"HasRole\", \"role\": \""
            + AbstractSearchControllerQueryTests.PRIMARY_ANATOMIC_SITE_ROLE
            + "\""
            + targetField
            + "}";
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

  /** Fetches a known NCIt concept through HasRole so included fields have a stable witness. */
  static JsonNode fetchKnownRoleConcept(final MockMvc mvc, final String include) throws Exception {
    final JsonNode concepts =
        fetchResponse(
                mvc,
                AbstractSearchControllerQueryTests.BREAST,
                null,
                include,
                KNOWN_CONCEPT_PAGE_SIZE)
            .path("concepts");
    for (final JsonNode concept : concepts) {
      final boolean isKnownConcept =
          AbstractSearchControllerQueryTests.BREAST_CARCINOMA.equals(concept.path("code").asText());
      if (isKnownConcept) {
        return concept;
      }
    }
    throw new AssertionError("Expected Breast Carcinoma among HasRole matches");
  }

  private static void assertProjection(
      final JsonNode concept, final String code, final String include, final String target) {
    final boolean isMinimal = DEFAULT_INCLUDE.equals(include);
    if (isMinimal) {
      assertFieldsAbsent(concept, code, MINIMAL_EXCLUDED_FIELDS);
      assertFieldsAbsent(concept, code, SUMMARY_EXCLUDED_FIELDS);
      return;
    }

    final boolean isSummary = "summary".equals(include);
    if (isSummary) {
      assertFieldsAbsent(concept, code, SUMMARY_EXCLUDED_FIELDS);
      return;
    }

    final boolean isFull = "full".equals(include);
    final boolean shouldIncludeRoles = isFull || "*".equals(include);
    assertThat(shouldIncludeRoles).as("supported include value %s", include).isTrue();
    if (isFull) {
      assertFieldsAbsent(concept, code, FULL_EXCLUDED_FIELDS);
    }

    final JsonNode roles = concept.path("roles");
    assertThat(roles.isArray()).as("roles for %s", code).isTrue();
    assertThat(roles.size()).as("nonempty roles for %s", code).isPositive();
    assertThat(getHasMatchingRole(roles, target))
        .as(
            "%s role on %s with target %s",
            AbstractSearchControllerQueryTests.PRIMARY_ANATOMIC_SITE_ROLE, code, target)
        .isTrue();
  }

  private static void assertFieldsAbsent(
      final JsonNode concept, final String code, final String[] fields) {
    for (final String field : fields) {
      assertThat(concept.has(field)).as("%s excluded for %s", field, code).isFalse();
    }
  }

  private static boolean getHasMatchingRole(final JsonNode roles, final String target) {
    for (final JsonNode role : roles) {
      final boolean hasMatchingCode =
          AbstractSearchControllerQueryTests.PRIMARY_ANATOMIC_SITE_ROLE.equals(
              role.path("code").asText());
      final boolean hasMatchingTarget =
          target == null || target.equals(role.path("relatedCode").asText());
      if (hasMatchingCode && hasMatchingTarget) {
        return true;
      }
    }
    return false;
  }
}
