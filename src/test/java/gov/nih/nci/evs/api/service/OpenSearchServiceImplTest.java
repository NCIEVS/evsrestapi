package gov.nih.nci.evs.api.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.SearchCriteria;
import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.model.TerminologyMetadata;
import gov.nih.nci.evs.api.query.Exact;
import gov.nih.nci.evs.api.query.QueryTooBroadException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.opensearch.data.client.orhlc.NativeSearchQuery;
import org.opensearch.data.core.OpenSearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.Query;

/** Checks that concept searches use the indexes of the resolved terminologies. */
class OpenSearchServiceImplTest {

  private static final String TERMS_LIMIT_REASON =
      "The number of terms [3] used in the Terms Query request has exceeded the allowed maximum"
          + " of [2]. This maximum can be set by changing the [index.max_terms_count] index level"
          + " setting.";

  private final OpenSearchOperations operations =
      mock(
          OpenSearchOperations.class, withSettings().extraInterfaces(HierarchyDepthProvider.class));
  private final OpenSearchServiceImpl service = new OpenSearchServiceImpl();

  @BeforeEach
  void setUp() {
    service.operations = operations;
    final SearchHits<Concept> hits = mock(SearchHits.class);
    when(hits.stream()).thenAnswer(invocation -> Stream.empty());
    when(operations.search(any(Query.class), eq(Concept.class), any(IndexCoordinates.class)))
        .thenReturn(hits);
  }

  @Test
  void emptyCriteriaTerminologyStillUsesVersionedIndex() throws Exception {
    final Terminology terminology = terminology("26.10d");
    final SearchCriteria criteria = criteria();

    service.findConcepts(List.of(terminology), criteria);

    assertArrayEquals(new String[] {"concept_ncit_2610d"}, searchedIndices());
  }

  @Test
  void criteriaTerminologyDoesNotOverrideResolvedIndex() throws Exception {
    final SearchCriteria criteria = criteria();
    criteria.getTerminology().add("ncit_26.10a");

    service.findConcepts(List.of(terminology("26.10d")), criteria);

    assertArrayEquals(new String[] {"concept_ncit_2610d"}, searchedIndices());
  }

  @Test
  void staleWeeklyConceptCannotReplaceMonthlySubsetParent() throws Exception {
    final Concept staleWeeklyParent = new Concept();
    staleWeeklyParent.setVersion("26.10a");
    final Concept monthlyParent = new Concept();
    monthlyParent.setVersion("26.10d");
    final Concept bloodpacSubset = new Concept();
    bloodpacSubset.setCode("C228977");
    monthlyParent.setChildren(List.of(bloodpacSubset));

    when(operations.search(any(Query.class), eq(Concept.class), any(IndexCoordinates.class)))
        .thenAnswer(
            invocation -> {
              final IndexCoordinates indices = invocation.getArgument(2);
              return conceptHits(
                  Arrays.asList(indices.getIndexNames()).contains("_all")
                      ? staleWeeklyParent
                      : monthlyParent);
            });

    final Concept result =
        service.findConcepts(List.of(terminology("26.10d")), criteria()).getConcepts().get(0);

    assertEquals("26.10d", result.getVersion());
    assertTrue(result.getChildren().stream().anyMatch(child -> "C228977".equals(child.getCode())));
    assertArrayEquals(new String[] {"concept_ncit_2610d"}, searchedIndices());
  }

  @Test
  void nullTerminologyListIsRejected() {
    final IllegalArgumentException exception =
        assertThrows(IllegalArgumentException.class, () -> service.findConcepts(null, criteria()));

    assertEquals("At least one terminology is required for concept search", exception.getMessage());
    verifyNoInteractions(operations);
  }

  @Test
  void emptyTerminologyListIsRejected() {
    final IllegalArgumentException exception =
        assertThrows(
            IllegalArgumentException.class, () -> service.findConcepts(List.of(), criteria()));

    assertEquals("At least one terminology is required for concept search", exception.getMessage());
    verifyNoInteractions(operations);
  }

  @Test
  void nullTerminologyEntryIsRejected() {
    final IllegalArgumentException exception =
        assertThrows(
            IllegalArgumentException.class,
            () -> service.findConcepts(Collections.singletonList(null), criteria()));

    assertEquals("Each terminology must have a concept index name", exception.getMessage());
    verifyNoInteractions(operations);
  }

  @Test
  void emptyIndexNameIsRejected() {
    final Terminology terminology = mock(Terminology.class);
    when(terminology.getIndexName()).thenReturn("");

    final IllegalArgumentException exception =
        assertThrows(
            IllegalArgumentException.class,
            () -> service.findConcepts(List.of(terminology), criteria()));

    assertEquals("Each terminology must have a concept index name", exception.getMessage());
    verifyNoInteractions(operations);
  }

  @Test
  void querySearchTermsLimitThrowsQueryTooBroadExceptionWithServerReason() {
    final RuntimeException backendError = new RuntimeException(TERMS_LIMIT_REASON);
    when(operations.search(any(Query.class), eq(Concept.class), any(IndexCoordinates.class)))
        .thenThrow(backendError);

    final QueryTooBroadException error =
        assertThrows(
            QueryTooBroadException.class,
            () ->
                service.findQueryConcepts(
                    new Exact("breast"), List.of(terminology("26.10d")), criteria()));

    assertEquals(
        "The query matches too many concepts or exceeds a search limit; narrow target, maxLevel, or"
            + " paging",
        error.getMessage());
    assertSame(backendError, error.getCause());
  }

  @Test
  void testOriginalSearchMaxLevelAboveHierarchyDepthClampsTokens() throws Exception {
    final int depthCount = List.of("root", "child", "grandchild").size() - 1;
    when(((HierarchyDepthProvider) operations).fetchMaximumAncestorDepth(any()))
        .thenReturn(depthCount);
    final String targetCode = "C1";
    final Terminology terminology = terminology("26.10d");
    final TerminologyMetadata metadata = new TerminologyMetadata();
    metadata.setHierarchyFields(true);
    terminology.setMetadata(metadata);
    final SearchCriteria criteria = criteria();
    criteria.setDescendantOf(List.of(targetCode));
    criteria.setMaxLevel(depthCount + 1);
    when(operations.count(any(Query.class), eq(Concept.class), any(IndexCoordinates.class)))
        .thenReturn(1L);

    service.findConcepts(List.of(terminology), criteria);

    final ArgumentCaptor<Query> query = ArgumentCaptor.forClass(Query.class);
    verify(operations).search(query.capture(), eq(Concept.class), any(IndexCoordinates.class));
    final NativeSearchQuery search = (NativeSearchQuery) query.getValue();
    final JsonNode depthTokens =
        new ObjectMapper().readTree(search.getQuery().toString()).findValue("ancestorDepths");
    assertEquals(depthCount, depthTokens.size());
    assertEquals(targetCode + "|" + depthCount, depthTokens.get(depthCount - 1).asText());
  }

  @Test
  void originalSearchTermsLimitThrowsQueryTooBroadExceptionWithServerReason() {
    final RuntimeException backendError = new RuntimeException(TERMS_LIMIT_REASON);
    when(operations.search(any(Query.class), eq(Concept.class), any(IndexCoordinates.class)))
        .thenThrow(backendError);

    final QueryTooBroadException error =
        assertThrows(
            QueryTooBroadException.class,
            () -> service.findConcepts(List.of(terminology("26.10d")), criteria()));

    assertEquals(
        "The query matches too many concepts or exceeds a search limit; narrow target, maxLevel, or"
            + " paging",
        error.getMessage());
    assertSame(backendError, error.getCause());
  }

  @Test
  void originalSearchCountTermsLimitThrowsQueryTooBroadException() {
    final RuntimeException backendError = new RuntimeException(TERMS_LIMIT_REASON);
    final SearchHits<Concept> hits = mock(SearchHits.class);
    when(hits.getTotalHits()).thenReturn(10_000L);
    when(operations.search(any(Query.class), eq(Concept.class), any(IndexCoordinates.class)))
        .thenReturn(hits);
    when(operations.count(any(Query.class), eq(Concept.class), any(IndexCoordinates.class)))
        .thenThrow(backendError);

    final QueryTooBroadException error =
        assertThrows(
            QueryTooBroadException.class,
            () -> service.findConcepts(List.of(terminology("26.10d")), criteria()));

    assertEquals(
        "The query matches too many concepts or exceeds a search limit; narrow target, maxLevel, or"
            + " paging",
        error.getMessage());
    assertSame(backendError, error.getCause());
  }

  @Test
  void querySearchConnectionFailureIsPropagatedUnchanged() {
    final RuntimeException backendError = new RuntimeException("connection refused");
    when(operations.search(any(Query.class), eq(Concept.class), any(IndexCoordinates.class)))
        .thenThrow(backendError);

    final RuntimeException error =
        assertThrows(
            RuntimeException.class,
            () ->
                service.findQueryConcepts(
                    new Exact("breast"), List.of(terminology("26.10d")), criteria()));

    assertSame(backendError, error);
  }

  private String[] searchedIndices() {
    final ArgumentCaptor<IndexCoordinates> indices =
        ArgumentCaptor.forClass(IndexCoordinates.class);
    verify(operations).search(any(Query.class), eq(Concept.class), indices.capture());
    return indices.getValue().getIndexNames();
  }

  private static SearchHits<Concept> conceptHits(final Concept concept) {
    final SearchHit<Concept> hit = mock(SearchHit.class);
    when(hit.getContent()).thenReturn(concept);
    when(hit.getHighlightFields()).thenReturn(Map.of());
    final SearchHits<Concept> hits = mock(SearchHits.class);
    when(hits.getTotalHits()).thenReturn(1L);
    when(hits.stream()).thenAnswer(invocation -> Stream.of(hit));
    return hits;
  }

  private static SearchCriteria criteria() {
    final SearchCriteria criteria = new SearchCriteria();
    criteria.setTerm("C228977");
    criteria.setType("match");
    return criteria;
  }

  private static Terminology terminology(final String version) {
    final Terminology terminology = new Terminology();
    terminology.setTerminology("ncit");
    terminology.setVersion(version);
    return terminology;
  }
}
