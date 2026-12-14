package gov.nih.nci.evs.api.controller;

import static gov.nih.nci.evs.api.controller.HierarchyBehaviorAssertions.HAS_ANCESTOR;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * NCIt HasAncestor search behavior, in the focused groups of the reviewed test matrix
 * (EVS-REST-API-Hierarchy-Behavior-Test-Matrix.xlsx; each display name starts with its row ID):
 * matching varies the target and maxLevel, paging varies fromRecord and pageSize, and include
 * varies the projection, each with the other parameters fixed. Expected concepts come from walking
 * the REST children endpoint, not from the indexed fields the node queries, and aren't pinned to a
 * particular NCIt release.
 */
public class SearchControllerHasAncestorBehaviorTests
    extends AbstractSearchControllerHierarchyQueryTests {

  private static final String TARGET = MELANOMA;
  private static final String ONE_WORD_NAME = "melanoma";
  private static final String WRONG_CASE_NAME = "Melanoma";
  private static final String LOWERCASE_CODE = "c3224";
  private static final String MULTI_WORD_NAME = "Cutaneous Melanoma";
  private static final String UNKNOWN_CODE = "C9999999";
  private static final String EMPTY_TARGET = "";
  private static final Integer ANY_LEVEL = null;
  private static final int ONE_LEVEL = 1;
  private static final int TWO_LEVELS = 2;

  /** Deeper than the hierarchy below the target, so the same as no maxLevel. */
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

  /** The expected codes for each maxLevel, fetched once from the REST endpoints. */
  private static final Map<Integer, Set<String>> EXPECTED_CODES_BY_MAX_LEVEL = new HashMap<>();

  /** Every matching code in result order, fetched once, for the paging slices. */
  private static final List<String> ORDERED_CODES = new ArrayList<>();

  // Matching: target form x maxLevel; fromRecord 0, pageSize 1000, include minimal.

  /** The target code matches the target and every concept below it within maxLevel. */
  @DisplayName("HA-01 HasAncestor by code, maxLevel omitted")
  @Test
  public void testHasAncestorByCodeWithMaxLevelOmittedReturnsTargetAndConceptsBelow()
      throws Exception {
    assertExpectedContent(ANY_LEVEL, FIRST_RECORD, MINIMAL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /** The target code matches the target and every concept below it within maxLevel. */
  @DisplayName("HA-02 HasAncestor by code, maxLevel 1")
  @Test
  public void testHasAncestorByCodeWithMaxLevelOneReturnsTargetAndConceptsBelow() throws Exception {
    assertExpectedContent(ONE_LEVEL, FIRST_RECORD, MINIMAL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /** The target code matches the target and every concept below it within maxLevel. */
  @DisplayName("HA-03 HasAncestor by code, maxLevel 2")
  @Test
  public void testHasAncestorByCodeWithMaxLevelTwoReturnsTargetAndConceptsBelow() throws Exception {
    assertExpectedContent(TWO_LEVELS, FIRST_RECORD, MINIMAL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /** The target code matches the target and every concept below it within maxLevel. */
  @DisplayName("HA-04 HasAncestor by code, maxLevel 10")
  @Test
  public void testHasAncestorByCodeWithMaxLevelTenReturnsTargetAndConceptsBelow() throws Exception {
    assertExpectedContent(TEN_LEVELS, FIRST_RECORD, MINIMAL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /**
   * A one-word name matches every concept with that word in its name, so it finds more than the
   * code.
   */
  @DisplayName("HA-05 HasAncestor by one-word name, maxLevel omitted")
  @Test
  public void testHasAncestorByOneWordNameWithMaxLevelOmittedReturnsMoreThanCode()
      throws Exception {
    final List<String> codes =
        HierarchyBehaviorAssertions.fetchAllCodes(
            mvc, getHierarchyQuery(HAS_ANCESTOR, ONE_WORD_NAME, ANY_LEVEL));

    assertThat(codes).doesNotHaveDuplicates();
    assertThat(codes).containsAll(fetchExpectedCodes(ANY_LEVEL));
    assertThat(codes).hasSizeGreaterThan(fetchExpectedCodes(ANY_LEVEL).size());
  }

  /**
   * A one-word name matches every concept with that word in its name, so it finds more than the
   * code.
   */
  @DisplayName("HA-06 HasAncestor by one-word name, maxLevel 1")
  @Test
  public void testHasAncestorByOneWordNameWithMaxLevelOneReturnsMoreThanCode() throws Exception {
    final List<String> codes =
        HierarchyBehaviorAssertions.fetchAllCodes(
            mvc, getHierarchyQuery(HAS_ANCESTOR, ONE_WORD_NAME, ONE_LEVEL));

    assertThat(codes).doesNotHaveDuplicates();
    assertThat(codes).containsAll(fetchExpectedCodes(ONE_LEVEL));
    assertThat(codes).hasSizeGreaterThan(fetchExpectedCodes(ONE_LEVEL).size());
  }

  /**
   * A one-word name matches every concept with that word in its name, so it finds more than the
   * code.
   */
  @DisplayName("HA-07 HasAncestor by one-word name, maxLevel 2")
  @Test
  public void testHasAncestorByOneWordNameWithMaxLevelTwoReturnsMoreThanCode() throws Exception {
    final List<String> codes =
        HierarchyBehaviorAssertions.fetchAllCodes(
            mvc, getHierarchyQuery(HAS_ANCESTOR, ONE_WORD_NAME, TWO_LEVELS));

    assertThat(codes).doesNotHaveDuplicates();
    assertThat(codes).containsAll(fetchExpectedCodes(TWO_LEVELS));
    assertThat(codes).hasSizeGreaterThan(fetchExpectedCodes(TWO_LEVELS).size());
  }

  /**
   * A one-word name matches every concept with that word in its name, so it finds more than the
   * code.
   */
  @DisplayName("HA-08 HasAncestor by one-word name, maxLevel 10")
  @Test
  public void testHasAncestorByOneWordNameWithMaxLevelTenReturnsMoreThanCode() throws Exception {
    final List<String> codes =
        HierarchyBehaviorAssertions.fetchAllCodes(
            mvc, getHierarchyQuery(HAS_ANCESTOR, ONE_WORD_NAME, TEN_LEVELS));

    assertThat(codes).doesNotHaveDuplicates();
    assertThat(codes).containsAll(fetchExpectedCodes(TEN_LEVELS));
    assertThat(codes).hasSizeGreaterThan(fetchExpectedCodes(TEN_LEVELS).size());
  }

  /** A target with no children matches only itself. */
  @DisplayName("HA-09 HasAncestor childless target, maxLevel omitted")
  @Test
  public void testHasAncestorWithChildlessTargetAndMaxLevelOmittedReturnsOnlyTarget()
      throws Exception {
    final String edgeCode = fetchChildlessCode();

    final List<String> codes = fetchCodes(getHierarchyQuery(HAS_ANCESTOR, edgeCode, ANY_LEVEL));

    assertThat(codes).containsExactly(edgeCode);
  }

  /** A target with no children matches only itself. */
  @DisplayName("HA-10 HasAncestor childless target, maxLevel 1")
  @Test
  public void testHasAncestorWithChildlessTargetAndMaxLevelOneReturnsOnlyTarget() throws Exception {
    final String edgeCode = fetchChildlessCode();

    final List<String> codes = fetchCodes(getHierarchyQuery(HAS_ANCESTOR, edgeCode, ONE_LEVEL));

    assertThat(codes).containsExactly(edgeCode);
  }

  /**
   * A target given as a capitalized name (names match lowercase words) matches nothing, on the
   * maxLevel target-lookup path too.
   */
  @DisplayName(
      "HA-12 HasAncestor with a capitalized name (names match lowercase words), maxLevel 1")
  @Test
  public void testHasAncestorWithWrongCaseNameAndMaxLevelOneReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_ANCESTOR,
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
  @DisplayName("HA-14 HasAncestor with a lowercase code (codes match exactly), maxLevel 1")
  @Test
  public void testHasAncestorWithLowercaseCodeAndMaxLevelOneReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_ANCESTOR,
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
  @DisplayName("HA-16 HasAncestor with a multi-word name, maxLevel 1")
  @Test
  public void testHasAncestorWithMultiWordNameAndMaxLevelOneReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_ANCESTOR,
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
  @DisplayName("HA-18 HasAncestor with a code no concept has, maxLevel 1")
  @Test
  public void testHasAncestorWithUnknownCodeAndMaxLevelOneReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_ANCESTOR,
            UNKNOWN_CODE,
            ONE_LEVEL,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /** A target given as an empty target matches nothing, on the maxLevel target-lookup path too. */
  @DisplayName("HA-20 HasAncestor with an empty target, maxLevel 1")
  @Test
  public void testHasAncestorWithEmptyTargetAndMaxLevelOneReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_ANCESTOR,
            EMPTY_TARGET,
            ONE_LEVEL,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  // Paging: fromRecord x pageSize; code target, no maxLevel, include minimal.

  /** A target with no children matches only itself, at any maxLevel. */
  @DisplayName("HA-53 HasAncestor childless target, maxLevel 2")
  @Test
  public void testHasAncestorWithChildlessTargetAndMaxLevelTwoReturnsOnlyTarget() throws Exception {
    final String edgeCode = fetchChildlessCode();

    final List<String> codes = fetchCodes(getHierarchyQuery(HAS_ANCESTOR, edgeCode, TWO_LEVELS));

    assertThat(codes).containsExactly(edgeCode);
  }

  /** A target with no children matches only itself, at any maxLevel. */
  @DisplayName("HA-54 HasAncestor childless target, maxLevel 10")
  @Test
  public void testHasAncestorWithChildlessTargetAndMaxLevelTenReturnsOnlyTarget() throws Exception {
    final String edgeCode = fetchChildlessCode();

    final List<String> codes = fetchCodes(getHierarchyQuery(HAS_ANCESTOR, edgeCode, TEN_LEVELS));

    assertThat(codes).containsExactly(edgeCode);
  }

  /**
   * A target given as a capitalized name (names match lowercase words) matches nothing at maxLevel
   * 2.
   */
  @DisplayName(
      "HA-55 HasAncestor with a capitalized name (names match lowercase words), maxLevel 2")
  @Test
  public void testHasAncestorWithWrongCaseNameAndMaxLevelTwoReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_ANCESTOR,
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
      "HA-56 HasAncestor with a capitalized name (names match lowercase words), maxLevel 10")
  @Test
  public void testHasAncestorWithWrongCaseNameAndMaxLevelTenReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_ANCESTOR,
            WRONG_CASE_NAME,
            TEN_LEVELS,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /** A target given as a lowercase code (codes match exactly) matches nothing at maxLevel 2. */
  @DisplayName("HA-57 HasAncestor with a lowercase code (codes match exactly), maxLevel 2")
  @Test
  public void testHasAncestorWithLowercaseCodeAndMaxLevelTwoReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_ANCESTOR,
            LOWERCASE_CODE,
            TWO_LEVELS,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /** A target given as a lowercase code (codes match exactly) matches nothing at maxLevel 10. */
  @DisplayName("HA-58 HasAncestor with a lowercase code (codes match exactly), maxLevel 10")
  @Test
  public void testHasAncestorWithLowercaseCodeAndMaxLevelTenReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_ANCESTOR,
            LOWERCASE_CODE,
            TEN_LEVELS,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /** A target given as a multi-word name matches nothing at maxLevel 2. */
  @DisplayName("HA-59 HasAncestor with a multi-word name, maxLevel 2")
  @Test
  public void testHasAncestorWithMultiWordNameAndMaxLevelTwoReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_ANCESTOR,
            MULTI_WORD_NAME,
            TWO_LEVELS,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /** A target given as a multi-word name matches nothing at maxLevel 10. */
  @DisplayName("HA-60 HasAncestor with a multi-word name, maxLevel 10")
  @Test
  public void testHasAncestorWithMultiWordNameAndMaxLevelTenReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_ANCESTOR,
            MULTI_WORD_NAME,
            TEN_LEVELS,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /** A target given as a code no concept has matches nothing at maxLevel 2. */
  @DisplayName("HA-61 HasAncestor with a code no concept has, maxLevel 2")
  @Test
  public void testHasAncestorWithUnknownCodeAndMaxLevelTwoReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_ANCESTOR,
            UNKNOWN_CODE,
            TWO_LEVELS,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /** A target given as a code no concept has matches nothing at maxLevel 10. */
  @DisplayName("HA-62 HasAncestor with a code no concept has, maxLevel 10")
  @Test
  public void testHasAncestorWithUnknownCodeAndMaxLevelTenReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_ANCESTOR,
            UNKNOWN_CODE,
            TEN_LEVELS,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /** A target given as an empty target matches nothing at maxLevel 2. */
  @DisplayName("HA-63 HasAncestor with an empty target, maxLevel 2")
  @Test
  public void testHasAncestorWithEmptyTargetAndMaxLevelTwoReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_ANCESTOR,
            EMPTY_TARGET,
            TWO_LEVELS,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /** A target given as an empty target matches nothing at maxLevel 10. */
  @DisplayName("HA-64 HasAncestor with an empty target, maxLevel 10")
  @Test
  public void testHasAncestorWithEmptyTargetAndMaxLevelTenReturnsEmptyPage() throws Exception {
    final JsonNode response =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_ANCESTOR,
            EMPTY_TARGET,
            TEN_LEVELS,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            LARGE_PAGE_SIZE);

    HierarchyBehaviorAssertions.assertEmptyPage(response);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HA-21 HasAncestor fromRecord zero, pageSize 1")
  @Test
  public void testHasAncestorFromRecordZeroPageSizeOneReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(FIRST_RECORD, ONE_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HA-22 HasAncestor fromRecord zero, pageSize 5")
  @Test
  public void testHasAncestorFromRecordZeroPageSizeFiveReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(FIRST_RECORD, FIVE_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HA-23 HasAncestor fromRecord zero, pageSize 10")
  @Test
  public void testHasAncestorFromRecordZeroPageSizeTenReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(FIRST_RECORD, TEN_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HA-24 HasAncestor fromRecord zero, pageSize 1000")
  @Test
  public void testHasAncestorFromRecordZeroPageSizeOneThousandReturnsExpectedSlice()
      throws Exception {
    assertExpectedSlice(FIRST_RECORD, LARGE_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HA-25 HasAncestor fromRecord one, pageSize 1")
  @Test
  public void testHasAncestorFromRecordOnePageSizeOneReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(SECOND_RECORD, ONE_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HA-26 HasAncestor fromRecord one, pageSize 5")
  @Test
  public void testHasAncestorFromRecordOnePageSizeFiveReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(SECOND_RECORD, FIVE_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HA-27 HasAncestor fromRecord one, pageSize 10")
  @Test
  public void testHasAncestorFromRecordOnePageSizeTenReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(SECOND_RECORD, TEN_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HA-28 HasAncestor fromRecord one, pageSize 1000")
  @Test
  public void testHasAncestorFromRecordOnePageSizeOneThousandReturnsExpectedSlice()
      throws Exception {
    assertExpectedSlice(SECOND_RECORD, LARGE_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HA-29 HasAncestor fromRecord five, pageSize 1")
  @Test
  public void testHasAncestorFromRecordFivePageSizeOneReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(SIXTH_RECORD, ONE_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HA-30 HasAncestor fromRecord five, pageSize 5")
  @Test
  public void testHasAncestorFromRecordFivePageSizeFiveReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(SIXTH_RECORD, FIVE_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HA-31 HasAncestor fromRecord five, pageSize 10")
  @Test
  public void testHasAncestorFromRecordFivePageSizeTenReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(SIXTH_RECORD, TEN_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HA-32 HasAncestor fromRecord five, pageSize 1000")
  @Test
  public void testHasAncestorFromRecordFivePageSizeOneThousandReturnsExpectedSlice()
      throws Exception {
    assertExpectedSlice(SIXTH_RECORD, LARGE_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HA-33 HasAncestor fromRecord last, pageSize 1")
  @Test
  public void testHasAncestorFromRecordLastPageSizeOneReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(fetchLastRecord(), ONE_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HA-34 HasAncestor fromRecord last, pageSize 5")
  @Test
  public void testHasAncestorFromRecordLastPageSizeFiveReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(fetchLastRecord(), FIVE_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HA-35 HasAncestor fromRecord last, pageSize 10")
  @Test
  public void testHasAncestorFromRecordLastPageSizeTenReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(fetchLastRecord(), TEN_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HA-36 HasAncestor fromRecord last, pageSize 1000")
  @Test
  public void testHasAncestorFromRecordLastPageSizeOneThousandReturnsExpectedSlice()
      throws Exception {
    assertExpectedSlice(fetchLastRecord(), LARGE_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HA-37 HasAncestor fromRecord total, pageSize 1")
  @Test
  public void testHasAncestorFromRecordTotalPageSizeOneReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(fetchTotal(), ONE_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HA-38 HasAncestor fromRecord total, pageSize 5")
  @Test
  public void testHasAncestorFromRecordTotalPageSizeFiveReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(fetchTotal(), FIVE_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HA-39 HasAncestor fromRecord total, pageSize 10")
  @Test
  public void testHasAncestorFromRecordTotalPageSizeTenReturnsExpectedSlice() throws Exception {
    assertExpectedSlice(fetchTotal(), TEN_CONCEPT_PAGE_SIZE);
  }

  /** The page is the matching slice of the full ordered result list. */
  @DisplayName("HA-40 HasAncestor fromRecord total, pageSize 1000")
  @Test
  public void testHasAncestorFromRecordTotalPageSizeOneThousandReturnsExpectedSlice()
      throws Exception {
    assertExpectedSlice(fetchTotal(), LARGE_PAGE_SIZE);
  }

  // Include: include x maxLevel {omitted, 1}; code target, fromRecord 0, pageSize 1000.

  /** Every matching concept has the minimal projection and its hierarchy fields. */
  @DisplayName("HA-41 HasAncestor include minimal, maxLevel omitted")
  @Test
  public void testHasAncestorWithMaxLevelOmittedIncludeMinimalReturnsExpectedContent()
      throws Exception {
    assertExpectedContent(ANY_LEVEL, FIRST_RECORD, MINIMAL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /** Every matching concept has the summary projection and its hierarchy fields. */
  @DisplayName("HA-42 HasAncestor include summary, maxLevel omitted")
  @Test
  public void testHasAncestorWithMaxLevelOmittedIncludeSummaryReturnsExpectedContent()
      throws Exception {
    assertExpectedContent(ANY_LEVEL, FIRST_RECORD, SUMMARY_INCLUDE, LARGE_PAGE_SIZE);
  }

  /** Every matching concept has the full projection and its hierarchy fields. */
  @DisplayName("HA-43 HasAncestor include full, maxLevel omitted")
  @Test
  public void testHasAncestorWithMaxLevelOmittedIncludeFullReturnsExpectedContent()
      throws Exception {
    assertExpectedContent(ANY_LEVEL, FIRST_RECORD, FULL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /** Every matching concept has the * projection and its hierarchy fields. */
  @DisplayName("HA-44 HasAncestor include *, maxLevel omitted")
  @Test
  public void testHasAncestorWithMaxLevelOmittedIncludeAllReturnsExpectedContent()
      throws Exception {
    assertExpectedContent(ANY_LEVEL, FIRST_RECORD, ALL_FIELDS_INCLUDE, LARGE_PAGE_SIZE);
  }

  /** Every matching concept has the minimal projection and its hierarchy fields. */
  @DisplayName("HA-45 HasAncestor include minimal, maxLevel 1")
  @Test
  public void testHasAncestorWithMaxLevelOneIncludeMinimalReturnsExpectedContent()
      throws Exception {
    assertExpectedContent(ONE_LEVEL, FIRST_RECORD, MINIMAL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /** Every matching concept has the summary projection and its hierarchy fields. */
  @DisplayName("HA-46 HasAncestor include summary, maxLevel 1")
  @Test
  public void testHasAncestorWithMaxLevelOneIncludeSummaryReturnsExpectedContent()
      throws Exception {
    assertExpectedContent(ONE_LEVEL, FIRST_RECORD, SUMMARY_INCLUDE, LARGE_PAGE_SIZE);
  }

  /** Every matching concept has the full projection and its hierarchy fields. */
  @DisplayName("HA-47 HasAncestor include full, maxLevel 1")
  @Test
  public void testHasAncestorWithMaxLevelOneIncludeFullReturnsExpectedContent() throws Exception {
    assertExpectedContent(ONE_LEVEL, FIRST_RECORD, FULL_INCLUDE, LARGE_PAGE_SIZE);
  }

  /** Every matching concept has the * projection and its hierarchy fields. */
  @DisplayName("HA-48 HasAncestor include *, maxLevel 1")
  @Test
  public void testHasAncestorWithMaxLevelOneIncludeAllReturnsExpectedContent() throws Exception {
    assertExpectedContent(ONE_LEVEL, FIRST_RECORD, ALL_FIELDS_INCLUDE, LARGE_PAGE_SIZE);
  }

  // Composition: leaving the target out.

  /**
   * Checks one HasAncestor page against the concepts below the target within maxLevel.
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
        HAS_ANCESTOR,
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
            mvc, HAS_ANCESTOR, TARGET, ANY_LEVEL, fromRecord, MINIMAL_INCLUDE, pageSize);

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
   * Returns the target and the concepts below it within maxLevel, fetched once per maxLevel.
   *
   * @param maxLevel the maximum distance, or null for any distance
   * @return the expected codes
   * @throws Exception the exception
   */
  private Set<String> fetchExpectedCodes(final Integer maxLevel) throws Exception {
    final boolean isFetched = EXPECTED_CODES_BY_MAX_LEVEL.containsKey(maxLevel);
    if (!isFetched) {
      EXPECTED_CODES_BY_MAX_LEVEL.put(maxLevel, fetchCodesBelow(TARGET, maxLevel));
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
              mvc, getHierarchyQuery(HAS_ANCESTOR, TARGET, ANY_LEVEL)));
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
   * Returns the code of a concept below the target that has no children.
   *
   * @return the code
   * @throws Exception the exception
   */
  private String fetchChildlessCode() throws Exception {
    for (final String code : new TreeSet<>(fetchExpectedCodes(ANY_LEVEL))) {
      final boolean hasNoRelatives = fetchChildCodes(code).isEmpty();
      if (hasNoRelatives) {
        return code;
      }
    }
    throw new AssertionError("Expected a concept with no children below " + TARGET);
  }
}
