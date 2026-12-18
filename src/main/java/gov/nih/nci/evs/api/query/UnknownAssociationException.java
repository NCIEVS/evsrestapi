package gov.nih.nci.evs.api.query;

/**
 * Rejects an association edge name or code absent from the searched terminology so the endpoint
 * distinguishes invalid input from a valid query with no matching concepts.
 */
public class UnknownAssociationException extends IllegalArgumentException {

  /** The serial version UID. */
  private static final long serialVersionUID = 1L;

  /**
   * Preserve the requested selector and terminology in the message so callers can correct it.
   *
   * @param association the association code or name requested
   * @param terminology the terminology searched, e.g. ncit 25.12e
   */
  public UnknownAssociationException(final String association, final String terminology) {
    super("association: '" + association + "' isn't an association of " + terminology);
  }
}
