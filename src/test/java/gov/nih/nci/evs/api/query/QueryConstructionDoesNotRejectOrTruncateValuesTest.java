package gov.nih.nci.evs.api.query;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.ConceptMinimal;
import gov.nih.nci.evs.api.model.Path;
import gov.nih.nci.evs.api.model.Paths;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.opensearch.data.core.OpenSearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.Query;

/**
 * Java query construction preserves all supplied values without count-based rejection or
 * truncation, leaving terms-count enforcement to OpenSearch. The oversized fixtures guard against
 * reintroducing the former Java cap; they do not define a new limit.
 */
class QueryConstructionDoesNotRejectOrTruncateValuesTest {

  private static final int ABOVE_FORMER_DEFAULT = 65_537;

  @Test
  void testJavaPreservesAllTermsValuesAndLeavesCountLimitsToOpenSearch() {
    final List<String> codes =
        IntStream.range(0, ABOVE_FORMER_DEFAULT).mapToObj(index -> "C" + index).toList();

    final MatchAnyOf query = new MatchAnyOf("code", codes);

    assertEquals(ABOVE_FORMER_DEFAULT, query.getValues().size());
    assertEquals(
        ABOVE_FORMER_DEFAULT,
        ((org.opensearch.index.query.TermsQueryBuilder) query.fetchOpenSearchQuery(null, List.of()))
            .values()
            .size());
  }

  @Test
  void testJavaPreservesAllDepthTokensAndLeavesCountLimitsToOpenSearch() {
    final List<String> tokens = HasAncestor.getDepthTokens(List.of("C1"), ABOVE_FORMER_DEFAULT);

    assertEquals(ABOVE_FORMER_DEFAULT, tokens.size());
    assertEquals("C1|" + ABOVE_FORMER_DEFAULT, tokens.getLast());
  }

  @Test
  void testJavaPreservesAllStoredAncestorCodesAndLeavesCountLimitsToOpenSearch() {
    final List<ConceptMinimal> steps =
        IntStream.rangeClosed(0, ABOVE_FORMER_DEFAULT)
            .mapToObj(
                index -> {
                  final ConceptMinimal step = new ConceptMinimal();
                  step.setCode("C" + index);
                  return step;
                })
            .toList();
    final Path path = new Path();
    path.setConcepts(steps);
    final Paths paths = new Paths();
    paths.setPaths(List.of(path));
    final Concept anchor = new Concept();
    anchor.setCode("C0");
    anchor.setPaths(paths);

    final Set<String> codes =
        StoredPaths.fetchAncestorCodes(
            getOperationsReturning(anchor),
            QueryTestTerminologies.getTerminology("test", "1", "concept_test_1"),
            List.of("C0"),
            null);

    assertEquals(ABOVE_FORMER_DEFAULT, codes.size());
    assertTrue(codes.contains("C" + ABOVE_FORMER_DEFAULT));
  }

  private static OpenSearchOperations getOperationsReturning(final Concept concept) {
    final SearchHit<Concept> hit = mock(SearchHit.class);
    when(hit.getContent()).thenReturn(concept);
    final SearchHits<Concept> hits = mock(SearchHits.class);
    when(hits.getSearchHits()).thenReturn(List.of(hit));
    final OpenSearchOperations operations = mock(OpenSearchOperations.class);
    when(operations.search(any(Query.class), eq(Concept.class), any(IndexCoordinates.class)))
        .thenReturn(hits);
    return operations;
  }
}
