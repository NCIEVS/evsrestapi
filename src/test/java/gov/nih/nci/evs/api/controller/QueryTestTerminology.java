package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;

import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.properties.ApplicationProperties;
import java.util.Objects;
import java.util.stream.Stream;

/** Actual data/access conditions; credentials are external to the checked-in expectations. */
enum QueryTestTerminology {
  NCIT("ncit", "NCIT_TERMINOLOGY", "NCIt (unrestricted)") {
    @Override
    QueryNodeTestData getExpectedData() {
      return new QueryNodeTestData("ncit", "25.12e", "C3224", "Melanoma");
    }

    @Override
    boolean getIsConfigured() {
      return true;
    }

    @Override
    String getLicense() {
      return null;
    }

    @Override
    void verifyAccessMetadata(
        final Terminology terminology, final ApplicationProperties properties) {
      assertThat(terminology.getMetadata().getLicenseText()).isNull();
    }
  },
  MEDDRA("mdr", "MEDDRA_TERMINOLOGY", "MedDRA (genuine license)") {
    @Override
    QueryNodeTestData getExpectedData() {
      return new QueryNodeTestData("mdr", "28_0", "10000096", "Abdominal syndrome acute");
    }

    @Override
    boolean getIsConfigured() {
      return getSetting("MEDDRA_LICENSE_KEY", null) != null;
    }

    @Override
    String getLicense() {
      final String license = getSetting("MEDDRA_LICENSE_KEY", null);
      assertThat(license != null).as("Configure genuine MEDDRA_LICENSE_KEY").isTrue();

      return license;
    }

    @Override
    void verifyAccessMetadata(
        final Terminology terminology, final ApplicationProperties properties) {
      assertThat(terminology.getMetadata().getLicenseText()).isNotBlank();
      assertThat(terminology.getMetadata().getLicenseCheck()).isNotBlank().isNotEqualTo("DISABLED");
      final boolean isUiBypass = Objects.equals(getLicense(), properties.getUiLicense());
      assertThat(isUiBypass).as("Use genuine MedDRA credentials, not the UI bypass").isFalse();
    }
  };

  private final String terminology;
  private final String setting;
  private final String label;

  QueryTestTerminology(final String terminology, final String setting, final String label) {
    this.terminology = terminology;
    this.setting = setting;
    this.label = label;
  }

  abstract QueryNodeTestData getExpectedData();

  abstract boolean getIsConfigured();

  abstract String getLicense();

  abstract void verifyAccessMetadata(Terminology terminology, ApplicationProperties properties);

  String getRequestedTerminology() {
    return getSetting(setting, terminology);
  }

  static Stream<QueryTestTerminology> getCases() {
    return Stream.of(values());
  }

  static String getSetting(final String name, final String fallback) {
    final String configured = System.getenv(name);
    final boolean hasConfiguredValue = configured != null && !configured.isBlank();

    return hasConfiguredValue ? configured : fallback;
  }

  @Override
  public String toString() {
    return label;
  }
}
