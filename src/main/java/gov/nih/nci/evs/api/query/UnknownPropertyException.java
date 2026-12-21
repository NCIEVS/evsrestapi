package gov.nih.nci.evs.api.query;

import static gov.nih.nci.evs.api.query.QueryValidation.getUnknownSelectorMessage;

import java.util.Map;
import java.util.Set;

/**
 * Rejects a property name or code absent from the searched terminology so the endpoint
 * distinguishes invalid input from a valid query with no matching concepts.
 */
public class UnknownPropertyException extends IllegalArgumentException {

  private static final long serialVersionUID = 1L;

  /**
   * Include the available choices so callers can correct the selector without another metadata
   * request.
   *
   * @param property the property code or name requested
   * @param terminology the terminology searched, e.g. ncit 25.12e
   * @param propertyNameByCode the terminology's metadata properties, each code with its name
   * @param storedSelectors names/codes stored on concept properties
   */
  public UnknownPropertyException(
      final String property,
      final String terminology,
      final Map<String, String> propertyNameByCode,
      final Set<String> storedSelectors) {
    super(
        getUnknownSelectorMessage(
            "property: '%s' isn't a property of %s; its properties are %s",
            property, terminology, propertyNameByCode, storedSelectors));
  }
}
