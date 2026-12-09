package gov.nih.nci.evs.api.controller;

import static gov.nih.nci.evs.api.controller.HierarchyBehaviorAssertions.HAS_ANCESTOR;
import static gov.nih.nci.evs.api.controller.HierarchyBehaviorAssertions.HAS_DESCENDANT;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests that omitted HasAncestor and HasDescendant paging and include parameters have their
 * documented defaults (rows 49-51 of each node in the behavior test matrix).
 */
public class SearchControllerHierarchyDefaultBehaviorTests
    extends AbstractSearchControllerQueryTests {

  private static final Integer ANY_LEVEL = null;
  private static final int FIRST_RECORD = 0;
  private static final int DEFAULT_PAGE_SIZE = 10;
  private static final String MINIMAL_INCLUDE = "minimal";
  private static final String TIME_TAKEN_FIELD = "timeTaken";

  /** An omitted fromRecord gives the same response as fromRecord=0. */
  @DisplayName("HA-49 HasAncestor omitted fromRecord")
  @Test
  public void testHasAncestorWithOmittedFromRecordReturnsSameContentAsExplicitZero()
      throws Exception {
    final JsonNode omittedResponse =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc, HAS_ANCESTOR, MELANOMA, ANY_LEVEL, null, MINIMAL_INCLUDE, DEFAULT_PAGE_SIZE);
    final JsonNode explicitResponse =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_ANCESTOR,
            MELANOMA,
            ANY_LEVEL,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            DEFAULT_PAGE_SIZE);

    assertSameContentExceptTimeTaken(omittedResponse, explicitResponse);
  }

  /** An omitted pageSize gives the same response as pageSize=10. */
  @DisplayName("HA-50 HasAncestor omitted pageSize")
  @Test
  public void testHasAncestorWithOmittedPageSizeReturnsSameContentAsExplicitTen() throws Exception {
    final JsonNode omittedResponse =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc, HAS_ANCESTOR, MELANOMA, ANY_LEVEL, FIRST_RECORD, MINIMAL_INCLUDE, null);
    final JsonNode explicitResponse =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_ANCESTOR,
            MELANOMA,
            ANY_LEVEL,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            DEFAULT_PAGE_SIZE);

    assertSameContentExceptTimeTaken(omittedResponse, explicitResponse);
  }

  /** An omitted include gives the same response as include=minimal. */
  @DisplayName("HA-51 HasAncestor omitted include")
  @Test
  public void testHasAncestorWithOmittedIncludeReturnsSameContentAsExplicitMinimal()
      throws Exception {
    final JsonNode omittedResponse =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc, HAS_ANCESTOR, MELANOMA, ANY_LEVEL, FIRST_RECORD, null, DEFAULT_PAGE_SIZE);
    final JsonNode explicitResponse =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_ANCESTOR,
            MELANOMA,
            ANY_LEVEL,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            DEFAULT_PAGE_SIZE);

    assertSameContentExceptTimeTaken(omittedResponse, explicitResponse);
  }

  /** An omitted fromRecord gives the same response as fromRecord=0. */
  @DisplayName("HD-49 HasDescendant omitted fromRecord")
  @Test
  public void testHasDescendantWithOmittedFromRecordReturnsSameContentAsExplicitZero()
      throws Exception {
    final JsonNode omittedResponse =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_DESCENDANT,
            BREAST_CARCINOMA,
            ANY_LEVEL,
            null,
            MINIMAL_INCLUDE,
            DEFAULT_PAGE_SIZE);
    final JsonNode explicitResponse =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_DESCENDANT,
            BREAST_CARCINOMA,
            ANY_LEVEL,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            DEFAULT_PAGE_SIZE);

    assertSameContentExceptTimeTaken(omittedResponse, explicitResponse);
  }

  /** An omitted pageSize gives the same response as pageSize=10. */
  @DisplayName("HD-50 HasDescendant omitted pageSize")
  @Test
  public void testHasDescendantWithOmittedPageSizeReturnsSameContentAsExplicitTen()
      throws Exception {
    final JsonNode omittedResponse =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc, HAS_DESCENDANT, BREAST_CARCINOMA, ANY_LEVEL, FIRST_RECORD, MINIMAL_INCLUDE, null);
    final JsonNode explicitResponse =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_DESCENDANT,
            BREAST_CARCINOMA,
            ANY_LEVEL,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            DEFAULT_PAGE_SIZE);

    assertSameContentExceptTimeTaken(omittedResponse, explicitResponse);
  }

  /** An omitted include gives the same response as include=minimal. */
  @DisplayName("HD-51 HasDescendant omitted include")
  @Test
  public void testHasDescendantWithOmittedIncludeReturnsSameContentAsExplicitMinimal()
      throws Exception {
    final JsonNode omittedResponse =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_DESCENDANT,
            BREAST_CARCINOMA,
            ANY_LEVEL,
            FIRST_RECORD,
            null,
            DEFAULT_PAGE_SIZE);
    final JsonNode explicitResponse =
        HierarchyBehaviorAssertions.fetchResponse(
            mvc,
            HAS_DESCENDANT,
            BREAST_CARCINOMA,
            ANY_LEVEL,
            FIRST_RECORD,
            MINIMAL_INCLUDE,
            DEFAULT_PAGE_SIZE);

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
}
