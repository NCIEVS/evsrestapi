package gov.nih.nci.evs.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.opensearch.action.admin.indices.settings.get.GetSettingsRequest;
import org.opensearch.action.admin.indices.settings.get.GetSettingsResponse;
import org.opensearch.action.search.SearchRequest;
import org.opensearch.action.search.SearchResponse;
import org.opensearch.client.RequestOptions;
import org.opensearch.client.RestHighLevelClient;
import org.opensearch.common.settings.Settings;
import org.opensearch.search.aggregations.Aggregations;
import org.opensearch.search.aggregations.metrics.ScriptedMetric;

class HierarchyDepthCacheTest {

  private final RestHighLevelClient client = mock(RestHighLevelClient.class, RETURNS_DEEP_STUBS);
  private final HierarchyDepthCache cache = new HierarchyDepthCache(client);
  private final GetSettingsResponse index = mock(GetSettingsResponse.class);
  private final SearchResponse response = mock(SearchResponse.class);

  @BeforeEach
  void setUp() throws Exception {
    when(client.indices().getSettings(any(GetSettingsRequest.class), eq(RequestOptions.DEFAULT)))
        .thenReturn(index);
    setIndexUuid("first");
    final ScriptedMetric maximum = mock(ScriptedMetric.class);
    when(maximum.getName()).thenReturn("maximumAncestorDepth");
    when(maximum.aggregation()).thenReturn(3);
    when(response.getAggregations()).thenReturn(new Aggregations(List.of(maximum)));
    when(client.search(any(SearchRequest.class), eq(RequestOptions.DEFAULT))).thenReturn(response);
  }

  @Test
  void testConcurrentLookupsShareOneAggregation() throws Exception {
    final Callable<Integer> lookup = () -> cache.fetchMaximumAncestorDepth("alias");
    try (var executor = Executors.newFixedThreadPool(3)) {
      final var results = executor.invokeAll(List.of(lookup, lookup, lookup));
      for (final var result : results) {
        assertEquals(3, result.get());
      }
    }

    verify(client).search(any(SearchRequest.class), eq(RequestOptions.DEFAULT));
  }

  @Test
  void testReplacementIndexUuidFetchesNewBound() throws Exception {
    cache.fetchMaximumAncestorDepth("alias");
    setIndexUuid("replacement");

    cache.fetchMaximumAncestorDepth("alias");

    verify(client, times(2)).search(any(SearchRequest.class), eq(RequestOptions.DEFAULT));
  }

  @Test
  void testTimedOutAggregationIsRetriedInsteadOfCached() throws Exception {
    when(response.isTimedOut()).thenReturn(true, false);
    assertThrows(IllegalStateException.class, () -> cache.fetchMaximumAncestorDepth("alias"));

    assertEquals(3, cache.fetchMaximumAncestorDepth("alias"));
    verify(client, times(2)).search(any(SearchRequest.class), eq(RequestOptions.DEFAULT));
  }

  @Test
  void testFailedShardAggregationIsRetriedInsteadOfCached() throws Exception {
    when(response.getFailedShards()).thenReturn(1, 0);
    assertThrows(IllegalStateException.class, () -> cache.fetchMaximumAncestorDepth("alias"));

    assertEquals(3, cache.fetchMaximumAncestorDepth("alias"));
    verify(client, times(2)).search(any(SearchRequest.class), eq(RequestOptions.DEFAULT));
  }

  @Test
  void testFailedRequestIsRetriedInsteadOfCached() throws Exception {
    when(client.search(any(SearchRequest.class), eq(RequestOptions.DEFAULT)))
        .thenThrow(new IOException("unavailable"))
        .thenReturn(response);
    assertThrows(IllegalStateException.class, () -> cache.fetchMaximumAncestorDepth("alias"));

    assertEquals(3, cache.fetchMaximumAncestorDepth("alias"));
    verify(client, times(2)).search(any(SearchRequest.class), eq(RequestOptions.DEFAULT));
  }

  private void setIndexUuid(final String uuid) {
    when(index.getIndexToSettings())
        .thenReturn(Map.of("concept_test", Settings.builder().put("index.uuid", uuid).build()));
  }
}
