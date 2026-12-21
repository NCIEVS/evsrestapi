package gov.nih.nci.evs.api.query;

import java.util.Map;
import java.util.stream.Collectors;

/**
 * Rejects a qualifier name or code absent from the searched terminology so the endpoint
 * distinguishes invalid input from a valid query with no matching concepts.
 */
public class UnknownQualifierException extends IllegalArgumentException {

  private static final long serialVersionUID = 1L;

  /**
   * Include the available choices so callers can correct the selector without another metadata
   * request.
   *
   * @param qualifier the qualifier code or name requested
   * @param terminology the terminology searched, e.g. ncit 25.12e
   * @param qualifierNameByCode the terminology's qualifiers, each code with its name
   */
  public UnknownQualifierException(
      final String qualifier,
      final String terminology,
      final Map<String, String> qualifierNameByCode) {
    super(
        "qualifier: '"
            + qualifier
            + "' isn't a qualifier of "
            + terminology
            + "; its qualifiers are "
            + getQualifierList(qualifierNameByCode));
  }

  private static String getQualifierList(final Map<String, String> qualifierNameByCode) {
    return qualifierNameByCode.entrySet().stream()
        .map(entry -> entry.getKey() + " (" + entry.getValue() + ")")
        .collect(Collectors.joining(", "));
  }
}
