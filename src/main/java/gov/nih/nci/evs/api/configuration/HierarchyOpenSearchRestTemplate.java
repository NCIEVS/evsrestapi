package gov.nih.nci.evs.api.configuration;

import gov.nih.nci.evs.api.service.HierarchyDepthCache;
import gov.nih.nci.evs.api.service.HierarchyDepthProvider;
import org.opensearch.client.RestHighLevelClient;
import org.opensearch.data.client.orhlc.OpenSearchRestTemplate;
import org.springframework.data.elasticsearch.core.AbstractElasticsearchTemplate;
import org.springframework.data.elasticsearch.core.convert.ElasticsearchConverter;
import org.springframework.data.elasticsearch.core.index.MappingParametersCustomizer;

/** Exposes the shared depth lookup to manually constructed, deserialized query nodes. */
public class HierarchyOpenSearchRestTemplate extends OpenSearchRestTemplate
    implements HierarchyDepthProvider {

  private final RestHighLevelClient client;
  private final HierarchyDepthCache hierarchyDepthCache;

  public HierarchyOpenSearchRestTemplate(
      final RestHighLevelClient client, final HierarchyDepthCache hierarchyDepthCache) {
    super(client);
    this.client = client;
    this.hierarchyDepthCache = hierarchyDepthCache;
  }

  private HierarchyOpenSearchRestTemplate(
      final RestHighLevelClient client,
      final ElasticsearchConverter converter,
      final MappingParametersCustomizer mappingParametersCustomizer,
      final HierarchyDepthCache hierarchyDepthCache) {
    super(client, converter, mappingParametersCustomizer);
    this.client = client;
    this.hierarchyDepthCache = hierarchyDepthCache;
  }

  @Override
  public int fetchMaximumAncestorDepth(final String indexName) {
    return hierarchyDepthCache.fetchMaximumAncestorDepth(indexName);
  }

  @Override
  protected AbstractElasticsearchTemplate doCopy() {
    final HierarchyOpenSearchRestTemplate copy =
        new HierarchyOpenSearchRestTemplate(
            client, elasticsearchConverter, getMappingParametersCustomizer(), hierarchyDepthCache);
    copy.requestFactory = requestFactory;
    return copy;
  }
}
