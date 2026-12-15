package gov.nih.nci.evs.api.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.node.ObjectNode;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Validates HasAssociation inputs under actual unrestricted NCIt and genuine licensed MedDRA
 * access.
 */
abstract class AbstractHasAssociationInputValidationTests
    extends AbstractSearchControllerQueryNodeTests {

  private static final String UNKNOWN_ASSOCIATION = "__EVS_UNKNOWN_ASSOCIATION__";
  private static final String UNKNOWN_TARGET = "__EVS_UNKNOWN_TARGET__";

  protected abstract String getAssociationCode();

  protected abstract String getTargetCode();

  protected abstract String getTargetWord();

  protected abstract List<String> getAssociationSelectors();

  protected abstract List<String> getInvalidAssociationSelectors();

  @ParameterizedTest(name = "{index}: {0}")
  @MethodSource("getInvalidAssociationCases")
  void testHasAssociationWithInvalidAssociationWithoutTargetReturnsBadRequest(
      final String description, final String association) throws Exception {
    assertRejectedAssociation(getHasAssociationQuery(association));
  }

  @ParameterizedTest(name = "{index}: {0}")
  @MethodSource("getSuppliedTargetCases")
  void testHasAssociationWithUnknownAssociationAndSuppliedTargetReturnsBadRequest(
      final String description, final String target) throws Exception {
    assertRejectedAssociation(getHasAssociationQuery(UNKNOWN_ASSOCIATION).put("target", target));
  }

  protected Stream<Arguments> getInvalidAssociationCases() {
    return getInvalidAssociationSelectors().stream()
        .map(selector -> Arguments.of(selector, selector));
  }

  protected Stream<Arguments> getSuppliedTargetCases() {
    return Stream.of(
        Arguments.of("explicit null target", (String) null),
        Arguments.of("existing target", getTargetCode()),
        Arguments.of("nonexistent target", UNKNOWN_TARGET));
  }

  @ParameterizedTest(name = "{index}: association={0}")
  @MethodSource("getDeclaredAssociationSelectors")
  void testHasAssociationWithDeclaredAssociationReturnsOk(final String association)
      throws Exception {
    assertAcceptedQuery(getHasAssociationQuery(association).put("target", getTargetCode()));
  }

  protected Stream<String> getDeclaredAssociationSelectors() {
    return getAssociationSelectors().stream();
  }

  @Test
  void testHasAssociationWithoutAssociationReturnsBadRequest() throws Exception {
    final ObjectNode query = getHasAssociationQueryWithTarget(getTargetCode());
    query.remove("association");

    assertRejectedAssociation(query);
  }

  @Test
  void testHasAssociationWithNullAssociationReturnsBadRequest() throws Exception {
    assertRejectedAssociation(getHasAssociationQuery(null).put("target", getTargetCode()));
  }

  @Test
  void testHasAssociationWithEmptyAssociationReturnsBadRequest() throws Exception {
    assertRejectedAssociation(getHasAssociationQuery("").put("target", getTargetCode()));
  }

  @Test
  void testHasAssociationWithWhitespaceAssociationReturnsBadRequest() throws Exception {
    assertRejectedAssociation(getHasAssociationQuery("   ").put("target", getTargetCode()));
  }

  @Test
  void testHasAssociationWithUnknownAssociationReturnsBadRequest() throws Exception {
    assertRejectedAssociation(
        getHasAssociationQuery("UNKNOWN_ASSOCIATION").put("target", getTargetCode()));
  }

  @Test
  void testHasAssociationWithRoleCodeReturnsBadRequest() throws Exception {
    assertRejectedAssociation(getHasAssociationQuery("R101").put("target", getTargetCode()));
  }

  @Test
  void testHasAssociationWithExistingTargetReturnsOk() throws Exception {
    assertAcceptedQuery(getHasAssociationQueryWithTarget(getTargetCode()));
  }

  @Test
  void testHasAssociationWithTargetNameWordReturnsOk() throws Exception {
    assertAcceptedQuery(getHasAssociationQueryWithTarget(getTargetWord()));
  }

  @Test
  void testHasAssociationWithoutTargetReturnsOk() throws Exception {
    assertAcceptedQuery(getHasAssociationQuery(getAssociationCode()));
  }

  @Test
  void testHasAssociationWithNullTargetReturnsOk() throws Exception {
    assertAcceptedQuery(getHasAssociationQueryWithTarget(null));
  }

  @Test
  void testHasAssociationWithEmptyTargetReturnsOk() throws Exception {
    assertAcceptedQuery(getHasAssociationQueryWithTarget(""));
  }

  @Test
  void testHasAssociationWithNonexistentTargetReturnsOk() throws Exception {
    assertAcceptedQuery(getHasAssociationQueryWithTarget(UNKNOWN_TARGET));
  }

  @ParameterizedTest(name = "{index}: whitespace target={0}")
  @ValueSource(strings = {"   ", "\t", "\n", "\u2003"})
  void testHasAssociationWithWhitespaceTargetReturnsOk(final String target) throws Exception {
    assertAcceptedQuery(getHasAssociationQueryWithTarget(target));
  }

  private void assertRejectedAssociation(final ObjectNode query) throws Exception {
    final ResultActions response =
        postHasAssociationQuery(query).andExpect(status().isBadRequest());
    if (!getHasNonblankAssociation(query)) {
      return;
    }

    response.andExpect(status().reason(containsString("isn't an association of")));
  }

  private boolean getHasNonblankAssociation(final ObjectNode query) {
    return query.path("association").isTextual() && !query.path("association").asText().isBlank();
  }

  private void assertAcceptedQuery(final ObjectNode query) throws Exception {
    postHasAssociationQuery(query).andExpect(status().isOk());
  }

  private ResultActions postHasAssociationQuery(final ObjectNode query) throws Exception {
    return postNodeQuery(query, "minimal", 0, 10);
  }

  private ObjectNode getHasAssociationQueryWithTarget(final String target) {
    return getHasAssociationQuery(getAssociationCode()).put("target", target);
  }

  private ObjectNode getHasAssociationQuery(final String association) {
    return ThreadLocalMapper.get()
        .createObjectNode()
        .put("type", "HasAssociation")
        .put("association", association);
  }
}
