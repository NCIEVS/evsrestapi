package gov.nih.nci.evs.api.fhir.vcl;

/**
 * Thrown when a VCL expression names a code system that isn't loaded, so the endpoint can answer
 * HTTP 400 with an OperationOutcome of type {@code not-found}. The message names the system but
 * doesn't list the loaded ones.
 */
public class UnknownVclSystemException extends IllegalArgumentException {

  /** The serial version UID. */
  private static final long serialVersionUID = 1L;

  /**
   * Instantiates an {@link UnknownVclSystemException}.
   *
   * @param message the message naming the unknown system
   */
  public UnknownVclSystemException(final String message) {
    super(message);
  }
}
