package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/** Association membership validation through logical query structures; no matching assertions. */
public class SearchControllerNestedAssociationValidationTests
    extends AbstractSearchControllerQueryTests {

  private static final String ASSOCIATION_CODE = "A7";
  private static final String ASSOCIATION_NAME = "Has_Target";
  private static final String UNKNOWN_ASSOCIATION = "UNKNOWN_ASSOCIATION";
  private static final String ROLE_CODE = "R101";
  private static final String EXACT_QUERY = "{\"type\":\"Exact\",\"term\":\"C12971\"}";

  @ParameterizedTest(name = "{0}")
  @MethodSource("getLogicalWrappers")
  public void testKnownAssociationCodeInsideLogicalNodeReturnsOk(
      final String nodeType, final UnaryOperator<String> wrap) throws Exception {
    postQuery(wrap.apply(getAssociationQuery(ASSOCIATION_CODE)), "1", "minimal")
        .andExpect(status().isOk());
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("getLogicalWrappers")
  public void testKnownAssociationNameInsideLogicalNodeReturnsOk(
      final String nodeType, final UnaryOperator<String> wrap) throws Exception {
    postQuery(wrap.apply(getAssociationQuery(ASSOCIATION_NAME)), "1", "minimal")
        .andExpect(status().isOk());
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("getLogicalWrappers")
  public void testUnknownAssociationInsideLogicalNodeReturnsBadRequestNamingAssociation(
      final String nodeType, final UnaryOperator<String> wrap) throws Exception {
    assertAssociationIsRejected(
        wrap.apply(getAssociationQuery(UNKNOWN_ASSOCIATION)), UNKNOWN_ASSOCIATION);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("getLogicalWrappers")
  public void testRoleCodeUsedAsAssociationInsideLogicalNodeReturnsBadRequest(
      final String nodeType, final UnaryOperator<String> wrap) throws Exception {
    assertAssociationIsRejected(wrap.apply(getAssociationQuery(ROLE_CODE)), ROLE_CODE);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("getMultiChildWrappers")
  public void testUnknownAssociationAfterKnownSiblingReturnsBadRequest(
      final String nodeType, final UnaryOperator<String> wrap) throws Exception {
    final String children =
        getAssociationQuery(ASSOCIATION_CODE) + "," + getAssociationQuery(UNKNOWN_ASSOCIATION);

    assertAssociationIsRejected(wrap.apply(children), UNKNOWN_ASSOCIATION);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("getMultiChildWrappers")
  public void testRepeatedKnownAssociationsInsideLogicalNodeReturnOk(
      final String nodeType, final UnaryOperator<String> wrap) throws Exception {
    final String association = getAssociationQuery(ASSOCIATION_CODE);

    postQuery(wrap.apply(association + "," + association), "1", "minimal")
        .andExpect(status().isOk());
  }

  @Test
  public void testKnownAssociationInMixedNestedLogicalNodesReturnsOk() throws Exception {
    postQuery(getMixedNestedQuery(ASSOCIATION_NAME), "1", "minimal").andExpect(status().isOk());
  }

  @Test
  public void testUnknownAssociationInMixedNestedLogicalNodesReturnsBadRequest() throws Exception {
    assertAssociationIsRejected(getMixedNestedQuery(UNKNOWN_ASSOCIATION), UNKNOWN_ASSOCIATION);
  }

  private void assertAssociationIsRejected(final String query, final String association)
      throws Exception {
    final ResponseEntity<String> response = exchangeQuery(query, 0, 1);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(getErrorMessage(response)).contains("association", association);
  }

  private static String getAssociationQuery(final String association) {
    return ThreadLocalMapper.get()
        .createObjectNode()
        .put("type", "HasAssociation")
        .put("association", association)
        .put("target", "C12971")
        .toString();
  }

  private static String getMixedNestedQuery(final String association) {
    return "{\"type\":\"And\",\"children\":["
        + EXACT_QUERY
        + ",{\"type\":\"Or\",\"children\":["
        + getAssociationQuery(ASSOCIATION_CODE)
        + ",{\"type\":\"Not\",\"child\":"
        + getAssociationQuery(association)
        + "}]}]}";
  }

  private static Stream<Arguments> getLogicalWrappers() {
    return Stream.concat(
        getMultiChildWrappers(),
        Stream.of(
            Arguments.of(
                "Not",
                (UnaryOperator<String>) query -> "{\"type\":\"Not\",\"child\":" + query + "}")));
  }

  private static Stream<Arguments> getMultiChildWrappers() {
    return Stream.of(
        Arguments.of(
            "And",
            (UnaryOperator<String>)
                children -> "{\"type\":\"And\",\"children\":[" + children + "]}"),
        Arguments.of(
            "Or",
            (UnaryOperator<String>)
                children -> "{\"type\":\"Or\",\"children\":[" + children + "]}"));
  }
}
