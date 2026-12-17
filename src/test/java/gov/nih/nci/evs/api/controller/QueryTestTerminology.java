package gov.nih.nci.evs.api.controller;

/** Fixed reviewed request identifiers and response versions; the endpoint authorizes requests. */
enum QueryTestTerminology {
  NCIT("ncit_25.12e", "25.12e", null),
  MEDDRA("mdr_28_0", "28_0", "MEDDRA_LICENSE_KEY"),
  // Licensed source; its API metadata does not configure an external license check.
  UMLSSEMNET("umlssemnet_2023aa", "2023aa", null);

  private final String terminology;
  private final String expectedVersion;
  private final String licenseSetting;

  QueryTestTerminology(
      final String terminology, final String expectedVersion, final String licenseSetting) {
    this.terminology = terminology;
    this.expectedVersion = expectedVersion;
    this.licenseSetting = licenseSetting;
  }

  String getRequestedTerminology() {
    return terminology;
  }

  String getExpectedVersion() {
    return expectedVersion;
  }

  boolean getIsConfigured() {
    return licenseSetting == null || getLicense() != null;
  }

  String getLicense() {
    if (licenseSetting == null) {
      return null;
    }

    final String license = System.getenv(licenseSetting);
    return license != null && !license.isBlank() ? license : null;
  }
}
