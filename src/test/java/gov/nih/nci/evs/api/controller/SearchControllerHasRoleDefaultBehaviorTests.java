package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

/** Tests that omitted HasRole paging and include parameters have their documented defaults. */
public class SearchControllerHasRoleDefaultBehaviorTests
    extends AbstractSearchControllerQueryTests {

  private static final int FIRST_RECORD = 0;
  private static final int DEFAULT_PAGE_SIZE = 10;
  private static final String MINIMAL_INCLUDE = "minimal";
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
}
