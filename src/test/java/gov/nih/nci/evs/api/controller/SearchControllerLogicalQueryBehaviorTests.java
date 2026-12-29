package gov.nih.nci.evs.api.controller;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import gov.nih.nci.evs.api.model.IncludeParam;
import gov.nih.nci.evs.api.query.And;
import gov.nih.nci.evs.api.query.EvsQuery;
import gov.nih.nci.evs.api.query.Exact;
import gov.nih.nci.evs.api.query.HasAncestor;
import gov.nih.nci.evs.api.query.HasRole;
import gov.nih.nci.evs.api.query.Not;
import gov.nih.nci.evs.api.query.Or;
import gov.nih.nci.evs.api.query.QueryTestTerminologies;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.opensearch.data.core.OpenSearchOperations;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.SearchHit;

/** All eight truth assignments are witnessed by distinct, fixed NCIt concept codes. */
class SearchControllerLogicalQueryBehaviorTests extends AbstractSearchControllerQueryNodeTests {
  // Code identity is the oracle; the leaf tests own names, whitespace, and selector variations.
  // A/B/C membership: 111, 110, 101, 100, 011, 010, 001, 000 respectively.
  private static final List<String> UNIVERSE =
      List.of("C12470", "C12971", "C3224", "C4872", "C12851", "C33048", "C47855", "C47856");
  private static final EvsQuery SCOPE = getCodes(UNIVERSE.toArray(String[]::new));
  private static final EvsQuery A = getCodes("C12470", "C12971", "C3224", "C4872");
  private static final EvsQuery B = getCodes("C12470", "C12971", "C12851", "C33048");
  private static final EvsQuery C = getCodes("C12470", "C3224", "C12851", "C47855");
  private static final List<String> A_CODES = List.of("C12470", "C12971", "C3224", "C4872");

  private record QueryCase(String name, EvsQuery query) {
    @Override
    public String toString() {
      return name;
    }
  }

  private static Stream<Arguments> getOperatorInputs() {
    return union(
        cross(
            List.of(NCIT),
            List.of(
                new QueryCase("singleton And", getAnd(A)), new QueryCase("singleton Or", getOr(A))),
            List.of(A_CODES)),
        cross(
            List.of(NCIT),
            List.of(new QueryCase("complement", getNot(A))),
            List.of(List.of("C12851", "C33048", "C47855", "C47856"))),
        cross(
            List.of(NCIT),
            List.of(
                new QueryCase("mixed alternatives and exclusion", getAnd(getOr(A, B), getNot(C)))),
            List.of(List.of("C12971", "C4872", "C33048"))),
        cross(
            List.of(NCIT),
            List.of(
                new QueryCase(
                    "negation includes concepts missing the role",
                    getNot(new HasRole("R101", "C12971")))),
            List.of(List.of("C12470", "C12971", "C3224", "C12851", "C33048", "C47855", "C47856"))));
  }

  @ParameterizedTest(name = "{index}: {0}; {1}")
  @MethodSource("getOperatorInputs")
  void testOperatorsReturnExpectedCompleteSet(
      final String terminology, final QueryCase input, final List<String> expected)
      throws Exception {
    verifyMatches(terminology, input.query(), expected);
  }

  private static Stream<Arguments> getHierarchyForwardingInputs() {
    final EvsQuery hasBreastAncestor = new HasAncestor("C12971", 1);

    return union(
        cross(
            List.of(NCIT),
            List.of(
                new QueryCase("hierarchy in first And child", getAnd(hasBreastAncestor, getAnd())),
                new QueryCase("hierarchy in last And child", getAnd(getAnd(), hasBreastAncestor)),
                new QueryCase("hierarchy in first Or child", getOr(hasBreastAncestor, getOr())),
                new QueryCase("hierarchy in last Or child", getOr(getOr(), hasBreastAncestor))),
            List.of(List.of("C12971", "C12851", "C33048", "C47855", "C47856"))),
        cross(
            List.of(NCIT),
            List.of(
                new QueryCase("hierarchy in Not", getNot(hasBreastAncestor)),
                new QueryCase(
                    "hierarchy in mixed nesting",
                    getAnd(getAnd(), getOr(getOr(), getNot(hasBreastAncestor))))),
            List.of(List.of("C12470", "C3224", "C4872"))));
  }

  @ParameterizedTest(name = "{index}: {0}; {1}")
  @MethodSource("getHierarchyForwardingInputs")
  void testNestedHierarchyReturnsExpectedCompleteSet(
      final String terminology, final QueryCase input, final List<String> expected)
      throws Exception {
    verifyMatches(terminology, input.query(), expected);
  }

  private static Stream<Arguments> getLawInputs() {
    return union(
        cross(
            List.of(NCIT),
            List.of(
                new QueryCase("A", A),
                new QueryCase("double negation", getNot(getNot(A))),
                new QueryCase("And idempotence", getAnd(A, A)),
                new QueryCase("Or idempotence", getOr(A, A)),
                new QueryCase("And absorption", getAnd(A, getOr(A, B))),
                new QueryCase("Or absorption", getOr(A, getAnd(A, B))),
                new QueryCase("And identity", getAnd(A, getAnd())),
                new QueryCase("Or identity", getOr(A, getOr()))),
            List.of(A_CODES)),
        cross(
            List.of(NCIT),
            List.of(
                new QueryCase("empty And is true", getAnd()),
                new QueryCase("Or complement", getOr(A, getNot(A))),
                new QueryCase("Or annihilation", getOr(A, getAnd())),
                new QueryCase("Not false is true", getNot(getOr()))),
            List.of(UNIVERSE)),
        cross(
            List.of(NCIT),
            List.of(
                new QueryCase("empty Or is false", getOr()),
                new QueryCase("And complement", getAnd(A, getNot(A))),
                new QueryCase("And annihilation", getAnd(A, getOr())),
                new QueryCase("Not true is false", getNot(getAnd()))),
            List.of(List.<String>of())),
        cross(
            List.of(NCIT),
            List.of(
                new QueryCase("And commutativity left", getAnd(A, B)),
                new QueryCase("And commutativity right", getAnd(B, A))),
            List.of(List.of("C12470", "C12971"))),
        cross(
            List.of(NCIT),
            List.of(
                new QueryCase("Or commutativity left", getOr(A, B)),
                new QueryCase("Or commutativity right", getOr(B, A))),
            List.of(List.of("C12470", "C12971", "C3224", "C4872", "C12851", "C33048"))),
        cross(
            List.of(NCIT),
            List.of(
                new QueryCase("And associativity left", getAnd(getAnd(A, B), C)),
                new QueryCase("And associativity right", getAnd(A, getAnd(B, C))),
                new QueryCase("three And children", getAnd(A, B, C))),
            List.of(List.of("C12470"))),
        cross(
            List.of(NCIT),
            List.of(
                new QueryCase("Or associativity left", getOr(getOr(A, B), C)),
                new QueryCase("Or associativity right", getOr(A, getOr(B, C))),
                new QueryCase("three Or children", getOr(A, B, C))),
            List.of(List.of("C12470", "C12971", "C3224", "C4872", "C12851", "C33048", "C47855"))),
        cross(
            List.of(NCIT),
            List.of(
                new QueryCase("De Morgan And left", getNot(getAnd(A, B))),
                new QueryCase("De Morgan And right", getOr(getNot(A), getNot(B)))),
            List.of(List.of("C3224", "C4872", "C12851", "C33048", "C47855", "C47856"))),
        cross(
            List.of(NCIT),
            List.of(
                new QueryCase("De Morgan Or left", getNot(getOr(A, B))),
                new QueryCase("De Morgan Or right", getAnd(getNot(A), getNot(B)))),
            List.of(List.of("C47855", "C47856"))),
        cross(
            List.of(NCIT),
            List.of(
                new QueryCase("And distributivity left", getAnd(A, getOr(B, C))),
                new QueryCase("And distributivity right", getOr(getAnd(A, B), getAnd(A, C)))),
            List.of(List.of("C12470", "C12971", "C3224"))),
        cross(
            List.of(NCIT),
            List.of(
                new QueryCase("Or distributivity left", getOr(A, getAnd(B, C))),
                new QueryCase("Or distributivity right", getAnd(getOr(A, B), getOr(A, C)))),
            List.of(List.of("C12470", "C12971", "C3224", "C4872", "C12851"))));
  }

  @ParameterizedTest(name = "{index}: {0}; {1}")
  @MethodSource("getLawInputs")
  void testLogicLawReturnsIndependentExpectedCompleteSet(
      final String terminology, final QueryCase input, final List<String> expected)
      throws Exception {
    verifyMatches(terminology, input.query(), expected);
  }

  @Autowired private OpenSearchOperations operations;

  @Test
  void testNotAddsNoScoreToOtherChildren() {
    final Map<String, Float> expected = fetchScores(getCodes("C12971", "C4872"));
    assertThat(expected).hasSize(2).allSatisfy((code, score) -> assertThat(score).isPositive());
    assertThat(fetchScores(getAnd(getCodes("C12971", "C4872"), getNot(getCodes("C3224")))))
        .isEqualTo(expected);
  }

  @Test
  void testNotAloneScoresEveryReturnedMatchZero() {
    assertThat(fetchScores(getNot(A)))
        .isNotEmpty()
        .allSatisfy((code, score) -> assertThat(score).isZero());
  }

  private Map<String, Float> fetchScores(final EvsQuery query) {
    return query
        .fetchConcepts(
            operations,
            List.of(QueryTestTerminologies.getTerminology("ncit", "25.12e", "concept_ncit_2512e")),
            PageRequest.of(0, 10),
            new IncludeParam("minimal"))
        .stream()
        .collect(Collectors.toMap(hit -> hit.getContent().getCode(), SearchHit::getScore));
  }

  private void verifyMatches(
      final String terminology, final EvsQuery query, final List<String> expected)
      throws Exception {
    final JsonNode result =
        fetchNodeQuery(
            terminology,
            ThreadLocalMapper.get().valueToTree(getAnd(SCOPE, query)),
            "minimal",
            0,
            10);
    final List<String> codes =
        StreamSupport.stream(result.path("concepts").spliterator(), false)
            .map(concept -> concept.path("code").asText())
            .toList();

    assertThat(result.path("total").asLong()).isEqualTo(expected.size());
    assertThat(codes).containsExactlyInAnyOrderElementsOf(expected);
  }

  private static EvsQuery getAnd(final EvsQuery... children) {
    return new And(List.of(children));
  }

  private static EvsQuery getOr(final EvsQuery... children) {
    return new Or(List.of(children));
  }

  private static EvsQuery getNot(final EvsQuery child) {
    return new Not(child);
  }

  private static EvsQuery getCodes(final String... codes) {
    return new Or(Arrays.stream(codes).map(code -> (EvsQuery) new Exact(code)).toList());
  }
}
