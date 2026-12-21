package gov.nih.nci.evs.api.query;

import static gov.nih.nci.evs.api.query.QueryValidation.getUnknownSelectorMessage;

import java.util.Map;
import java.util.Set;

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
        getUnknownSelectorMessage(
            "qualifier: '%s' isn't a qualifier of %s; its qualifiers are %s",
            qualifier, terminology, qualifierNameByCode, Set.of()));
  }
}
