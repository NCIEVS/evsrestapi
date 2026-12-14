package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;

import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.service.OpensearchQueryService;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Real terminology bindings and access requirements shared by validation and behavior suites. */
abstract class HasAssociationTerminologyAccess {

  static Stream<HasAssociationTerminologyAccess> getCases() {
    return Stream.of(new NcitAccess(), new MeddraAccess());
  }

  abstract boolean getIsConfigured();

  abstract String getRequestedTerminology();

  abstract String getAssociationCode();

  abstract String getWitnessCode();

  abstract String getTargetCode();

  abstract String getTargetNameWord();

  abstract String getLicense();

  abstract void verifyLicenseConfiguration(Terminology terminology);

  abstract String getExtraNonmatchingTargetValue();

  abstract void verifyExtraNonmatchingTarget(
      Concept target, Terminology terminology, OpensearchQueryService terminologyData)
      throws Exception;

  static String getSetting(final String name, final String fallback) {
    final String configured = System.getenv(name);
    final boolean hasConfiguredValue = configured != null && !configured.isBlank();

    return hasConfiguredValue ? configured : fallback;
  }

  static String getRequiredSetting(final String name) {
    final String configured = System.getenv(name);
    assertThat(configured)
        .as("configure %s with real data/secret location; no synthetic fallback", name)
        .isNotBlank();

    return configured;
  }

  private static final class NcitAccess extends HasAssociationTerminologyAccess {

    private static final String SYNONYM_WORD = "tumor";
    private static final Pattern HAS_SYNONYM_WORD = Pattern.compile("(?i)\\btumor\\b");

    @Override
    boolean getIsConfigured() {
      return true;
    }

    @Override
    String getRequestedTerminology() {
      return getSetting("NCIT_TERMINOLOGY", "ncit");
    }

    @Override
    String getAssociationCode() {
      return "A14";
    }

    @Override
    String getWitnessCode() {
      return "C3224";
    }

    @Override
    String getTargetCode() {
      return "C9292";
    }

    @Override
    String getTargetNameWord() {
      return "solid";
    }

    @Override
    String getLicense() {
      return null;
    }

    @Override
    void verifyLicenseConfiguration(final Terminology terminology) {
      assertThat(terminology.getMetadata().getLicenseText()).isNull();
    }

    @Override
    String getExtraNonmatchingTargetValue() {
      return SYNONYM_WORD;
    }

    @Override
    void verifyExtraNonmatchingTarget(
        final Concept target,
        final Terminology terminology,
        final OpensearchQueryService terminologyData) {
      assertThat(target.getSynonyms())
          .as("real NCIt target has the synonym-only word")
          .anyMatch(synonym -> HAS_SYNONYM_WORD.matcher(synonym.getName()).find());
      assertThat(HAS_SYNONYM_WORD.matcher(target.getName()).find()).isFalse();
    }

    @Override
    public String toString() {
      return "NCIt (unrestricted)";
    }
  }

  private static final class MeddraAccess extends HasAssociationTerminologyAccess {

    @Override
    boolean getIsConfigured() {
      return getSetting("MEDDRA_LICENSE_KEY", null) != null;
    }

    @Override
    String getRequestedTerminology() {
      return getSetting("MEDDRA_TERMINOLOGY", "mdr");
    }

    @Override
    String getAssociationCode() {
      return getSetting("MEDDRA_ASSOCIATION_CODE", "RQ");
    }

    @Override
    String getWitnessCode() {
      return getSetting("MEDDRA_WITNESS_CODE", "10000096");
    }

    @Override
    String getTargetCode() {
      return getSetting("MEDDRA_TARGET_CODE", "10000647");
    }

    @Override
    String getTargetNameWord() {
      return getSetting("MEDDRA_TARGET_NAME_WORD", "acute");
    }

    @Override
    String getLicense() {
      return getRequiredSetting("MEDDRA_LICENSE_KEY");
    }

    @Override
    void verifyLicenseConfiguration(final Terminology terminology) {
      assertThat(terminology.getMetadata().getLicenseText()).isNotBlank();
      assertThat(terminology.getMetadata().getLicenseCheck()).isNotBlank().isNotEqualTo("DISABLED");
    }

    @Override
    String getExtraNonmatchingTargetValue() {
      return getSetting("MEDDRA_NONMATCHING_TARGET_CODE", "20000022");
    }

    @Override
    void verifyExtraNonmatchingTarget(
        final Concept target,
        final Terminology terminology,
        final OpensearchQueryService terminologyData)
        throws Exception {
      assertThat(terminologyData.checkConceptExists(getExtraNonmatchingTargetValue(), terminology))
          .as("extra MedDRA target is an actual concept in the selected release")
          .isTrue();
    }

    @Override
    public String toString() {
      return "MedDRA (genuine license)";
    }
  }
}
