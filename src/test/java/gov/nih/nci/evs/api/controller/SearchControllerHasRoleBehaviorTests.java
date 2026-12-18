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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * NCIt HasRole search behavior across target, offset, include, and page size choices. Each case
 * checks the returned page and one representative concept without pinning its identity to a
 * particular NCIt release.
 */
public class SearchControllerHasRoleBehaviorTests extends AbstractSearchControllerQueryNodeTests {

  private static final int FIRST_RESULT_OFFSET = 0;
  private static final int SIXTH_RESULT_OFFSET = 5;
  private static final int ONE_CONCEPT_PAGE_SIZE = 1;
  private static final int FIVE_CONCEPT_PAGE_SIZE = 5;
  private static final int TEN_CONCEPT_PAGE_SIZE = 10;
  private static final int LARGE_PAGE_SIZE = 1000;
  private static final String MINIMAL_INCLUDE = "minimal";
  private static final String SUMMARY_INCLUDE = "summary";
  private static final String FULL_INCLUDE = "full";
  private static final String ALL_FIELDS_INCLUDE = "*";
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
        HasRoleBehaviorAssertions.fetchResponse(
            mvc, MELANOMA, null, MINIMAL_INCLUDE, TEN_CONCEPT_PAGE_SIZE);

    assertThat(response.path("total").isIntegralNumber()).isTrue();
    assertThat(response.path("total").asLong()).isZero();
    assertThat(response.has("concepts")).isFalse();
  }

  /** An offset of five starts at the sixth concept in the same sorted result set. */
  @Test
  public void testHasRoleWithoutTargetFromRecordFiveReturnsSixthConcept() throws Exception {
    final JsonNode firstPage =
        HasRoleBehaviorAssertions.fetchResponse(
            mvc, null, FIRST_RESULT_OFFSET, MINIMAL_INCLUDE, TEN_CONCEPT_PAGE_SIZE);
    final JsonNode sixthConceptPage =
        HasRoleBehaviorAssertions.fetchResponse(
            mvc, null, SIXTH_RESULT_OFFSET, MINIMAL_INCLUDE, ONE_CONCEPT_PAGE_SIZE);

    final JsonNode firstPageConcepts = firstPage.path("concepts");
    assertThat(firstPageConcepts.size()).isEqualTo(TEN_CONCEPT_PAGE_SIZE);
    final String sixthCode = firstPageConcepts.get(SIXTH_RESULT_OFFSET).path("code").asText();

    final JsonNode sixthPageConcepts = sixthConceptPage.path("concepts");
    assertThat(sixthPageConcepts.size()).isEqualTo(ONE_CONCEPT_PAGE_SIZE);
    assertThat(sixthPageConcepts.get(FIRST_RESULT_OFFSET).path("code").asText())
        .isEqualTo(sixthCode);
  }

  /** Summary exposes the known matching concept's synonyms. */
  @Test
  public void testHasRoleWithTargetIncludeSummaryReturnsKnownConceptSynonyms() throws Exception {
    final JsonNode concept = HasRoleBehaviorAssertions.fetchKnownRoleConcept(mvc, SUMMARY_INCLUDE);

    assertThat(concept.path("synonyms").isArray()).isTrue();
    assertThat(concept.path("synonyms").size()).isPositive();
  }

  /** The all-fields include exposes the known matching concept's ancestors. */
  @Test
  public void testHasRoleWithTargetIncludeAllReturnsKnownConceptAncestors() throws Exception {
    final JsonNode concept =
        HasRoleBehaviorAssertions.fetchKnownRoleConcept(mvc, ALL_FIELDS_INCLUDE);

    assertThat(concept.path("ancestors").isArray()).isTrue();
    assertThat(concept.path("ancestors").size()).isPositive();
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  0           minimal  1
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[001]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordZeroIncludeMinimalPageSizeOneReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, FIRST_RESULT_OFFSET, MINIMAL_INCLUDE, ONE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  0           minimal  5
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[002]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordZeroIncludeMinimalPageSizeFiveReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, FIRST_RESULT_OFFSET, MINIMAL_INCLUDE, FIVE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  0           minimal  10
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[003]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordZeroIncludeMinimalPageSizeTenReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, FIRST_RESULT_OFFSET, MINIMAL_INCLUDE, TEN_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  0           minimal  1000
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[004]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordZeroIncludeMinimalPageSizeOneThousandReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, FIRST_RESULT_OFFSET, MINIMAL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  0           summary  1
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[005]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordZeroIncludeSummaryPageSizeOneReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, FIRST_RESULT_OFFSET, SUMMARY_INCLUDE, ONE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  0           summary  5
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[006]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordZeroIncludeSummaryPageSizeFiveReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, FIRST_RESULT_OFFSET, SUMMARY_INCLUDE, FIVE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  0           summary  10
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[007]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordZeroIncludeSummaryPageSizeTenReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, FIRST_RESULT_OFFSET, SUMMARY_INCLUDE, TEN_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  0           summary  1000
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[008]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordZeroIncludeSummaryPageSizeOneThousandReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, FIRST_RESULT_OFFSET, SUMMARY_INCLUDE, LARGE_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  0           full     1
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[009]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordZeroIncludeFullPageSizeOneReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, FIRST_RESULT_OFFSET, FULL_INCLUDE, ONE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  0           full     5
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[010]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordZeroIncludeFullPageSizeFiveReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, FIRST_RESULT_OFFSET, FULL_INCLUDE, FIVE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  0           full     10
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[011]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordZeroIncludeFullPageSizeTenReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, FIRST_RESULT_OFFSET, FULL_INCLUDE, TEN_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  0           full     1000
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[012]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordZeroIncludeFullPageSizeOneThousandReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, FIRST_RESULT_OFFSET, FULL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  0           *        1
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[013]")
  @Test
  public void testHasRoleWithTargetBreastFromRecordZeroIncludeAllPageSizeOneReturnsExpectedContent()
      throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, FIRST_RESULT_OFFSET, ALL_FIELDS_INCLUDE, ONE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  0           *        5
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[014]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordZeroIncludeAllPageSizeFiveReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, FIRST_RESULT_OFFSET, ALL_FIELDS_INCLUDE, FIVE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  0           *        10
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[015]")
  @Test
  public void testHasRoleWithTargetBreastFromRecordZeroIncludeAllPageSizeTenReturnsExpectedContent()
      throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, FIRST_RESULT_OFFSET, ALL_FIELDS_INCLUDE, TEN_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  0           *        1000
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[016]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordZeroIncludeAllPageSizeOneThousandReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, FIRST_RESULT_OFFSET, ALL_FIELDS_INCLUDE, LARGE_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  5           minimal  1
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[017]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordFiveIncludeMinimalPageSizeOneReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, SIXTH_RESULT_OFFSET, MINIMAL_INCLUDE, ONE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  5           minimal  5
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[018]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordFiveIncludeMinimalPageSizeFiveReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, SIXTH_RESULT_OFFSET, MINIMAL_INCLUDE, FIVE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  5           minimal  10
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[019]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordFiveIncludeMinimalPageSizeTenReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, SIXTH_RESULT_OFFSET, MINIMAL_INCLUDE, TEN_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  5           minimal  1000
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[020]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordFiveIncludeMinimalPageSizeOneThousandReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, SIXTH_RESULT_OFFSET, MINIMAL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  5           summary  1
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[021]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordFiveIncludeSummaryPageSizeOneReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, SIXTH_RESULT_OFFSET, SUMMARY_INCLUDE, ONE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  5           summary  5
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[022]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordFiveIncludeSummaryPageSizeFiveReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, SIXTH_RESULT_OFFSET, SUMMARY_INCLUDE, FIVE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  5           summary  10
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[023]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordFiveIncludeSummaryPageSizeTenReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, SIXTH_RESULT_OFFSET, SUMMARY_INCLUDE, TEN_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  5           summary  1000
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[024]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordFiveIncludeSummaryPageSizeOneThousandReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, SIXTH_RESULT_OFFSET, SUMMARY_INCLUDE, LARGE_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  5           full     1
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[025]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordFiveIncludeFullPageSizeOneReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, SIXTH_RESULT_OFFSET, FULL_INCLUDE, ONE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  5           full     5
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[026]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordFiveIncludeFullPageSizeFiveReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, SIXTH_RESULT_OFFSET, FULL_INCLUDE, FIVE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  5           full     10
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[027]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordFiveIncludeFullPageSizeTenReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, SIXTH_RESULT_OFFSET, FULL_INCLUDE, TEN_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  5           full     1000
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[028]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordFiveIncludeFullPageSizeOneThousandReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, SIXTH_RESULT_OFFSET, FULL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  5           *        1
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[029]")
  @Test
  public void testHasRoleWithTargetBreastFromRecordFiveIncludeAllPageSizeOneReturnsExpectedContent()
      throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, SIXTH_RESULT_OFFSET, ALL_FIELDS_INCLUDE, ONE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  5           *        5
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[030]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordFiveIncludeAllPageSizeFiveReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, SIXTH_RESULT_OFFSET, ALL_FIELDS_INCLUDE, FIVE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  5           *        10
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[031]")
  @Test
  public void testHasRoleWithTargetBreastFromRecordFiveIncludeAllPageSizeTenReturnsExpectedContent()
      throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, SIXTH_RESULT_OFFSET, ALL_FIELDS_INCLUDE, TEN_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * C12971  5           *        1000
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[032]")
  @Test
  public void
      testHasRoleWithTargetBreastFromRecordFiveIncludeAllPageSizeOneThousandReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, BREAST, SIXTH_RESULT_OFFSET, ALL_FIELDS_INCLUDE, LARGE_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 0           minimal  1
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[033]")
  @Test
  public void
      testHasRoleWithoutTargetFromRecordZeroIncludeMinimalPageSizeOneReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, FIRST_RESULT_OFFSET, MINIMAL_INCLUDE, ONE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 0           minimal  5
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[034]")
  @Test
  public void
      testHasRoleWithoutTargetFromRecordZeroIncludeMinimalPageSizeFiveReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, FIRST_RESULT_OFFSET, MINIMAL_INCLUDE, FIVE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 0           minimal  10
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[035]")
  @Test
  public void
      testHasRoleWithoutTargetFromRecordZeroIncludeMinimalPageSizeTenReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, FIRST_RESULT_OFFSET, MINIMAL_INCLUDE, TEN_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 0           minimal  1000
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[036]")
  @Test
  public void
      testHasRoleWithoutTargetFromRecordZeroIncludeMinimalPageSizeOneThousandReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, FIRST_RESULT_OFFSET, MINIMAL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 0           summary  1
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[037]")
  @Test
  public void
      testHasRoleWithoutTargetFromRecordZeroIncludeSummaryPageSizeOneReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, FIRST_RESULT_OFFSET, SUMMARY_INCLUDE, ONE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 0           summary  5
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[038]")
  @Test
  public void
      testHasRoleWithoutTargetFromRecordZeroIncludeSummaryPageSizeFiveReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, FIRST_RESULT_OFFSET, SUMMARY_INCLUDE, FIVE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 0           summary  10
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[039]")
  @Test
  public void
      testHasRoleWithoutTargetFromRecordZeroIncludeSummaryPageSizeTenReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, FIRST_RESULT_OFFSET, SUMMARY_INCLUDE, TEN_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 0           summary  1000
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[040]")
  @Test
  public void
      testHasRoleWithoutTargetFromRecordZeroIncludeSummaryPageSizeOneThousandReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, FIRST_RESULT_OFFSET, SUMMARY_INCLUDE, LARGE_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 0           full     1
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[041]")
  @Test
  public void testHasRoleWithoutTargetFromRecordZeroIncludeFullPageSizeOneReturnsExpectedContent()
      throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, FIRST_RESULT_OFFSET, FULL_INCLUDE, ONE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 0           full     5
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[042]")
  @Test
  public void testHasRoleWithoutTargetFromRecordZeroIncludeFullPageSizeFiveReturnsExpectedContent()
      throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, FIRST_RESULT_OFFSET, FULL_INCLUDE, FIVE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 0           full     10
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[043]")
  @Test
  public void testHasRoleWithoutTargetFromRecordZeroIncludeFullPageSizeTenReturnsExpectedContent()
      throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, FIRST_RESULT_OFFSET, FULL_INCLUDE, TEN_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 0           full     1000
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[044]")
  @Test
  public void
      testHasRoleWithoutTargetFromRecordZeroIncludeFullPageSizeOneThousandReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, FIRST_RESULT_OFFSET, FULL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 0           *        1
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[045]")
  @Test
  public void testHasRoleWithoutTargetFromRecordZeroIncludeAllPageSizeOneReturnsExpectedContent()
      throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, FIRST_RESULT_OFFSET, ALL_FIELDS_INCLUDE, ONE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 0           *        5
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[046]")
  @Test
  public void testHasRoleWithoutTargetFromRecordZeroIncludeAllPageSizeFiveReturnsExpectedContent()
      throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, FIRST_RESULT_OFFSET, ALL_FIELDS_INCLUDE, FIVE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 0           *        10
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[047]")
  @Test
  public void testHasRoleWithoutTargetFromRecordZeroIncludeAllPageSizeTenReturnsExpectedContent()
      throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, FIRST_RESULT_OFFSET, ALL_FIELDS_INCLUDE, TEN_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 0           *        1000
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[048]")
  @Test
  public void
      testHasRoleWithoutTargetFromRecordZeroIncludeAllPageSizeOneThousandReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, FIRST_RESULT_OFFSET, ALL_FIELDS_INCLUDE, LARGE_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 5           minimal  1
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[049]")
  @Test
  public void
      testHasRoleWithoutTargetFromRecordFiveIncludeMinimalPageSizeOneReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, SIXTH_RESULT_OFFSET, MINIMAL_INCLUDE, ONE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 5           minimal  5
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[050]")
  @Test
  public void
      testHasRoleWithoutTargetFromRecordFiveIncludeMinimalPageSizeFiveReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, SIXTH_RESULT_OFFSET, MINIMAL_INCLUDE, FIVE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 5           minimal  10
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[051]")
  @Test
  public void
      testHasRoleWithoutTargetFromRecordFiveIncludeMinimalPageSizeTenReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, SIXTH_RESULT_OFFSET, MINIMAL_INCLUDE, TEN_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 5           minimal  1000
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[052]")
  @Test
  public void
      testHasRoleWithoutTargetFromRecordFiveIncludeMinimalPageSizeOneThousandReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, SIXTH_RESULT_OFFSET, MINIMAL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 5           summary  1
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[053]")
  @Test
  public void
      testHasRoleWithoutTargetFromRecordFiveIncludeSummaryPageSizeOneReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, SIXTH_RESULT_OFFSET, SUMMARY_INCLUDE, ONE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 5           summary  5
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[054]")
  @Test
  public void
      testHasRoleWithoutTargetFromRecordFiveIncludeSummaryPageSizeFiveReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, SIXTH_RESULT_OFFSET, SUMMARY_INCLUDE, FIVE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 5           summary  10
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[055]")
  @Test
  public void
      testHasRoleWithoutTargetFromRecordFiveIncludeSummaryPageSizeTenReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, SIXTH_RESULT_OFFSET, SUMMARY_INCLUDE, TEN_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 5           summary  1000
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[056]")
  @Test
  public void
      testHasRoleWithoutTargetFromRecordFiveIncludeSummaryPageSizeOneThousandReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, SIXTH_RESULT_OFFSET, SUMMARY_INCLUDE, LARGE_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 5           full     1
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[057]")
  @Test
  public void testHasRoleWithoutTargetFromRecordFiveIncludeFullPageSizeOneReturnsExpectedContent()
      throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, SIXTH_RESULT_OFFSET, FULL_INCLUDE, ONE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 5           full     5
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[058]")
  @Test
  public void testHasRoleWithoutTargetFromRecordFiveIncludeFullPageSizeFiveReturnsExpectedContent()
      throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, SIXTH_RESULT_OFFSET, FULL_INCLUDE, FIVE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 5           full     10
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[059]")
  @Test
  public void testHasRoleWithoutTargetFromRecordFiveIncludeFullPageSizeTenReturnsExpectedContent()
      throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, SIXTH_RESULT_OFFSET, FULL_INCLUDE, TEN_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 5           full     1000
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[060]")
  @Test
  public void
      testHasRoleWithoutTargetFromRecordFiveIncludeFullPageSizeOneThousandReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, SIXTH_RESULT_OFFSET, FULL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 5           *        1
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[061]")
  @Test
  public void testHasRoleWithoutTargetFromRecordFiveIncludeAllPageSizeOneReturnsExpectedContent()
      throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, SIXTH_RESULT_OFFSET, ALL_FIELDS_INCLUDE, ONE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 5           *        5
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[062]")
  @Test
  public void testHasRoleWithoutTargetFromRecordFiveIncludeAllPageSizeFiveReturnsExpectedContent()
      throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, SIXTH_RESULT_OFFSET, ALL_FIELDS_INCLUDE, FIVE_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 5           *        10
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[063]")
  @Test
  public void testHasRoleWithoutTargetFromRecordFiveIncludeAllPageSizeTenReturnsExpectedContent()
      throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, SIXTH_RESULT_OFFSET, ALL_FIELDS_INCLUDE, TEN_CONCEPT_PAGE_SIZE);
  }

  /*
   * Target  FromRecord  include  pageSize
   * omitted 5           *        1000
   */
  @DisplayName("testHasRoleSearchReturnsExpectedContent[064]")
  @Test
  public void
      testHasRoleWithoutTargetFromRecordFiveIncludeAllPageSizeOneThousandReturnsExpectedContent()
          throws Exception {
    HasRoleBehaviorAssertions.assertExpectedContent(
        mvc, null, SIXTH_RESULT_OFFSET, ALL_FIELDS_INCLUDE, LARGE_PAGE_SIZE);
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

  private static final int FIRST_RECORD = 0;
  private static final int DEFAULT_PAGE_SIZE = 10;
  private static final String TIME_TAKEN_FIELD = "timeTaken";

  @Test
  public void testHasRoleWithOmittedFromRecordReturnsSameContentAsExplicitZero() throws Exception {
    final JsonNode omittedResponse =
        HasRoleBehaviorAssertions.fetchResponse(
            mvc, BREAST, null, MINIMAL_INCLUDE, DEFAULT_PAGE_SIZE);
    final JsonNode explicitResponse =
        HasRoleBehaviorAssertions.fetchResponse(
            mvc, BREAST, FIRST_RECORD, MINIMAL_INCLUDE, DEFAULT_PAGE_SIZE);

    assertSameContentExceptTimeTaken(omittedResponse, explicitResponse);
  }

  @Test
  public void testHasRoleWithOmittedPageSizeReturnsSameContentAsExplicitTen() throws Exception {
    final JsonNode omittedResponse =
        HasRoleBehaviorAssertions.fetchResponse(mvc, BREAST, FIRST_RECORD, MINIMAL_INCLUDE, null);
    final JsonNode explicitResponse =
        HasRoleBehaviorAssertions.fetchResponse(
            mvc, BREAST, FIRST_RECORD, MINIMAL_INCLUDE, DEFAULT_PAGE_SIZE);

    assertSameContentExceptTimeTaken(omittedResponse, explicitResponse);
  }

  @Test
  public void testHasRoleWithOmittedIncludeReturnsSameContentAsExplicitMinimal() throws Exception {
    final JsonNode omittedResponse =
        HasRoleBehaviorAssertions.fetchResponse(mvc, BREAST, FIRST_RECORD, null, DEFAULT_PAGE_SIZE);
    final JsonNode explicitResponse =
        HasRoleBehaviorAssertions.fetchResponse(
            mvc, BREAST, FIRST_RECORD, MINIMAL_INCLUDE, DEFAULT_PAGE_SIZE);

    assertSameContentExceptTimeTaken(omittedResponse, explicitResponse);
  }

  private static void assertSameContentExceptTimeTaken(
      final JsonNode omittedResponse, final JsonNode explicitResponse) {
    final ObjectNode omittedContent = omittedResponse.deepCopy();
    final ObjectNode explicitContent = explicitResponse.deepCopy();
    omittedContent.remove(TIME_TAKEN_FIELD);
    explicitContent.remove(TIME_TAKEN_FIELD);

    assertThat(omittedContent).isEqualTo(explicitContent);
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
  // Target omission/null are a separate product from string values.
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
