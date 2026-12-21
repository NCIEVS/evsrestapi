package gov.nih.nci.evs.api.query;

import java.util.Map;
import java.util.stream.Collectors;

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
   * @param propertyNameByCode the terminology's properties, each code with its name
   */
  public UnknownPropertyException(
      final String property,
      final String terminology,
      final Map<String, String> propertyNameByCode) {
    super(
        "property: '"
            + property
            + "' isn't a property of "
            + terminology
            + "; its properties are "
            + getPropertyList(propertyNameByCode));
  }

  private static String getPropertyList(final Map<String, String> propertyNameByCode) {
    return propertyNameByCode.entrySet().stream()
        .map(entry -> entry.getKey() + " (" + entry.getValue() + ")")
        .collect(Collectors.joining(", "));
  }
}
