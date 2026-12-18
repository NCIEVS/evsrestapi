package gov.nih.nci.evs.api.query;

import java.util.Map;

/**
 * Keep selector catalogs distinct so a code from the wrong category cannot pass validation. Access
 * is lazy because nodes without selectors should not need metadata, and each node chooses its
 * catalog through the validation hook. Maps use codes as keys and preferred names as values so
 * nodes can accept either selector representation.
 */
public interface SelectorMetadata {
  /** Identifies the searched release in validation errors so callers can correct the selector. */
  String getTerminologyLabel();

  Map<String, String> fetchRoles() throws Exception;

  Map<String, String> fetchAssociations() throws Exception;
}
