package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.ConceptResultList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * NCIt HasRole search behavior across target, offset, include, and page size choices. Each case
 * checks the returned page and one representative concept without pinning its identity to a
 * particular NCIt release.
 */
public class SearchControllerHasRoleBehaviorTests extends AbstractSearchControllerQueryTests {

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
}
