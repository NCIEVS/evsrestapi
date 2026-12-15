package gov.nih.nci.evs.api.testhelpers;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.union;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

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
  void testUnionPreservesGroupOrderAndRepeatedInvocations() {
    final var combinations =
        union(cross(List.of("A14")), cross(List.of()), cross(List.of("RQ", "A14")))
            .map(arguments -> Arrays.asList(arguments.get()))
            .toList();

    assertThat(combinations).containsExactly(List.of("A14"), List.of("RQ"), List.of("A14"));
  }
}
