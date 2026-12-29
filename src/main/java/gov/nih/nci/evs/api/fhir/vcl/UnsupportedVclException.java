package gov.nih.nci.evs.api.fhir.vcl;

/**
 * Thrown when a VCL expression is valid but uses something EVS doesn't support yet, so the endpoint
 * can answer HTTP 400 with an OperationOutcome of type {@code not-supported}.
 */
public class UnsupportedVclException extends IllegalArgumentException {

  /** The serial version UID. */
  private static final long serialVersionUID = 1L;

  /**
   * Instantiates an {@link UnsupportedVclException}.
   *
   * @param message the message naming what isn't supported
   */
  public UnsupportedVclException(final String message) {
    super(message);
  }
}
