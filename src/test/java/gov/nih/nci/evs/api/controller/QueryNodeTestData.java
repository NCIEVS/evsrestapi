package gov.nih.nci.evs.api.controller;

import java.util.List;

/** Fixed release/witness metadata and page values, independent of any include-test dataset. */
record QueryNodeTestData(
    String terminology, String version, String witnessCode, String witnessName) {

  static QueryNodeTestData get(final QueryTestTerminology terminology) {
    return terminology.getExpectedData();
  }

  record ExpectedPage(int fromRecord, int pageSize, long total, List<String> codes) {}
}
