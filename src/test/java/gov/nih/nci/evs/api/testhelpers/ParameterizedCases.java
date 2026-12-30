package gov.nih.nci.evs.api.testhelpers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.provider.Arguments;

/** Composes Java argument domains into separately reported parameterized test invocations. */
public final class ParameterizedCases {
  private ParameterizedCases() {}

  /** Returns every combination of the supplied argument domains in declaration order. */
  public static Stream<Arguments> cross(final List<?>... domains) {
    Stream<List<Object>> combinations = Stream.of(List.of());
    for (final List<?> domain : domains) {
      combinations =
          combinations.flatMap(
              combination ->
                  domain.stream().map(value -> getCombinationWithNextArgument(combination, value)));
    }

    return combinations.map(combination -> Arguments.of(combination.toArray()));
  }

  /**
   * Lets providers factor shared domains while keeping dependent inputs and expectations paired.
   * Rows retain JUnit's flat parameter columns. Finite suffixes are collected once because each
   * prefix needs to reuse a stream that cannot be traversed twice.
   */
  public static Stream<Arguments> cross(
      final Stream<Arguments> prefixes, final Stream<Arguments> suffixes) {
    final List<Arguments> suffixCases = suffixes.toList();

    return prefixes
        .flatMap(prefix -> suffixCases.stream().map(suffix -> getCombinedArguments(prefix, suffix)))
        .onClose(suffixes::close);
  }

  /**
   * Concatenates groups in declaration order, preserving separate invocations of repeated cases.
   */
  @SafeVarargs
  public static Stream<Arguments> union(final Stream<Arguments>... groups) {
    return Arrays.stream(groups).flatMap(group -> group);
  }

  private static List<Object> getCombinationWithNextArgument(
      final List<Object> combination, final Object value) {
    final List<Object> extended = new ArrayList<>(combination);
    extended.add(value);

    return extended;
  }

  private static Arguments getCombinedArguments(final Arguments prefix, final Arguments suffix) {
    return Arguments.of(
        Stream.concat(Arrays.stream(prefix.get()), Arrays.stream(suffix.get())).toArray());
  }
}
