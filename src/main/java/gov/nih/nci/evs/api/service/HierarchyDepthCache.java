package gov.nih.nci.evs.api.service;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.opensearch.action.admin.indices.settings.get.GetSettingsRequest;
import org.opensearch.action.admin.indices.settings.get.GetSettingsResponse;
import org.opensearch.action.search.SearchRequest;
import org.opensearch.action.search.SearchResponse;
import org.opensearch.client.RequestOptions;
import org.opensearch.client.RestHighLevelClient;
import org.opensearch.script.Script;
import org.opensearch.search.aggregations.AggregationBuilders;
import org.opensearch.search.aggregations.metrics.ScriptedMetric;
import org.opensearch.search.builder.SearchSourceBuilder;

/** Caches one indexed ancestor-distance bound per concrete index incarnation. */
public class HierarchyDepthCache {

  private static final String MAXIMUM_DEPTH = "maximumAncestorDepth";

  private final RestHighLevelClient client;
  private final ConcurrentMap<String, Integer> maximumDepthByIndexUuid = new ConcurrentHashMap<>();

  public HierarchyDepthCache(final RestHighLevelClient client) {
    this.client = client;
  }

  /**
   * Resolves aliases on each lookup so a replacement index cannot reuse the old bound. The costly
   * aggregation runs once per UUID; concurrent callers share it and failures are never cached.
   */
  public int fetchMaximumAncestorDepth(final String indexName) {
    try {
      final GetSettingsResponse index =
          client
              .indices()
              .getSettings(
                  new GetSettingsRequest().indices(indexName).names("index.uuid"),
                  RequestOptions.DEFAULT);
      if (index.getIndexToSettings().size() != 1) {
        throw new IllegalStateException("Hierarchy search requires one concrete terminology index");
      }

      final String concreteIndex = index.getIndexToSettings().keySet().iterator().next();
      final String indexUuid = index.getIndexToSettings().get(concreteIndex).get("index.uuid");
      if (indexUuid == null) {
        throw new IllegalStateException("Could not identify the terminology index");
      }

      return maximumDepthByIndexUuid.computeIfAbsent(
          indexUuid, ignored -> fetchIndexMaximumDepth(concreteIndex));
    } catch (final IOException error) {
      throw new IllegalStateException("Could not determine the hierarchy depth", error);
    }
  }

  private int fetchIndexMaximumDepth(final String indexName) {
    final SearchRequest request =
        new SearchRequest(indexName)
            .allowPartialSearchResults(false)
            .source(
                new SearchSourceBuilder()
                    .size(0)
                    .aggregation(
                        AggregationBuilders.scriptedMetric(MAXIMUM_DEPTH)
                            .initScript(new Script("state.maximum = 0"))
                            .mapScript(
                                new Script(
                                    """
                                    for (def token : doc['ancestorDepths']) {
                                      int separator = token.lastIndexOf('|');
                                      int depth = Integer.parseInt(token.substring(separator + 1));
                                      if (depth > state.maximum) {
                                        state.maximum = depth;
                                      }
                                    }
                                    """))
                            .combineScript(new Script("return state.maximum"))
                            .reduceScript(
                                new Script(
                                    """
                                    int maximum = 0;
                                    for (def depth : states) {
                                      if (depth != null && depth > maximum) {
                                        maximum = (int) depth;
                                      }
                                    }
                                    return maximum;
                                    """))));

    try {
      final SearchResponse response = client.search(request, RequestOptions.DEFAULT);
      if (response.isTimedOut() || response.getFailedShards() > 0) {
        throw new IllegalStateException("Could not determine the complete hierarchy depth");
      }

      final ScriptedMetric result = response.getAggregations().get(MAXIMUM_DEPTH);
      return ((Number) result.aggregation()).intValue();
    } catch (final IOException error) {
      throw new IllegalStateException("Could not determine the hierarchy depth", error);
    }
  }
}
