package gov.nih.nci.evs.api.query;

/** An association selector is unknown by both code and name in the searched terminology. */
public class UnknownAssociationException extends IllegalArgumentException {

  /** The serial version UID. */
  private static final long serialVersionUID = 1L;

  /**
   * Instantiates an {@link UnknownAssociationException}.
   *
   * @param association the association code or name requested
   * @param terminology the terminology searched, e.g. ncit 25.12e
   */
  public UnknownAssociationException(final String association, final String terminology) {
    super("association: '" + association + "' isn't an association of " + terminology);
  }
}
