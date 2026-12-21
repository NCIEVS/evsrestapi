package gov.nih.nci.evs.api.query;

import gov.nih.nci.evs.api.model.Concept;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Keep selector lookup and correction hints consistent across independently validated nodes. */
final class QueryValidation {

  private QueryValidation() {}

  /** Preserve exact selector lookup and a stable code order for validation error messages. */
  static Map<String, String> getNamesByCode(final List<Concept> concepts) {
    final Map<String, String> namesByCode = new TreeMap<>();
    for (final Concept concept : concepts) {
      namesByCode.put(concept.getCode(), concept.getName());
    }

    return namesByCode;
  }

  static String getUnknownSelectorMessage(
      final String messageTemplate,
      final String selector,
      final String terminology,
      final Map<String, String> namesByCode,
      final Set<String> storedSelectors) {
    final String availableSelectors =
        Stream.concat(
                namesByCode.entrySet().stream()
                    .map(entry -> entry.getKey() + " (" + entry.getValue() + ")"),
                storedSelectors.stream()
                    .filter(value -> !namesByCode.containsKey(value))
                    .filter(value -> !namesByCode.containsValue(value)))
            .sorted()
            .collect(Collectors.joining(", "));

    return messageTemplate.formatted(selector, terminology, availableSelectors);
  }
}
