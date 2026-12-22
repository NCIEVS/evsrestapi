package gov.nih.nci.evs.api.fhir.vcl;

/**
 * Thrown when a VCL URL or expression is malformed, so the endpoint can answer HTTP 400 with an
 * OperationOutcome of type {@code invalid} that names the problem.
 */
public class InvalidVclException extends IllegalArgumentException {

  /** The serial version UID. */
  private static final long serialVersionUID = 1L;

  /** Marks an error that isn't tied to a character position, e.g. a missing expression. */
  public static final int NO_POSITION = -1;

  /** The 0-based character position of the error in the expression, or {@link #NO_POSITION}. */
  private final int position;

  /**
   * Instantiates an {@link InvalidVclException} not tied to a position.
   *
   * @param message the message naming the problem
   */
  public InvalidVclException(final String message) {
    this(message, NO_POSITION);
  }

  /**
   * Instantiates an {@link InvalidVclException} at a position in the expression.
   *
   * @param message the message naming the problem
   * @param position the 0-based character position of the error
   */
  public InvalidVclException(final String message, final int position) {
    super(message);
    this.position = position;
  }

  /**
   * Returns the 0-based character position of the error in the expression.
   *
   * @return the position, or {@link #NO_POSITION}
   */
  public int getPosition() {
    return position;
  }
}
