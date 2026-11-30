package gov.nih.nci.evs.api.query;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.Terminology;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.opensearch.data.core.OpenSearchOperations;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.Query;

/**
 * Unit tests for {@link HasHierarchyRelative#checkTargets}, which rejects a target that matches no
 * concept before the search runs. No OpenSearch or Spring: a mocked {@link OpenSearchOperations}
 * returns the target count.
 */
public class HasHierarchyRelativeCheckTargetsTest {

  /** Terminology of the made-up terminology. */
  private static final String TERMINOLOGY = "ncit";

  /** Version of the made-up terminology. */
  private static final String VERSION = "25.12e";

  /** Index name of the made-up terminology. */
  private static final String INDEX_NAME = "concept_ncit_2512e";

  /** A target code the mock reports no concept for. */
  private static final String UNKNOWN_TARGET_CODE = "C9999999";

  /** A target code the mock reports a concept for: Breast. */
  private static final String KNOWN_TARGET_CODE = "C12971";

  /** The target count of a target no concept has. */
  private static final long NO_TARGETS = 0;

  /** The target count of a target one concept has. */
  private static final long ONE_TARGET = 1;

  /** The made-up terminology searched. */
  private static final List<Terminology> TERMINOLOGIES =
      List.of(QueryTestTerminologies.getTerminology(TERMINOLOGY, VERSION, INDEX_NAME));

  /** A target no concept has fails, naming the target and the terminology. */
  @Test
  public void testCheckTargetsWithNoMatchThrowsErrorNamingTarget() {
    final OpenSearchOperations operations = getOperationsCounting(NO_TARGETS);
    final HasAncestor belowUnknownTarget = new HasAncestor(UNKNOWN_TARGET_CODE);

    final UnknownTargetException error =
        assertThrows(
            UnknownTargetException.class,
            () -> belowUnknownTarget.checkTargets(operations, TERMINOLOGIES));

    assertThat(error.getMessage())
        .contains(UNKNOWN_TARGET_CODE)
        .contains(TERMINOLOGY + " " + VERSION);
  }

  /** A target a concept has passes. */
  @Test
  public void testCheckTargetsWithMatchPasses() {
    final OpenSearchOperations operations = getOperationsCounting(ONE_TARGET);
    final HasDescendant aboveKnownTarget = new HasDescendant(KNOWN_TARGET_CODE);

    assertDoesNotThrow(() -> aboveKnownTarget.checkTargets(operations, TERMINOLOGIES));
  }

  /** An And checks its children's targets, so an unknown one inside it fails. */
  @Test
  public void testCheckTargetsInAndChecksChildren() {
    final OpenSearchOperations operations = getOperationsCounting(NO_TARGETS);
    final And withUnknownTarget = new And(List.of(new HasAncestor(UNKNOWN_TARGET_CODE)));

    assertThrows(
        UnknownTargetException.class,
        () -> withUnknownTarget.checkTargets(operations, TERMINOLOGIES));
  }

  /**
   * Returns mocked operations whose every count is the given number.
   *
   * @param targetCount the count to return
   * @return the operations
   */
  private static OpenSearchOperations getOperationsCounting(final long targetCount) {
    final OpenSearchOperations operations = mock(OpenSearchOperations.class);
    when(operations.count(any(Query.class), eq(Concept.class), any(IndexCoordinates.class)))
        .thenReturn(targetCount);
    return operations;
  }
}
