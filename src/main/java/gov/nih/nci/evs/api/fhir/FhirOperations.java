package gov.nih.nci.evs.api.fhir;

/**
 * FHIR terminology operation names shared by the R4 and R5 providers. Defined locally so the
 * application does not depend on the HAPI JPA server modules (and their Hibernate/JDBC stack).
 */
public final class FhirOperations {

  /** The $expand operation. */
  public static final String OPERATION_EXPAND = "$expand";

  /** The $lookup operation. */
  public static final String OPERATION_LOOKUP = "$lookup";

  /** The $subsumes operation. */
  public static final String OPERATION_SUBSUMES = "$subsumes";

  /** The $translate operation. */
  public static final String OPERATION_TRANSLATE = "$translate";

  /** The $validate-code operation. */
  public static final String OPERATION_VALIDATE_CODE = "$validate-code";

  /** Instantiates an empty {@link FhirOperations}. */
  private FhirOperations() {
    // n/a
  }
}
