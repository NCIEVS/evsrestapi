package gov.nih.nci.evs.api.controller;

import java.util.List;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/** Actual Meddra association inputs; the shared suite asserts explicit HTTP 200/400 contracts. */
@EnabledIfEnvironmentVariable(
    named = "MEDDRA_LICENSE_KEY",
    matches = ".*\\S.*",
    disabledReason =
        "Requires genuine MedDRA credentials and independently reviewed licensed release data")
class SearchControllerMeddraHasAssociationInputValidationTests
    extends AbstractHasAssociationInputValidationTests {
  @Override
  protected QueryTestTerminology getTerminologyAccess() {
    return QueryTestTerminology.MEDDRA;
  }

  @Override
  protected String getAssociationCode() {
    return "RQ";
  }

  @Override
  protected String getAssociationName() {
    return "RQ";
  }

  @Override
  protected String getTargetCode() {
    return "10000647";
  }

  @Override
  protected String getTargetWord() {
    return "acute";
  }

  @Override
  protected List<String> getAssociationSelectors() {
    return List.of("RQ");
  }

  @Override
  protected List<String> getInvalidAssociationSelectors() {
    return List.of("__EVS_UNKNOWN_ASSOCIATION__", "rq", "R", "Q", "RQx", " RQ ", "", " ", "RQ*");
  }
}
