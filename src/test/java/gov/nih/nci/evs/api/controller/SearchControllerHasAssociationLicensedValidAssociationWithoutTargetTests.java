package gov.nih.nci.evs.api.controller;

import java.util.stream.Stream;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Tests valid association selectors without a target under licensed access. */
@EnabledIfEnvironmentVariable(named = "HAS_ASSOCIATION_TEST_PORT", matches = "[0-9]+")
@EnabledIfEnvironmentVariable(named = "MEDDRA_LICENSE_KEY", matches = ".+")
class SearchControllerHasAssociationLicensedValidAssociationWithoutTargetTests
    extends AbstractLicensedHasAssociationMatchingTests {

  @ParameterizedTest(name = "{index}: association={0}; target={1}")
  @MethodSource("getMatchingCases")
  void testValidAssociationWithoutTargetReturnsExpectedSources(
      final AssociationInput association, final TargetInput target) throws Exception {
    assertMatchingConcepts(association, target, SOURCES_WITH_ASSOCIATION);
  }

  private static Stream<Arguments> getMatchingCases() {
    return getCases(getValidAssociations(), getAbsentTargets());
  }
}
