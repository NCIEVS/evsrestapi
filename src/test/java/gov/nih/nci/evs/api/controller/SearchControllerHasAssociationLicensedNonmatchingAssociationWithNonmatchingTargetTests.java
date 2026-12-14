package gov.nih.nci.evs.api.controller;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Tests nonmatching association selectors with a nonmatching target under licensed access. */
@EnabledIfEnvironmentVariable(named = "HAS_ASSOCIATION_TEST_PORT", matches = "[0-9]+")
@EnabledIfEnvironmentVariable(named = "MEDDRA_LICENSE_KEY", matches = ".+")
class SearchControllerHasAssociationLicensedNonmatchingAssociationWithNonmatchingTargetTests
    extends AbstractLicensedHasAssociationMatchingTests {

  @ParameterizedTest(name = "{index}: association={0}; target={1}")
  @MethodSource("getMatchingCases")
  void testNonmatchingAssociationWithNonmatchingTargetReturnsNoConcepts(
      final AssociationInput association, final TargetInput target) throws Exception {
    assertMatchingConcepts(association, target, List.of());
  }

  private static Stream<Arguments> getMatchingCases() {
    return getCases(getNonmatchingAssociations(), getNonmatchingTargets());
  }
}
