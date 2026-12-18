package gov.nih.nci.evs.api.query;

/**
 * Distinguishes an invalid selector from a valid query with no matches so the endpoint can return a
 * client error.
 */
public class InvalidAssociationSelectorException extends IllegalArgumentException {

  /** The serial version UID. */
  private static final long serialVersionUID = 1L;

  /**
   * Preserve the requested selector and terminology in the message so callers can correct it.
   *
   * @param association the association code or name requested
   * @param terminology the terminology searched, e.g. ncit 25.12e
   */
  public InvalidAssociationSelectorException(final String association, final String terminology) {
    super("association: '" + association + "' isn't an association of " + terminology);
  }
}
