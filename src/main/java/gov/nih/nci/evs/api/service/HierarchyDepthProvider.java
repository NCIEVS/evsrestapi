package gov.nih.nci.evs.api.service;

import org.opensearch.data.core.OpenSearchOperations;

/**
 * Supplies the indexed hierarchy bound to query nodes without injecting services into JSON nodes.
 */
public interface HierarchyDepthProvider {

  /** Returns the greatest ancestor distance stored in the specified index. */
  int fetchMaximumAncestorDepth(String indexName);

  /** Clamps a requested depth before either search path allocates depth tokens. */
  static Integer fetchClampedMaxLevel(
      final OpenSearchOperations operations, final String indexName, final Integer maxLevel) {
    if (maxLevel == null) {
      return null;
    }

    if (!(operations instanceof HierarchyDepthProvider provider)) {
      throw new IllegalStateException("Hierarchy depth lookup is unavailable");
    }

    return Math.min(maxLevel, provider.fetchMaximumAncestorDepth(indexName));
  }
}
