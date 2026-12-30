package gov.nih.nci.evs.api.testhelpers;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.provider.Arguments;

/** Guard against factoring providers silently dropping cases or changing their argument columns. */
class ParameterizedCasesTest {
  @Test
  void testCrossGeneratesEveryCombinationInDomainOrder() {
    final var combinations =
        cross(List.of("A14", "RQ"), List.of("", " "), List.of(10))
            .map(arguments -> Arrays.asList(arguments.get()))
            .toList();

    assertThat(combinations)
        .containsExactly(
            List.of("A14", "", 10), List.of("A14", " ", 10),
            List.of("RQ", "", 10), List.of("RQ", " ", 10));
  }

  @Test
  void testCrossWithEmptyDomainGeneratesNoCases() {
    assertThat(cross(List.of("A14"), List.of())).isEmpty();
  }

  @Test
  void testCrossWithNoDomainsGeneratesOneEmptyCase() {
    final var combinations = cross().map(arguments -> Arrays.asList(arguments.get())).toList();

    assertThat(combinations).containsExactly(List.of());
  }

  @Test
  void testNestedCrossFlattensEveryCombinationInDomainOrder() {
    // Multiple prefixes expose attempts to traverse the same suffix stream more than once.
    final var combinations =
        cross(
                cross(List.of("ncit", "other"), List.of("InSubset", "HasAssociation")),
                union(
                    cross(List.of("C81224", "subset name"), List.of(29)),
                    cross(List.of("unknown"), List.of(0))))
            .map(arguments -> Arrays.asList(arguments.get()))
            .toList();

    assertThat(combinations)
        .containsExactly(
            List.of("ncit", "InSubset", "C81224", 29),
            List.of("ncit", "InSubset", "subset name", 29),
            List.of("ncit", "InSubset", "unknown", 0),
            List.of("ncit", "HasAssociation", "C81224", 29),
            List.of("ncit", "HasAssociation", "subset name", 29),
            List.of("ncit", "HasAssociation", "unknown", 0),
            List.of("other", "InSubset", "C81224", 29),
            List.of("other", "InSubset", "subset name", 29),
            List.of("other", "InSubset", "unknown", 0),
            List.of("other", "HasAssociation", "C81224", 29),
            List.of("other", "HasAssociation", "subset name", 29),
            List.of("other", "HasAssociation", "unknown", 0));
  }

  @Test
  void testNestedCrossWithEmptyPrefixesGeneratesNoCases() {
    assertThat(cross(Stream.empty(), cross(List.of("A14")))).isEmpty();
  }

  @Test
  void testNestedCrossWithEmptySuffixesGeneratesNoCases() {
    assertThat(cross(cross(List.of("A14")), Stream.empty())).isEmpty();
  }

  @Test
  void testNestedCrossPreservesNullAndCollectionArguments() {
    // Nulls and lists can be expected values; only Arguments wrappers should be flattened.
    final var combinations =
        cross(
                Stream.of(Arguments.of("ncit", null)),
                Stream.of(Arguments.of(List.of("target", "must not be null"))))
            .map(arguments -> Arrays.asList(arguments.get()))
            .toList();

    assertThat(combinations)
        .containsExactly(Arrays.asList("ncit", null, List.of("target", "must not be null")));
  }

  @Test
  void testUnionPreservesGroupOrderAndRepeatedInvocations() {
    final var combinations =
        union(cross(List.of("A14")), cross(List.of()), cross(List.of("RQ", "A14")))
            .map(arguments -> Arrays.asList(arguments.get()))
            .toList();

    assertThat(combinations).containsExactly(List.of("A14"), List.of("RQ"), List.of("A14"));
  }
}
