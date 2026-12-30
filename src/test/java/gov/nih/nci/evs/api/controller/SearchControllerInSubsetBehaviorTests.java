package gov.nih.nci.evs.api.controller;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;

import com.fasterxml.jackson.databind.node.ObjectNode;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Compare membership sugar and explicit associations against reviewed NCIt 25.12e members. */
class SearchControllerInSubsetBehaviorTests extends AbstractSearchControllerQueryNodeTests {

  private static final String IN_SUBSET_NODE_TYPE = "InSubset";
  private static final String HAS_ASSOCIATION_NODE_TYPE = "HasAssociation";
  private static final String ASSOCIATION_FIELD = "association";
  private static final String CONCEPT_IN_SUBSET = "A8";
  private static final List<String> MEMBERSHIP_NODE_TYPES =
      List.of(IN_SUBSET_NODE_TYPE, HAS_ASSOCIATION_NODE_TYPE);

  private static final ExpectedPage DERIVATION_TYPES =
      new ExpectedPage(
          0,
          10,
          29,
          List.of(
              "C105701", "C132340", "C132341", "C132342", "C132343", "C139176", "C170543",
              "C170544", "C170545", "C170546"));

  private static final ExpectedPage CDISC_MEMBERS =
      new ExpectedPage(
          0,
          10,
          31917,
          List.of(
              "C100000", "C100001", "C100002", "C100003", "C100004", "C100005", "C100006",
              "C100007", "C100008", "C100011"));

  private static final ExpectedPage NO_MEMBERS = new ExpectedPage(0, 10, 0, List.of());

  private static Stream<Arguments> getMembershipQueriesWithExpectedPages() {
    return cross(
        // Both node forms need every target so their coverage cannot drift apart.
        cross(List.of(NCIT), MEMBERSHIP_NODE_TYPES),
        union(
            // A subset's code and full preferred name must identify the same membership set.
            cross(
                List.of("C81224", "CDISC ADaM Derivation Type Terminology"),
                List.of(DERIVATION_TYPES)),
            // Near matches guard against accidental trimming, case folding or partial matching.
            cross(
                List.of(
                    "CDISC",
                    "cdisc adam derivation type terminology",
                    "CDISC ADaM Derivation Type",
                    "ADaM Derivation Type Terminology",
                    "CDISC ADaM Derivation Type Terminologyx",
                    " CDISC ADaM Derivation Type Terminology ",
                    "CDISC ADaM Derivation Type Terminology*",
                    "C9292",
                    "__EVS_UNKNOWN_SUBSET__",
                    "",
                    " "),
                List.of(NO_MEMBERS)),
            // These ordinary A8 members must remain visible even though legacy CDISC grouper
            // browsing would hide them because their names do not start with CDISC.
            cross(List.of("C61410"), List.of(CDISC_MEMBERS))));
  }

  @ParameterizedTest(name = "{index}: terminology={0}; node={1}; target={2}; expected={3}")
  @MethodSource("getMembershipQueriesWithExpectedPages")
  void testSubsetMembershipAndAssociationReturnReviewedExpectedPage(
      final String terminology,
      final String nodeType,
      final String target,
      final ExpectedPage expectedPage)
      throws Exception {
    final ObjectNode query =
        ThreadLocalMapper.get().createObjectNode().put("type", nodeType).put("target", target);
    if (HAS_ASSOCIATION_NODE_TYPE.equals(nodeType)) {
      query.put(ASSOCIATION_FIELD, CONCEPT_IN_SUBSET);
    }

    final var response =
        fetchNodeQuery(
            terminology, query, "minimal", expectedPage.fromRecord(), expectedPage.pageSize());

    verifyExpectedPage(response, expectedPage);
  }
}
