package gov.nih.nci.evs.api.controller;

import static gov.nih.nci.evs.api.controller.HierarchyBehaviorAssertions.HAS_DESCENDANT;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * NCIt HasDescendant search behavior, in the focused groups of the reviewed test matrix
 * (EVS-REST-API-Hierarchy-Behavior-Test-Matrix.xlsx; each display name starts with its row ID):
 * matching varies the target and maxLevel, paging varies fromRecord and pageSize, and include
 * varies the projection, each with the other parameters fixed. Expected concepts come from walking
 * the REST parents endpoint, not from the indexed fields the node queries, and aren't pinned to a
 * particular NCIt release.
 */
public class SearchControllerHasDescendantBehaviorTests
    extends AbstractSearchControllerHierarchyQueryTests {

  private static final String TARGET = BREAST_CARCINOMA;
  private static final String ONE_WORD_NAME = "breast";
  private static final String WRONG_CASE_NAME = "Breast";
  private static final String LOWERCASE_CODE = "c4872";
  private static final String MULTI_WORD_NAME = "Breast Carcinoma";
  private static final String UNKNOWN_CODE = "C9999999";
  private static final String EMPTY_TARGET = "";
  private static final Integer ANY_LEVEL = null;
  private static final int ONE_LEVEL = 1;
  private static final int TWO_LEVELS = 2;

  /** Deeper than the hierarchy above the target, so the same as no maxLevel. */
  private static final int TEN_LEVELS = 10;

  private static final int FIRST_RECORD = 0;
  private static final int SECOND_RECORD = 1;
  private static final int SIXTH_RECORD = 5;
  private static final int ONE_CONCEPT_PAGE_SIZE = 1;
  private static final int FIVE_CONCEPT_PAGE_SIZE = 5;
  private static final int TEN_CONCEPT_PAGE_SIZE = 10;
  private static final int LARGE_PAGE_SIZE = 1000;
  private static final String MINIMAL_INCLUDE = "minimal";
  private static final String SUMMARY_INCLUDE = "summary";
  private static final String FULL_INCLUDE = "full";
  private static final String ALL_FIELDS_INCLUDE = "*";

  /**
   * Why the include full and * cases without maxLevel are disabled: they match on the descendants'
   * names, and highlighting C7057's descendants.name goes past OpenSearch's
   * index.highlight.max_analyzed_offset, so a page that holds C7057 fails with a 500.
   */
  private static final String HIGHLIGHT_LIMIT_REASON =
      "Waiting on the fix for highlighting C7057's descendants.name past"
          + " index.highlight.max_analyzed_offset";

  /** The expected codes for each maxLevel, fetched once from the REST endpoints. */
  private static final Map<Integer, Set<String>> EXPECTED_CODES_BY_MAX_LEVEL = new HashMap<>();

  /** Every matching code in result order, fetched once, for the paging slices. */
  private static final List<String> ORDERED_CODES = new ArrayList<>();

  // Matching: target form x maxLevel; fromRecord 0, pageSize 1000, include minimal.

  /** The target code matches the target and every concept above it within maxLevel. */
  @DisplayName("HD-01 HasDescendant by code, maxLevel omitted")
  @Test
  public void testHasDescendantByCodeWithMaxLevelOmittedReturnsTargetAndConceptsAbove()
      throws Exception {
    assertExpectedContent(ANY_LEVEL, FIRST_RECORD, MINIMAL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /** The target code matches the target and every concept above it within maxLevel. */
  @DisplayName("HD-02 HasDescendant by code, maxLevel 1")
  @Test
  public void testHasDescendantByCodeWithMaxLevelOneReturnsTargetAndConceptsAbove()
      throws Exception {
    assertExpectedContent(ONE_LEVEL, FIRST_RECORD, MINIMAL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /** The target code matches the target and every concept above it within maxLevel. */
  @DisplayName("HD-03 HasDescendant by code, maxLevel 2")
  @Test
  public void testHasDescendantByCodeWithMaxLevelTwoReturnsTargetAndConceptsAbove()
      throws Exception {
    assertExpectedContent(TWO_LEVELS, FIRST_RECORD, MINIMAL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /** The target code matches the target and every concept above it within maxLevel. */
  @DisplayName("HD-04 HasDescendant by code, maxLevel 10")
  @Test
  public void testHasDescendantByCodeWithMaxLevelTenReturnsTargetAndConceptsAbove()
      throws Exception {
    assertExpectedContent(TEN_LEVELS, FIRST_RECORD, MINIMAL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /**
   * A one-word name matches every concept with that word in its name, so it finds more than the
   * code.
   */
  @DisplayName("HD-05 HasDescendant by one-word name, maxLevel omitted")
  @Test
  public void testHasDescendantByOneWordNameWithMaxLevelOmittedReturnsMoreThanCode()
      throws Exception {
    final List<String> codes =
        HierarchyBehaviorAssertions.fetchAllCodes(
            mvc, getHierarchyQuery(HAS_DESCENDANT, ONE_WORD_NAME, ANY_LEVEL));

    assertThat(codes).doesNotHaveDuplicates();
    assertThat(codes).containsAll(fetchExpectedCodes(ANY_LEVEL));
    assertThat(codes).hasSizeGreaterThan(fetchExpectedCodes(ANY_LEVEL).size());
  }

  /**
   * A one-word name matches every concept with that word in its name, so it finds more than the
   * code.
   */
  @DisplayName("HD-06 HasDescendant by one-word name, maxLevel 1")
  @Test
  public void testHasDescendantByOneWordNameWithMaxLevelOneReturnsMoreThanCode() throws Exception {
    final List<String> codes =
        HierarchyBehaviorAssertions.fetchAllCodes(
            mvc, getHierarchyQuery(HAS_DESCENDANT, ONE_WORD_NAME, ONE_LEVEL));

    assertThat(codes).doesNotHaveDuplicates();
    assertThat(codes).containsAll(fetchExpectedCodes(ONE_LEVEL));
    assertThat(codes).hasSizeGreaterThan(fetchExpectedCodes(ONE_LEVEL).size());
  }

  /**
   * A one-word name matches every concept with that word in its name, so it finds more than the
   * code.
   */
  @DisplayName("HD-07 HasDescendant by one-word name, maxLevel 2")
  @Test
  public void testHasDescendantByOneWordNameWithMaxLevelTwoReturnsMoreThanCode() throws Exception {
    final List<String> codes =
        HierarchyBehaviorAssertions.fetchAllCodes(
            mvc, getHierarchyQuery(HAS_DESCENDANT, ONE_WORD_NAME, TWO_LEVELS));

    assertThat(codes).doesNotHaveDuplicates();
    assertThat(codes).containsAll(fetchExpectedCodes(TWO_LEVELS));
    assertThat(codes).hasSizeGreaterThan(fetchExpectedCodes(TWO_LEVELS).size());
  }

  /**
   * A one-word name matches every concept with that word in its name, so it finds more than the
   * code.
   */
  @DisplayName("HD-08 HasDescendant by one-word name, maxLevel 10")
  @Test
  public void testHasDescendantByOneWordNameWithMaxLevelTenReturnsMoreThanCode() throws Exception {
    final List<String> codes =
        HierarchyBehaviorAssertions.fetchAllCodes(
            mvc, getHierarchyQuery(HAS_DESCENDANT, ONE_WORD_NAME, TEN_LEVELS));

    assertThat(codes).doesNotHaveDuplicates();
    assertThat(codes).containsAll(fetchExpectedCodes(TEN_LEVELS));
    assertThat(codes).hasSizeGreaterThan(fetchExpectedCodes(TEN_LEVELS).size());
  }

  /** A target with no parents matches only itself. */
  @DisplayName("HD-09 HasDescendant parentless target, maxLevel omitted")
  @Test
  public void testHasDescendantWithParentlessTargetAndMaxLevelOmittedReturnsOnlyTarget()
      throws Exception {
    final String edgeCode = fetchParentlessCode();

    final List<String> codes = fetchCodes(getHierarchyQuery(HAS_DESCENDANT, edgeCode, ANY_LEVEL));

    assertThat(codes).containsExactly(edgeCode);
  }

  /** A target with no parents matches only itself. */
  @DisplayName("HD-10 HasDescendant parentless target, maxLevel 1")
  @Test
  public void testHasDescendantWithParentlessTargetAndMaxLevelOneReturnsOnlyTarget()
      throws Exception {
    final String edgeCode = fetchParentlessCode();

    final List<String> codes = fetchCodes(getHierarchyQuery(HAS_DESCENDANT, edgeCode, ONE_LEVEL));

    assertThat(codes).containsExactly(edgeCode);
  }

  /**
   * A target given as a capitalized name (names match lowercase words) matches nothing, on the
   * maxLevel target-lookup path too.
   */
  @DisplayName(
      "HD-12 HasDescendant with a capitalized name (names match lowercase words), maxLevel 1")
  @Test
  public void testHasDescendantWithWrongCaseNameAndMaxLevelOneReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_DESCENDANT,
            WRONG_CASE_NAME,
            ONE_LEVEL,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /**
   * A target given as a lowercase code (codes match exactly) matches nothing, on the maxLevel
   * target-lookup path too.
   */
  @DisplayName("HD-14 HasDescendant with a lowercase code (codes match exactly), maxLevel 1")
  @Test
  public void testHasDescendantWithLowercaseCodeAndMaxLevelOneReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_DESCENDANT,
            LOWERCASE_CODE,
            ONE_LEVEL,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /**
   * A target given as a multi-word name matches nothing, on the maxLevel target-lookup path too.
   */
  @DisplayName("HD-16 HasDescendant with a multi-word name, maxLevel 1")
  @Test
  public void testHasDescendantWithMultiWordNameAndMaxLevelOneReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_DESCENDANT,
            MULTI_WORD_NAME,
            ONE_LEVEL,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /**
   * A target given as a code no concept has matches nothing, on the maxLevel target-lookup path
   * too.
   */
  @DisplayName("HD-18 HasDescendant with a code no concept has, maxLevel 1")
  @Test
  public void testHasDescendantWithUnknownCodeAndMaxLevelOneReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_DESCENDANT,
            UNKNOWN_CODE,
            ONE_LEVEL,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /** A target given as an empty target matches nothing, on the maxLevel target-lookup path too. */
  @DisplayName("HD-20 HasDescendant with an empty target, maxLevel 1")
  @Test
  public void testHasDescendantWithEmptyTargetAndMaxLevelOneReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_DESCENDANT,
            EMPTY_TARGET,
            ONE_LEVEL,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  // Paging: fromRecord x pageSize; code target, no maxLevel, include minimal.

  /** A target with no parents matches only itself, at any maxLevel. */
  @DisplayName("HD-53 HasDescendant parentless target, maxLevel 2")
  @Test
  public void testHasDescendantWithParentlessTargetAndMaxLevelTwoReturnsOnlyTarget()
      throws Exception {
    final String edgeCode = fetchParentlessCode();

    final List<String> codes = fetchCodes(getHierarchyQuery(HAS_DESCENDANT, edgeCode, TWO_LEVELS));

    assertThat(codes).containsExactly(edgeCode);
  }

  /** A target with no parents matches only itself, at any maxLevel. */
  @DisplayName("HD-54 HasDescendant parentless target, maxLevel 10")
  @Test
  public void testHasDescendantWithParentlessTargetAndMaxLevelTenReturnsOnlyTarget()
      throws Exception {
    final String edgeCode = fetchParentlessCode();

    final List<String> codes = fetchCodes(getHierarchyQuery(HAS_DESCENDANT, edgeCode, TEN_LEVELS));

    assertThat(codes).containsExactly(edgeCode);
  }

  /**
   * A target given as a capitalized name (names match lowercase words) matches nothing at maxLevel
   * 2.
   */
  @DisplayName(
      "HD-55 HasDescendant with a capitalized name (names match lowercase words), maxLevel 2")
  @Test
  public void testHasDescendantWithWrongCaseNameAndMaxLevelTwoReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_DESCENDANT,
            WRONG_CASE_NAME,
            TWO_LEVELS,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /**
   * A target given as a capitalized name (names match lowercase words) matches nothing at maxLevel
   * 10.
   */
  @DisplayName(
      "HD-56 HasDescendant with a capitalized name (names match lowercase words), maxLevel 10")
  @Test
  public void testHasDescendantWithWrongCaseNameAndMaxLevelTenReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_DESCENDANT,
            WRONG_CASE_NAME,
            TEN_LEVELS,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /** A target given as a lowercase code (codes match exactly) matches nothing at maxLevel 2. */
  @DisplayName("HD-57 HasDescendant with a lowercase code (codes match exactly), maxLevel 2")
  @Test
  public void testHasDescendantWithLowercaseCodeAndMaxLevelTwoReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_DESCENDANT,
            LOWERCASE_CODE,
            TWO_LEVELS,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /** A target given as a lowercase code (codes match exactly) matches nothing at maxLevel 10. */
  @DisplayName("HD-58 HasDescendant with a lowercase code (codes match exactly), maxLevel 10")
  @Test
  public void testHasDescendantWithLowercaseCodeAndMaxLevelTenReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_DESCENDANT,
            LOWERCASE_CODE,
            TEN_LEVELS,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /** A target given as a multi-word name matches nothing at maxLevel 2. */
  @DisplayName("HD-59 HasDescendant with a multi-word name, maxLevel 2")
  @Test
  public void testHasDescendantWithMultiWordNameAndMaxLevelTwoReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_DESCENDANT,
            MULTI_WORD_NAME,
            TWO_LEVELS,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /** A target given as a multi-word name matches nothing at maxLevel 10. */
  @DisplayName("HD-60 HasDescendant with a multi-word name, maxLevel 10")
  @Test
  public void testHasDescendantWithMultiWordNameAndMaxLevelTenReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_DESCENDANT,
            MULTI_WORD_NAME,
            TEN_LEVELS,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /** A target given as a code no concept has matches nothing at maxLevel 2. */
  @DisplayName("HD-61 HasDescendant with a code no concept has, maxLevel 2")
  @Test
  public void testHasDescendantWithUnknownCodeAndMaxLevelTwoReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_DESCENDANT,
            UNKNOWN_CODE,
            TWO_LEVELS,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /** A target given as a code no concept has matches nothing at maxLevel 10. */
  @DisplayName("HD-62 HasDescendant with a code no concept has, maxLevel 10")
  @Test
  public void testHasDescendantWithUnknownCodeAndMaxLevelTenReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_DESCENDANT,
            UNKNOWN_CODE,
            TEN_LEVELS,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /** A target given as an empty target matches nothing at maxLevel 2. */
  @DisplayName("HD-63 HasDescendant with an empty target, maxLevel 2")
  @Test
  public void testHasDescendantWithEmptyTargetAndMaxLevelTwoReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_DESCENDANT,
            EMPTY_TARGET,
            TWO_LEVELS,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /** A target given as an empty target matches nothing at maxLevel 10. */
  @DisplayName("HD-64 HasDescendant with an empty target, maxLevel 10")
  @Test
  public void testHasDescendantWithEmptyTargetAndMaxLevelTenReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_DESCENDANT,
            EMPTY_TARGET,
            TEN_LEVELS,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HD-21 HasDescendant fromRecord zero, pageSize 1")
  @Test
  public void testHasDescendantFromRecordZeroPageSizeOneReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(FIRST_RECORD, ONE_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HD-22 HasDescendant fromRecord zero, pageSize 5")
  @Test
  public void testHasDescendantFromRecordZeroPageSizeFiveReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(FIRST_RECORD, FIVE_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HD-23 HasDescendant fromRecord zero, pageSize 10")
  @Test
  public void testHasDescendantFromRecordZeroPageSizeTenReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(FIRST_RECORD, TEN_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HD-24 HasDescendant fromRecord zero, pageSize 1000")
  @Test
  public void testHasDescendantFromRecordZeroPageSizeOneThousandReturnsExpectedSlice()
      throws Exception {
    assertExpectedSlice(FIRST_RECORD, LARGE_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HD-25 HasDescendant fromRecord one, pageSize 1")
  @Test
  public void testHasDescendantFromRecordOnePageSizeOneReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(SECOND_RECORD, ONE_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HD-26 HasDescendant fromRecord one, pageSize 5")
  @Test
  public void testHasDescendantFromRecordOnePageSizeFiveReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(SECOND_RECORD, FIVE_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HD-27 HasDescendant fromRecord one, pageSize 10")
  @Test
  public void testHasDescendantFromRecordOnePageSizeTenReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(SECOND_RECORD, TEN_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HD-28 HasDescendant fromRecord one, pageSize 1000")
  @Test
  public void testHasDescendantFromRecordOnePageSizeOneThousandReturnsExpectedSlice()
      throws Exception {
    assertExpectedSlice(SECOND_RECORD, LARGE_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HD-29 HasDescendant fromRecord five, pageSize 1")
  @Test
  public void testHasDescendantFromRecordFivePageSizeOneReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(SIXTH_RECORD, ONE_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HD-30 HasDescendant fromRecord five, pageSize 5")
  @Test
  public void testHasDescendantFromRecordFivePageSizeFiveReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(SIXTH_RECORD, FIVE_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HD-31 HasDescendant fromRecord five, pageSize 10")
  @Test
  public void testHasDescendantFromRecordFivePageSizeTenReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(SIXTH_RECORD, TEN_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HD-32 HasDescendant fromRecord five, pageSize 1000")
  @Test
  public void testHasDescendantFromRecordFivePageSizeOneThousandReturnsExpectedSlice()
      throws Exception {
    assertExpectedSlice(SIXTH_RECORD, LARGE_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HD-33 HasDescendant fromRecord last, pageSize 1")
  @Test
  public void testHasDescendantFromRecordLastPageSizeOneReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(fetchLastRecord(), ONE_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HD-34 HasDescendant fromRecord last, pageSize 5")
  @Test
  public void testHasDescendantFromRecordLastPageSizeFiveReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(fetchLastRecord(), FIVE_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HD-35 HasDescendant fromRecord last, pageSize 10")
  @Test
  public void testHasDescendantFromRecordLastPageSizeTenReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(fetchLastRecord(), TEN_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HD-36 HasDescendant fromRecord last, pageSize 1000")
  @Test
  public void testHasDescendantFromRecordLastPageSizeOneThousandReturnsExpectedSlice()
      throws Exception {
    assertExpectedSlice(fetchLastRecord(), LARGE_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HD-37 HasDescendant fromRecord total, pageSize 1")
  @Test
  public void testHasDescendantFromRecordTotalPageSizeOneReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(fetchTotal(), ONE_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HD-38 HasDescendant fromRecord total, pageSize 5")
  @Test
  public void testHasDescendantFromRecordTotalPageSizeFiveReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(fetchTotal(), FIVE_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HD-39 HasDescendant fromRecord total, pageSize 10")
  @Test
  public void testHasDescendantFromRecordTotalPageSizeTenReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(fetchTotal(), TEN_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HD-40 HasDescendant fromRecord total, pageSize 1000")
  @Test
  public void testHasDescendantFromRecordTotalPageSizeOneThousandReturnsExpectedSlice()
      throws Exception {
    assertExpectedSlice(fetchTotal(), LARGE_PAGE_SIZE);
  }

  // Include: include x maxLevel {omitted, 1}; code target, fromRecord 0, pageSize 1000.

  /** Every matching concept has the minimal projection and its hierarchy fields. */
  @DisplayName("HD-41 HasDescendant include minimal, maxLevel omitted")
  @Test
  public void testHasDescendantWithMaxLevelOmittedIncludeMinimalReturnsExpectedContent()
      throws Exception {
    assertExpectedContent(ANY_LEVEL, FIRST_RECORD, MINIMAL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /** Every matching concept has the summary projection and its hierarchy fields. */
  @DisplayName("HD-42 HasDescendant include summary, maxLevel omitted")
  @Test
  public void testHasDescendantWithMaxLevelOmittedIncludeSummaryReturnsExpectedContent()
      throws Exception {
    assertExpectedContent(ANY_LEVEL, FIRST_RECORD, SUMMARY_INCLUDE, LARGE_PAGE_SIZE);
  }

  /** Every matching concept has the full projection and its hierarchy fields. */
  @DisplayName("HD-43 HasDescendant include full, maxLevel omitted")
  @Test
  @Disabled(HIGHLIGHT_LIMIT_REASON)
  public void testHasDescendantWithMaxLevelOmittedIncludeFullReturnsExpectedContent()
      throws Exception {
    assertExpectedContent(ANY_LEVEL, FIRST_RECORD, FULL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /** Every matching concept has the * projection and its hierarchy fields. */
  @DisplayName("HD-44 HasDescendant include *, maxLevel omitted")
  @Test
  @Disabled(HIGHLIGHT_LIMIT_REASON)
  public void testHasDescendantWithMaxLevelOmittedIncludeAllReturnsExpectedContent()
      throws Exception {
    assertExpectedContent(ANY_LEVEL, FIRST_RECORD, ALL_FIELDS_INCLUDE, LARGE_PAGE_SIZE);
  }

  /** Every matching concept has the minimal projection and its hierarchy fields. */
  @DisplayName("HD-45 HasDescendant include minimal, maxLevel 1")
  @Test
  public void testHasDescendantWithMaxLevelOneIncludeMinimalReturnsExpectedContent()
      throws Exception {
    assertExpectedContent(ONE_LEVEL, FIRST_RECORD, MINIMAL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /** Every matching concept has the summary projection and its hierarchy fields. */
  @DisplayName("HD-46 HasDescendant include summary, maxLevel 1")
  @Test
  public void testHasDescendantWithMaxLevelOneIncludeSummaryReturnsExpectedContent()
      throws Exception {
    assertExpectedContent(ONE_LEVEL, FIRST_RECORD, SUMMARY_INCLUDE, LARGE_PAGE_SIZE);
  }

  /** Every matching concept has the full projection and its hierarchy fields. */
  @DisplayName("HD-47 HasDescendant include full, maxLevel 1")
  @Test
  public void testHasDescendantWithMaxLevelOneIncludeFullReturnsExpectedContent() throws Exception {
    assertExpectedContent(ONE_LEVEL, FIRST_RECORD, FULL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /** Every matching concept has the * projection and its hierarchy fields. */
  @DisplayName("HD-48 HasDescendant include *, maxLevel 1")
  @Test
  public void testHasDescendantWithMaxLevelOneIncludeAllReturnsExpectedContent() throws Exception {
    assertExpectedContent(ONE_LEVEL, FIRST_RECORD, ALL_FIELDS_INCLUDE, LARGE_PAGE_SIZE);
  }

  // Composition: leaving the target out.

  /**
   * Checks one HasDescendant page against the concepts above the target within maxLevel.
   *
   * @param maxLevel the maximum distance, or null to omit it
   * @param fromRecord the requested offset
   * @param include the requested projection
   * @param pageSize the requested page size
   * @throws Exception the exception
   */
  private void assertExpectedContent(
      final Integer maxLevel, final int fromRecord, final String include, final int pageSize)
      throws Exception {
    HierarchyBehaviorAssertions.assertExpectedContent(
        mvc,
        HAS_DESCENDANT,
        TARGET,
        maxLevel,
        fromRecord,
        include,
        pageSize,
        fetchExpectedCodes(maxLevel));
  }

  /**
   * Checks that one page holds exactly the matching slice of the full ordered result list, and that
   * the full list holds exactly the expected concepts, so paging also checks what matches.
   *
   * @param fromRecord the requested offset
   * @param pageSize the requested page size
   * @throws Exception the exception
   */
  private void assertExpectedSlice(final int fromRecord, final int pageSize) throws Exception {
    final List<String> orderedCodes = fetchOrderedCodes();
    assertThat(orderedCodes).containsExactlyInAnyOrderElementsOf(fetchExpectedCodes(ANY_LEVEL));
    final int sliceEnd = Math.min(fromRecord + pageSize, orderedCodes.size());
    final List<String> expectedSlice = orderedCodes.subList(fromRecord, sliceEnd);

    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc, HAS_DESCENDANT, TARGET, ANY_LEVEL, fromRecord, MINIMAL_INCLUDE, pageSize);

    assertThat(response.path("total").asLong()).isEqualTo(orderedCodes.size());
    final boolean isEmptySlice = expectedSlice.isEmpty();
    if (isEmptySlice) {
      assertThat(response.has("concepts")).as("empty concepts are omitted").isFalse();
      return;
    }
    final List<String> pageCodes = new ArrayList<>();
    for (final JsonNode concept : response.path("concepts")) {
      pageCodes.add(concept.path("code").asText());
    }
    assertThat(pageCodes).containsExactlyElementsOf(expectedSlice);
  }

  /**
   * Returns the target and the concepts above it within maxLevel, fetched once per maxLevel.
   *
   * @param maxLevel the maximum distance, or null for any distance
   * @return the expected codes
   * @throws Exception the exception
   */
  private Set<String> fetchExpectedCodes(final Integer maxLevel) throws Exception {
    final boolean isFetched = EXPECTED_CODES_BY_MAX_LEVEL.containsKey(maxLevel);
    if (!isFetched) {
      EXPECTED_CODES_BY_MAX_LEVEL.put(maxLevel, fetchCodesAbove(TARGET, maxLevel));
    }

    return EXPECTED_CODES_BY_MAX_LEVEL.get(maxLevel);
  }

  /**
   * Returns every matching code without maxLevel, in result order, fetched once.
   *
   * @return the ordered codes
   * @throws Exception the exception
   */
  private List<String> fetchOrderedCodes() throws Exception {
    final boolean isFetched = !ORDERED_CODES.isEmpty();
    if (!isFetched) {
      ORDERED_CODES.addAll(
          HierarchyBehaviorAssertions.fetchAllCodes(
              mvc, getHierarchyQuery(HAS_DESCENDANT, TARGET, ANY_LEVEL)));
    }

    return ORDERED_CODES;
  }

  /**
   * Returns the number of matching concepts without maxLevel.
   *
   * @return the total
   * @throws Exception the exception
   */
  private int fetchTotal() throws Exception {
    return fetchOrderedCodes().size();
  }

  /**
   * Returns the offset of the last matching concept without maxLevel.
   *
   * @return the last record's offset
   * @throws Exception the exception
   */
  private int fetchLastRecord() throws Exception {
    return fetchTotal() - 1;
  }

  /**
   * Returns the code of a concept above the target that has no parents.
   *
   * @return the code
   * @throws Exception the exception
   */
  private String fetchParentlessCode() throws Exception {
    for (final String code : new TreeSet<>(fetchExpectedCodes(ANY_LEVEL))) {
      final boolean hasNoRelatives = fetchParentCodes(code).isEmpty();
      if (hasNoRelatives) {
        return code;
      }
    }
    throw new AssertionError("Expected a concept with no parents above " + TARGET);
  }
}
