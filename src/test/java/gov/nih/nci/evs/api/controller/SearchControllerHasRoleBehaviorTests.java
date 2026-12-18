package gov.nih.nci.evs.api.controller;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.ConceptResultList;
import gov.nih.nci.evs.api.model.Role;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Fixed NCIt pages protect relationship matching independently of endpoint response options. */
public class SearchControllerHasRoleBehaviorTests extends AbstractSearchControllerQueryNodeTests {

  private static final String MINIMAL_INCLUDE = "minimal";
  private static final String PRIMARY_ANATOMIC_SITE_ROLE_NAME = "Disease_Has_Primary_Anatomic_Site";

  /** The role name and code return the same target-matching concepts. */
  @Test
  public void testHasRoleByNameReturnsSameTargetConceptsAsCode() throws Exception {
    final String queryTemplate = "{\"type\":\"HasRole\",\"role\":\"%s\",\"target\":\"%s\"}";
    final String byCodeQuery = queryTemplate.formatted(PRIMARY_ANATOMIC_SITE_ROLE, BREAST);
    final String byNameQuery = queryTemplate.formatted(PRIMARY_ANATOMIC_SITE_ROLE_NAME, BREAST);

    final ConceptResultList byCode = fetchQueryResults(byCodeQuery, MINIMAL_INCLUDE);
    final ConceptResultList byName = fetchQueryResults(byNameQuery, MINIMAL_INCLUDE);

    final List<String> codesByCode = byCode.getConcepts().stream().map(Concept::getCode).toList();
    assertThat(codesByCode).isNotEmpty();
    assertThat(byName.getTotal()).isEqualTo(byCode.getTotal());
    assertThat(byName.getConcepts())
        .extracting(Concept::getCode)
        .containsExactlyElementsOf(codesByCode);
  }

  /** A valid target without an R101 relationship returns an empty page. */
  @Test
  public void testHasRoleWithUnrelatedValidTargetReturnsEmptyPage() throws Exception {
    final JsonNode response =
        fetchNodeQuery(
            NCIT,
            ThreadLocalMapper.get().readTree(getHasRoleQuery(PRIMARY_ANATOMIC_SITE_ROLE, MELANOMA)),
            MINIMAL_INCLUDE,
            0,
            10);

    assertThat(response.path("total").isIntegralNumber()).isTrue();
    assertThat(response.path("total").asLong()).isZero();
    assertThat(response.has("concepts")).isFalse();
  }

  /** The terminology searched. */
  private static final String SEARCHED_TERMINOLOGY = "ncit";

  /** The role's code: Disease_Has_Primary_Anatomic_Site. */
  private static final String ROLE_CODE = "R101";

  /** The role's name, as the terminology spells it. */
  private static final String ROLE_NAME = "Disease_Has_Primary_Anatomic_Site";

  /** The target's code: Breast. */
  private static final String TARGET_CODE = "C12971";

  /** The target's complete preferred name. */
  private static final String TARGET_NAME = "Breast";

  /** A concept with the role to the target: Breast Carcinoma. */
  private static final String CONCEPT_WITH_ROLE_TO_TARGET = "C4872";

  /** The include value that returns each concept's roles. */
  private static final String ROLES_INCLUDE = "roles";

  /** The query for the concepts with the role to the target, by codes. */
  private static final String BY_CODE_QUERY = getHasRoleQuery(ROLE_CODE, TARGET_CODE);

  // ---------------------------------------------------------------------------------------------
  // role and target: a role of the terminology, by code or name; target optional
  // ---------------------------------------------------------------------------------------------

  /**
   * Test HasRole by role code and target code returns a known concept with that role to that
   * target, and that every concept returned has it.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasRoleByCodeReturnsConceptsWithRoleToTarget() throws Exception {
    final List<Concept> concepts =
        fetchQueryResults(SEARCHED_TERMINOLOGY, BY_CODE_QUERY, ROLES_INCLUDE).getConcepts();

    assertThat(concepts).extracting(Concept::getCode).contains(CONCEPT_WITH_ROLE_TO_TARGET);
    assertThat(concepts).allMatch(SearchControllerHasRoleBehaviorTests::getHasRoleToTarget);
  }

  /**
   * Test HasRole by role name and full target name returns the same page as the codes.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasRoleByFullNameReturnsSamePageAsCode() throws Exception {
    final String byNameQuery = getHasRoleQuery(ROLE_NAME, TARGET_NAME);

    final List<String> byNameCodes = fetchCodes(SEARCHED_TERMINOLOGY, byNameQuery);
    final List<String> byCodeCodes = fetchCodes(SEARCHED_TERMINOLOGY, BY_CODE_QUERY);

    assertThat(byCodeCodes).isNotEmpty();
    assertThat(byNameCodes).containsExactlyElementsOf(byCodeCodes);
  }

  /**
   * Test HasRole without a target returns at least as many concepts as with one: the target only
   * narrows the role.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasRoleWithoutTargetReturnsEveryConceptWithRole() throws Exception {
    final String withoutTargetQuery = getHasRoleQuery(ROLE_CODE, null);

    final long withoutTargetTotal =
        fetchQueryResults(SEARCHED_TERMINOLOGY, withoutTargetQuery, ROLES_INCLUDE).getTotal();
    final long withTargetTotal =
        fetchQueryResults(SEARCHED_TERMINOLOGY, BY_CODE_QUERY, ROLES_INCLUDE).getTotal();

    assertThat(withTargetTotal).isPositive();
    assertThat(withoutTargetTotal).isGreaterThanOrEqualTo(withTargetTotal);
  }

  // ---------------------------------------------------------------------------------------------
  // Helpers
  // ---------------------------------------------------------------------------------------------

  /**
   * Returns a HasRole query as JSON.
   *
   * @param role the role code or name
   * @param target the target code or name, or null for any target
   * @return the query JSON
   */
  private static String getHasRoleQuery(final String role, final String target) {
    final boolean hasTarget = target != null;
    final String targetField = hasTarget ? ", \"target\": \"" + target + "\"" : "";
    return "{\"type\": \"HasRole\", \"role\": \"" + role + "\"" + targetField + "}";
  }

  /**
   * Returns whether the concept has the role to the target.
   *
   * @param concept the concept, with its roles
   * @return whether it has the role to the target
   */
  private static boolean getHasRoleToTarget(final Concept concept) {
    return concept.getRoles().stream()
        .anyMatch(SearchControllerHasRoleBehaviorTests::getIsRoleToTarget);
  }

  /**
   * Returns whether the role is the searched role, pointing to the target.
   *
   * @param role the role
   * @return whether it's the role to the target
   */
  private static boolean getIsRoleToTarget(final Role role) {
    return ROLE_CODE.equals(role.getCode()) && TARGET_CODE.equals(role.getRelatedCode());
  }

  private static final ExpectedPage MATCHING_PAGE =
      new ExpectedPage(
          178,
          10,
          308,
          List.of(
              "C3224", "C3510", "C35780", "C35781", "C35782", "C35783", "C37257", "C3802", "C4022",
              "C40239"));
  private static final ExpectedPage UNRESTRICTED_PAGE =
      new ExpectedPage(
          0,
          10,
          15360,
          List.of(
              "C100051", "C100054", "C100093", "C101539", "C101540", "C101541", "C101542",
              "C102570", "C102845", "C102846"));
  private static final ExpectedPage EMPTY_PAGE = new ExpectedPage(0, 10, 0, List.of());

  // (terminology, selector, target fields, fixed page): 1 x 2 x 2 + 1 x 1 x 6 + 1 x 1 x 2 = 12
  // cases.
  // Keep omission/null outside the string product so optional-target behavior remains visible.
  private static Stream<Arguments> getReviewedInputsWithExpectedPages() {
    return union(
        cross(
            List.of(NCIT),
            List.of("R105", "Disease_Has_Abnormal_Cell"),
            List.of(getTargetFields("C36873"), getTargetFields("Melanoma Cell")),
            List.of(MATCHING_PAGE)),
        cross(
            List.of(NCIT),
            List.of("R105"),
            List.of(
                getTargetFields("melanoma cell"),
                getTargetFields("melanoma"),
                getTargetFields(" Melanoma Cell "),
                getTargetFields("__EVS_UNKNOWN_TARGET__"),
                getTargetFields(""),
                getTargetFields(" ")),
            List.of(EMPTY_PAGE)),
        cross(
            List.of(NCIT),
            List.of("R105"),
            List.of(ThreadLocalMapper.get().createObjectNode(), getTargetFields(null)),
            List.of(UNRESTRICTED_PAGE)));
  }

  @Tag("relationship-plan")
  @ParameterizedTest(name = "{index}: terminology={0}; selector={1}; target={2}; expected={3}")
  @MethodSource("getReviewedInputsWithExpectedPages")
  void testValidInputsReturnReviewedExpectedPage(
      final String terminology,
      final String selector,
      final ObjectNode targetFields,
      final ExpectedPage expectedPage)
      throws Exception {
    final ObjectNode query =
        ThreadLocalMapper.get().createObjectNode().put("type", "HasRole").put("role", selector);
    query.setAll(targetFields);

    final var response =
        fetchNodeQuery(
            terminology, query, "minimal", expectedPage.fromRecord(), expectedPage.pageSize());

    verifyExpectedPage(response, expectedPage);
  }

  private static ObjectNode getTargetFields(final String target) {
    return ThreadLocalMapper.get().createObjectNode().put("target", target);
  }
}
