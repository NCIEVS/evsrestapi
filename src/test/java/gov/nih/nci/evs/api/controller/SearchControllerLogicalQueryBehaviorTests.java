package gov.nih.nci.evs.api.controller;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.query.And;
import gov.nih.nci.evs.api.query.Contains;
import gov.nih.nci.evs.api.query.EvsQuery;
import gov.nih.nci.evs.api.query.Exact;
import gov.nih.nci.evs.api.query.Fuzzy;
import gov.nih.nci.evs.api.query.HasAncestor;
import gov.nih.nci.evs.api.query.HasAssociation;
import gov.nih.nci.evs.api.query.HasDescendant;
import gov.nih.nci.evs.api.query.HasInverseAssociation;
import gov.nih.nci.evs.api.query.HasInverseRole;
import gov.nih.nci.evs.api.query.HasProperty;
import gov.nih.nci.evs.api.query.HasRole;
import gov.nih.nci.evs.api.query.HasSynonym;
import gov.nih.nci.evs.api.query.InSubset;
import gov.nih.nci.evs.api.query.Not;
import gov.nih.nci.evs.api.query.Or;
import gov.nih.nci.evs.api.query.QueryTestTerminologies;
import gov.nih.nci.evs.api.query.StartsWith;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.opensearch.data.client.orhlc.NativeSearchQueryBuilder;
import org.opensearch.data.core.OpenSearchOperations;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;

/** Compose source-reviewed leaf sets with Java set operations, independently of query execution. */
class SearchControllerLogicalQueryBehaviorTests extends AbstractSearchControllerQueryNodeTests {
  // Includes witnesses outside both operands, so complements are not limited to their union.
  // Complete leaf expectations within this universe are reviewed in logical-ncit.md.
  private static final Set<String> UNIVERSE =
      Set.of(
          "C105701", "C12470", "C12851", "C12971", "C1909", "C3224", "C33048", "C36873", "C3744",
          "C47855", "C47856", "C4872", "C49409");
  private static final EvsQuery SCOPE =
      new Or(UNIVERSE.stream().sorted().map(code -> (EvsQuery) new Exact(code)).toList());

  private record NodeCase(String name, EvsQuery query, Set<String> expectedCodes) {
    @Override
    public String toString() {
      return name;
    }
  }

  private record OperandPair(NodeCase left, NodeCase right) {}

  private enum BinaryOperator {
    AND {
      @Override
      NodeCase getCombinedCase(final OperandPair pair) {
        return getAnd(pair.left(), pair.right());
      }
    },
    OR {
      @Override
      NodeCase getCombinedCase(final OperandPair pair) {
        return getOr(pair.left(), pair.right());
      }
    };

    abstract NodeCase getCombinedCase(OperandPair pair);
  }

  private static final NodeCase HAS_ANCESTOR =
      new NodeCase(
          "HasAncestor(C13018)",
          new HasAncestor("C13018"),
          Set.of("C12470", "C12851", "C12971", "C33048", "C47855", "C47856"));
  private static final NodeCase HAS_ASSOCIATION =
      new NodeCase(
          "HasAssociation(A8,C61410)",
          new HasAssociation("A8", "C61410"),
          Set.of("C105701", "C12470", "C12971", "C1909", "C3224", "C3744"));
  private static final NodeCase STARTS_WITH =
      new NodeCase(
          "StartsWith(breast)",
          new StartsWith("breast"),
          Set.of("C12851", "C12971", "C3744", "C4872"));
  private static final NodeCase CONTAINS =
      new NodeCase(
          "Contains(breast)",
          new Contains("breast"),
          Set.of("C12851", "C12971", "C33048", "C3744", "C47855", "C47856", "C4872"));
  private static final NodeCase FUZZY =
      new NodeCase("Fuzzy(melanom)", new Fuzzy("melanom"), Set.of("C3224", "C36873"));
  private static final NodeCase HAS_PROPERTY =
      new NodeCase(
          "HasProperty(P211,DNA repair)", new HasProperty("P211", "DNA repair"), Set.of("C49409"));
  private static final NodeCase HAS_SYNONYM =
      new NodeCase("HasSynonym(Breast)", new HasSynonym("Breast"), Set.of("C12971"));
  private static final NodeCase IN_SUBSET =
      new NodeCase("InSubset(C81224)", new InSubset("C81224"), Set.of("C105701"));
  private static final NodeCase HAS_ROLE =
      new NodeCase("HasRole(R105,C36873)", new HasRole("R105", "C36873"), Set.of("C3224"));
  private static final NodeCase HAS_INVERSE_ROLE =
      new NodeCase(
          "HasInverseRole(R105,C3224)", new HasInverseRole("R105", "C3224"), Set.of("C36873"));
  private static final NodeCase HAS_INVERSE_ASSOCIATION =
      new NodeCase(
          "HasInverseAssociation(A32,C101132)",
          new HasInverseAssociation("A32", "C101132"),
          Set.of("C1909"));
  private static final NodeCase HAS_DESCENDANT =
      new NodeCase(
          "HasDescendant(C12851,1)", new HasDescendant("C12851", 1), Set.of("C12851", "C12971"));
  private static final NodeCase EXACT =
      new NodeCase("Exact(C12971)", new Exact("C12971"), Set.of("C12971"));
  private static final NodeCase NONMATCHING_EXACT =
      new NodeCase("Exact(nonmatching)", new Exact("__EVS_UNKNOWN_CONCEPT__"), Set.of());

  private static final List<NodeCase> VALID_NODES =
      List.of(
          HAS_ANCESTOR,
          HAS_ASSOCIATION,
          STARTS_WITH,
          CONTAINS,
          FUZZY,
          HAS_PROPERTY,
          HAS_SYNONYM,
          IN_SUBSET,
          HAS_ROLE,
          HAS_INVERSE_ROLE,
          HAS_INVERSE_ASSOCIATION,
          HAS_DESCENDANT,
          EXACT,
          NONMATCHING_EXACT);

  private static List<OperandPair> getOperandPairs() {
    return IntStream.range(0, VALID_NODES.size())
        .mapToObj(
            index ->
                new OperandPair(
                    VALID_NODES.get(index), VALID_NODES.get((index + 1) % VALID_NODES.size())))
        .toList();
  }

  private static Stream<Arguments> getBinaryInputs() {
    return cross(List.of(NCIT), List.of(BinaryOperator.AND, BinaryOperator.OR), getOperandPairs());
  }

  @ParameterizedTest(name = "{index}: {0}; {1}; {2}")
  @MethodSource("getBinaryInputs")
  void testBinaryOperatorReturnsDerivedExpectedSet(
      final String terminology, final BinaryOperator operator, final OperandPair pair)
      throws Exception {
    verifyMatches(terminology, operator.getCombinedCase(pair));
  }

  private static Stream<Arguments> getUnaryInputs() {
    return cross(List.of(NCIT), VALID_NODES);
  }

  @ParameterizedTest(name = "{index}: {0}; Not({1})")
  @MethodSource("getUnaryInputs")
  void testNotReturnsDerivedExpectedComplement(final String terminology, final NodeCase child)
      throws Exception {
    verifyMatches(terminology, getNot(child));
  }

  private static Stream<Arguments> getFocusedInputs() {
    return union(
        // Empty, singleton, and duplicate children: eight cases.
        cross(
            List.of(NCIT),
            List.of(
                getAnd(),
                getOr(),
                getNot(getAnd()),
                getNot(getOr()),
                getAnd(HAS_ANCESTOR),
                getOr(HAS_ANCESTOR),
                getAnd(HAS_ANCESTOR, HAS_ANCESTOR),
                getOr(HAS_ANCESTOR, HAS_ANCESTOR))),
        // Both sides of the two De Morgan laws: four cases.
        cross(
            List.of(NCIT),
            List.of(
                getNot(getAnd(HAS_ANCESTOR, HAS_ASSOCIATION)),
                    getOr(getNot(HAS_ANCESTOR), getNot(HAS_ASSOCIATION)),
                getNot(getOr(HAS_ANCESTOR, HAS_ASSOCIATION)),
                    getAnd(getNot(HAS_ANCESTOR), getNot(HAS_ASSOCIATION)))),
        // Two nesting orders and a flat three-child form for each operator: six cases.
        cross(
            List.of(NCIT),
            List.of(
                getAnd(getAnd(HAS_ANCESTOR, HAS_ASSOCIATION), STARTS_WITH),
                getAnd(HAS_ANCESTOR, getAnd(HAS_ASSOCIATION, STARTS_WITH)),
                getAnd(HAS_ANCESTOR, HAS_ASSOCIATION, STARTS_WITH),
                getOr(getOr(HAS_ANCESTOR, HAS_ASSOCIATION), STARTS_WITH),
                getOr(HAS_ANCESTOR, getOr(HAS_ASSOCIATION, STARTS_WITH)),
                getOr(HAS_ANCESTOR, HAS_ASSOCIATION, STARTS_WITH))),
        // Both sides of the two distributive laws: four cases.
        cross(
            List.of(NCIT),
            List.of(
                getAnd(HAS_ANCESTOR, getOr(HAS_ASSOCIATION, STARTS_WITH)),
                getOr(getAnd(HAS_ANCESTOR, HAS_ASSOCIATION), getAnd(HAS_ANCESTOR, STARTS_WITH)),
                getOr(HAS_ANCESTOR, getAnd(HAS_ASSOCIATION, STARTS_WITH)),
                getAnd(getOr(HAS_ANCESTOR, HAS_ASSOCIATION), getOr(HAS_ANCESTOR, STARTS_WITH)))),
        // Absorption, double negation, and complements: five cases.
        cross(
            List.of(NCIT),
            List.of(
                getAnd(HAS_ANCESTOR, getOr(HAS_ANCESTOR, HAS_ASSOCIATION)),
                getOr(HAS_ANCESTOR, getAnd(HAS_ANCESTOR, HAS_ASSOCIATION)),
                getNot(getNot(HAS_ANCESTOR)),
                getAnd(HAS_ANCESTOR, getNot(HAS_ANCESTOR)),
                getOr(HAS_ANCESTOR, getNot(HAS_ANCESTOR)))),
        // Identity and annihilation with empty operators: four cases.
        cross(
            List.of(NCIT),
            List.of(
                getAnd(HAS_ANCESTOR, getAnd()), getOr(HAS_ANCESTOR, getOr()),
                getAnd(HAS_ANCESTOR, getOr()), getOr(HAS_ANCESTOR, getAnd()))),
        cross(
            List.of(NCIT),
            List.of(getAnd(HAS_ROLE, getOr(HAS_ASSOCIATION, getNot(HAS_ANCESTOR))))));
  }

  @ParameterizedTest(name = "{index}: {0}; {1}")
  @MethodSource("getFocusedInputs")
  void testLogicalStructureReturnsDerivedExpectedSet(final String terminology, final NodeCase input)
      throws Exception {
    verifyMatches(terminology, input);
  }

  @Autowired private OpenSearchOperations operations;

  @Test
  void testNotAddsNoScoreToOtherChildren() {
    final Map<String, Float> expected = fetchScores(STARTS_WITH);
    assertThat(expected.keySet()).containsExactlyInAnyOrderElementsOf(STARTS_WITH.expectedCodes());
    expected.keySet().removeAll(HAS_ASSOCIATION.expectedCodes());
    assertThat(expected).hasSize(2).allSatisfy((code, score) -> assertThat(score).isPositive());
    assertThat(fetchScores(getAnd(STARTS_WITH, getNot(HAS_ASSOCIATION)))).isEqualTo(expected);
  }

  @Test
  void testNotAloneScoresEveryReturnedMatchZero() {
    assertThat(fetchScores(getNot(HAS_ASSOCIATION)))
        .hasSize(UNIVERSE.size() - HAS_ASSOCIATION.expectedCodes().size())
        .allSatisfy((code, score) -> assertThat(score).isZero());
  }

  private Map<String, Float> fetchScores(final NodeCase input) {
    final List<Terminology> terminologies =
        List.of(QueryTestTerminologies.getTerminology("ncit", "25.12e", "concept_ncit_2512e"));
    final var search =
        new NativeSearchQueryBuilder()
            .withQuery(input.query().fetchOpenSearchQuery(operations, terminologies))
            // Scope must not contribute relevance when checking negation's zero-score contract.
            .withFilter(SCOPE.fetchOpenSearchQuery(operations, terminologies))
            .withPageable(PageRequest.of(0, UNIVERSE.size()))
            .build();
    return operations
        .search(search, Concept.class, IndexCoordinates.of("concept_ncit_2512e"))
        .stream()
        .collect(Collectors.toMap(hit -> hit.getContent().getCode(), SearchHit::getScore));
  }

  private void verifyMatches(final String terminology, final NodeCase input) throws Exception {
    final JsonNode result =
        fetchNodeQuery(
            terminology,
            ThreadLocalMapper.get().valueToTree(new And(List.of(SCOPE, input.query()))),
            "minimal",
            0,
            UNIVERSE.size());
    final List<String> codes =
        StreamSupport.stream(result.path("concepts").spliterator(), false)
            .map(concept -> concept.path("code").asText())
            .toList();

    assertThat(result.path("total").isIntegralNumber()).isTrue();
    assertThat(result.path("total").asLong()).isEqualTo(input.expectedCodes().size());
    assertThat(codes).containsExactlyInAnyOrderElementsOf(input.expectedCodes());
    assertThat(result.path("concepts"))
        .allSatisfy(
            concept -> assertThat(concept.path("version").asText()).isEqualTo(EXPECTED_VERSION));
  }

  private static NodeCase getAnd(final NodeCase... children) {
    return new NodeCase(
        getExpressionName("And", children),
        new And(Arrays.stream(children).map(NodeCase::query).toList()),
        getIntersection(children));
  }

  private static NodeCase getOr(final NodeCase... children) {
    return new NodeCase(
        getExpressionName("Or", children),
        new Or(Arrays.stream(children).map(NodeCase::query).toList()),
        getUnion(children));
  }

  private static NodeCase getNot(final NodeCase child) {
    final Set<String> expected = new HashSet<>(UNIVERSE);
    expected.removeAll(child.expectedCodes());

    return new NodeCase("Not(" + child.name() + ")", new Not(child.query()), Set.copyOf(expected));
  }

  private static Set<String> getIntersection(final NodeCase... children) {
    final Set<String> expected = new HashSet<>(UNIVERSE);
    for (final NodeCase child : children) {
      expected.retainAll(child.expectedCodes());
    }

    return Set.copyOf(expected);
  }

  private static Set<String> getUnion(final NodeCase... children) {
    final Set<String> expected = new HashSet<>();
    for (final NodeCase child : children) {
      expected.addAll(child.expectedCodes());
    }

    return Set.copyOf(expected);
  }

  private static String getExpressionName(final String operator, final NodeCase... children) {
    return operator
        + Arrays.stream(children).map(NodeCase::name).collect(Collectors.joining(",", "(", ")"));
  }
}
