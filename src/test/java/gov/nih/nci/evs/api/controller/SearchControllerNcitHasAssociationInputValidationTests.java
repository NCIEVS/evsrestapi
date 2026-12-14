package gov.nih.nci.evs.api.controller;

import java.util.List;

/** Actual Ncit association inputs; the shared suite asserts explicit HTTP 200/400 contracts. */
class SearchControllerNcitHasAssociationInputValidationTests
    extends AbstractHasAssociationInputValidationTests {
  @Override
  protected QueryTestTerminology getTerminologyAccess() {
    return QueryTestTerminology.NCIT;
  }

  @Override
  protected String getAssociationCode() {
    return "A14";
  }

  @Override
  protected String getAssociationName() {
    return "Neoplasm_Has_Special_Category";
  }

  @Override
  protected String getTargetCode() {
    return "C9292";
  }

  @Override
  protected String getTargetWord() {
    return "solid";
  }

  @Override
  protected List<String> getAssociationSelectors() {
    return List.of("A14", "Neoplasm_Has_Special_Category");
  }

  @Override
  protected List<String> getInvalidAssociationSelectors() {
    return List.of(
        "__EVS_UNKNOWN_ASSOCIATION__",
        "neoplasm_has_special_category",
        "Neoplasm_Has_Special_Categor",
        "eoplasm_Has_Special_Category",
        "Neoplasm_Has_Special_Categoryx",
        " Neoplasm_Has_Special_Category ",
        "",
        " ",
        "Neoplasm_Has_Special_Category*");
  }
}
