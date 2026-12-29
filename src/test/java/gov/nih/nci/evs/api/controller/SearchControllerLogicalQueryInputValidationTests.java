package gov.nih.nci.evs.api.controller;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import gov.nih.nci.evs.api.query.And;
import gov.nih.nci.evs.api.query.EvsQuery;
import gov.nih.nci.evs.api.query.Exact;
import gov.nih.nci.evs.api.query.HasAssociation;
import gov.nih.nci.evs.api.query.HasInverseAssociation;
import gov.nih.nci.evs.api.query.HasInverseRole;
import gov.nih.nci.evs.api.query.HasProperty;
import gov.nih.nci.evs.api.query.HasRole;
import gov.nih.nci.evs.api.query.Not;
import gov.nih.nci.evs.api.query.Or;
import gov.nih.nci.evs.api.query.PropertyQualifier;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;

/** Reject canonical invalid values; equivalent omitted/null JSON is owned by mapper tests. */
class SearchControllerLogicalQueryInputValidationTests
    extends AbstractSearchControllerQueryNodeTests {
  private static Stream<Arguments> getRequiredChildInputs() {
    return union(
        cross(
            List.of(NCIT),
            List.of(
                "{\"type\":\"And\",\"children\":null}",
                "{\"type\":\"Or\",\"children\":null}",
                "{\"type\":\"And\",\"children\":[null]}",
                "{\"type\":\"Or\",\"children\":[null]}"),
            List.of("children")),
        cross(List.of(NCIT), List.of("{\"type\":\"Not\",\"child\":null}"), List.of("child")));
  }

  @ParameterizedTest
  @MethodSource("getRequiredChildInputs")
  void testNullChildReturnsBadRequestNamingRequiredField(
      final String terminology, final String json, final String field) {
    verifyBadRequest(terminology, json, field, "must not be null");
  }

  private static Stream<Arguments> getUnknownSelectorInputs() {
    final EvsQuery hasUnknownRole = new HasRole("__EVS_UNKNOWN_ROLE__");
    final EvsQuery hasBreastCode = new Exact("C12971");

    return union(
        cross(
            List.of(NCIT),
            List.of(
                new And(List.of(hasUnknownRole, hasBreastCode)),
                new And(List.of(hasBreastCode, hasUnknownRole)),
                new Or(List.of(hasUnknownRole, hasBreastCode)),
                new Or(List.of(hasBreastCode, hasUnknownRole)),
                new Not(hasUnknownRole),
                getMixedQuery(hasUnknownRole),
                getMixedQuery(new HasInverseRole("__EVS_UNKNOWN_ROLE__"))),
            List.of("role"),
            List.of("__EVS_UNKNOWN_ROLE__")),
        cross(
            List.of(NCIT),
            List.of(
                getMixedQuery(new HasAssociation("__EVS_UNKNOWN_ASSOCIATION__")),
                getMixedQuery(new HasInverseAssociation("__EVS_UNKNOWN_ASSOCIATION__"))),
            List.of("association"),
            List.of("__EVS_UNKNOWN_ASSOCIATION__")),
        cross(
            List.of(NCIT),
            List.of(getMixedQuery(new HasProperty("__EVS_UNKNOWN_PROPERTY__"))),
            List.of("property"),
            List.of("__EVS_UNKNOWN_PROPERTY__")),
        cross(
            List.of(NCIT),
            List.of(
                getMixedQuery(
                    new HasProperty(
                        "P211", new PropertyQualifier("__EVS_UNKNOWN_QUALIFIER__", "TAS")))),
            List.of("qualifier"),
            List.of("__EVS_UNKNOWN_QUALIFIER__")));
  }

  @ParameterizedTest
  @MethodSource("getUnknownSelectorInputs")
  void testNestedUnknownSelectorReturnsBadRequest(
      final String terminology, final EvsQuery query, final String field, final String selector)
      throws Exception {
    verifyBadRequest(
        terminology,
        ThreadLocalMapper.get().writeValueAsString(query),
        field,
        selector,
        "ncit 25.12e");
  }

  @Test
  void testNestedMissingTermReturnsBadRequestNamingCompletePath() {
    final String json =
        "{\"type\":\"And\",\"children\":[{\"type\":\"Or\",\"children\":[{\"type\":\"Not\",\"child\":{\"type\":\"Exact\",\"term\":null}}]}]}";
    verifyBadRequest(NCIT, json, "children[0].children[0].child.term", "must not be null");
  }

  @Test
  void testMalformedChildReturnsBadRequestFromJsonBinding() throws Exception {
    postNodeQuery(
            NCIT,
            ThreadLocalMapper.get().readTree("{\"type\":\"And\",\"children\":{}}"),
            "minimal",
            0,
            10)
        .andExpect(status().isBadRequest())
        .andExpect(
            result ->
                assertThat(result.getResolvedException())
                    .isInstanceOf(HttpMessageNotReadableException.class));
  }

  private static Stream<Arguments> getExcessiveDepthInputs() {
    final EvsQuery hasUnknownRoleAtMaxDepth = getRoleAtMaxDepth();
    final EvsQuery hasBreastCode = new Exact("C12971");

    return cross(
        List.of(NCIT),
        List.of(
            new And(List.of(hasUnknownRoleAtMaxDepth, hasBreastCode)),
            new And(List.of(hasBreastCode, hasUnknownRoleAtMaxDepth)),
            new Or(List.of(hasUnknownRoleAtMaxDepth, hasBreastCode)),
            new Or(List.of(hasBreastCode, hasUnknownRoleAtMaxDepth)),
            new Not(hasUnknownRoleAtMaxDepth)));
  }

  @ParameterizedTest
  @MethodSource("getExcessiveDepthInputs")
  void testExcessiveDepthReturnsBadRequestBeforeUnknownSelectorValidation(
      final String terminology, final EvsQuery query) throws Exception {
    final var response =
        exchangeQuery(terminology, ThreadLocalMapper.get().writeValueAsString(query), 0, 10);
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(getErrorMessage(response))
        .contains("at most " + EvsQuery.MAX_QUERY_DEPTH)
        .doesNotContain("isn't a role");
  }

  private void verifyBadRequest(
      final String terminology, final String json, final String... messageFragments) {
    final var response = exchangeQuery(terminology, json, 0, 10);
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(getErrorMessage(response)).contains(messageFragments);
  }

  private static EvsQuery getMixedQuery(final EvsQuery child) {
    return new And(
        List.of(new Exact("C12971"), new Or(List.of(new Exact("C12971"), new Not(child)))));
  }

  private static EvsQuery getRoleAtMaxDepth() {
    EvsQuery query = new HasRole("__EVS_UNKNOWN_ROLE__");
    for (int depth = 1; depth < EvsQuery.MAX_QUERY_DEPTH; depth++) {
      query = new Not(query);
    }

    return query;
  }
}
