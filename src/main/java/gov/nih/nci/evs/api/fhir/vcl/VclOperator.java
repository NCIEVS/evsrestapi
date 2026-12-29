package gov.nih.nci.evs.api.fhir.vcl;

/**
 * A VCL filter operator: the symbol written in the expression and the FHIR ValueSet filter operator
 * it stands for. The parser accepts every operator in the grammar; which ones a request may use is
 * decided when the expression is translated.
 */
public enum VclOperator {

  /** {@code =}: the property has the value. */
  EQUALS("=", "="),

  /** {@code <<}: the code and all its descendants. */
  IS_A("<<", "is-a"),

  /** {@code <}: all descendants of the code, not the code itself. */
  DESCENDENT_OF("<", "descendent-of"),

  /** {@code ~<<}: codes that are neither the code nor below it. */
  IS_NOT_A("~<<", "is-not-a"),

  /** {@code /}: the property matches the regular expression. */
  REGEX("/", "regex"),

  /** {@code ^}: the property value is in the code list, value set, or filter list. */
  IN("^", "in"),

  /** {@code ~^}: the property value is not in the code list, value set, or filter list. */
  NOT_IN("~^", "not-in"),

  /** {@code >>}: the code and all its ancestors. */
  GENERALIZES(">>", "generalizes"),

  /** {@code <!}: the direct children of the code. */
  CHILD_OF("<!", "child-of"),

  /** {@code !!<}: descendants of the code that have no children. */
  DESCENDENT_LEAF("!!<", "descendent-leaf"),

  /** {@code ?}: the property has (true) or lacks (false) a value. */
  EXISTS("?", "exists");

  /** The symbol written in a VCL expression, e.g. {@code <<}. */
  private final String symbol;

  /** The FHIR ValueSet filter operator code, e.g. {@code is-a}. */
  private final String fhirCode;

  /**
   * Instantiates a {@link VclOperator}.
   *
   * @param symbol the VCL symbol
   * @param fhirCode the FHIR filter operator code
   */
  VclOperator(final String symbol, final String fhirCode) {
    this.symbol = symbol;
    this.fhirCode = fhirCode;
  }

  /**
   * Returns the symbol written in a VCL expression.
   *
   * @return the symbol, e.g. {@code <<}
   */
  public String getSymbol() {
    return symbol;
  }

  /**
   * Returns the FHIR ValueSet filter operator code.
   *
   * @return the FHIR code, e.g. {@code is-a}
   */
  public String getFhirCode() {
    return fhirCode;
  }
}
