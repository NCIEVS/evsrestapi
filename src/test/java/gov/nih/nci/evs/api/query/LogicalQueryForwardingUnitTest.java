package gov.nih.nci.evs.api.query;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.service.OpensearchQueryService;
import gov.nih.nci.evs.api.testhelpers.LogicalQueryInputs.Context;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.opensearch.data.core.OpenSearchOperations;
import org.opensearch.index.query.QueryBuilders;

/** Forwarding is independent of the child's catalog, strings, or matching implementation. */
class LogicalQueryForwardingUnitTest {
  private final EvsQuery child = mock(EvsQuery.class);
  private final OpensearchQueryService service = mock(OpensearchQueryService.class);
  private final OpenSearchOperations operations = mock(OpenSearchOperations.class);
  private final Terminology terminology =
      QueryTestTerminologies.getTerminology("ncit", "25.12e", "concept_ncit_2512e");
  private final List<Terminology> terminologies =
      List.of(
          terminology,
          QueryTestTerminologies.getTerminology("evstest", "26.11a", "concept_evstest_2611a"));

  @ParameterizedTest
  @EnumSource(Context.class)
  void testValidationReachesChildWithOriginalContext(final Context context) throws Exception {
    context.getQuery(child).validate(terminology, service);
    verify(child).validate(same(terminology), same(service));
  }

  @ParameterizedTest
  @EnumSource(Context.class)
  void testChildValidationFailurePropagatesUnchanged(final Context context) throws Exception {
    final Exception failure = new Exception("child validation failed");
    doThrow(failure).when(child).validate(terminology, service);

    assertThatThrownBy(() -> context.getQuery(child).validate(terminology, service))
        .isSameAs(failure);
  }

  @ParameterizedTest
  @EnumSource(Context.class)
  void testQueryBuildingReachesChildWithOriginalContext(final Context context) {
    when(child.fetchOpenSearchQuery(operations, terminologies))
        .thenReturn(QueryBuilders.matchAllQuery());

    context.getQuery(child).fetchOpenSearchQuery(operations, terminologies);
    verify(child).fetchOpenSearchQuery(same(operations), same(terminologies));
    verifyNoInteractions(operations);
  }

  private static Stream<Arguments> getDepthInputs() {
    return union(
        cross(
            List.of(
                Context.AND_FIRST,
                Context.AND_LAST,
                Context.OR_FIRST,
                Context.OR_LAST,
                Context.NOT),
            List.of(4)),
        cross(List.of(Context.MIXED), List.of(6)));
  }

  @ParameterizedTest
  @MethodSource("getDepthInputs")
  void testDepthIncludesDeepestChild(final Context context, final int expected) {
    when(child.getDepth()).thenReturn(3);
    assertThat(context.getQuery(child).getDepth()).isEqualTo(expected);
  }
}
