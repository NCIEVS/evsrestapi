package gov.nih.nci.evs.api.query;

import java.util.Map;
import java.util.stream.Collectors;

/**
 * Rejects an association edge name or code absent from the searched terminology so the endpoint
 * distinguishes invalid input from a valid query with no matching concepts.
 */
public class UnknownAssociationException extends IllegalArgumentException {

  /** The serial version UID. */
  private static final long serialVersionUID = 1L;

  /**
   * Include the available choices so callers can correct the selector without another metadata
   * request.
   *
   * @param association the association code or name requested
   * @param terminology the terminology searched, e.g. ncit 25.12e
   * @param associationNameByCode the terminology's associations, each code with its name
   */
  public UnknownAssociationException(
      final String association,
      final String terminology,
      final Map<String, String> associationNameByCode) {
    super(
        "association: '"
            + association
            + "' isn't an association of "
            + terminology
            + "; its associations are "
            + getAssociationList(associationNameByCode));
  }

  private static String getAssociationList(final Map<String, String> associationNameByCode) {
    return associationNameByCode.entrySet().stream()
        .map(entry -> entry.getKey() + " (" + entry.getValue() + ")")
        .collect(Collectors.joining(", "));
  }
}
