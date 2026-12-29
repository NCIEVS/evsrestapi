package gov.nih.nci.evs.api.query;

/** Identifies an unsupported terminology choice so the endpoint can return a client error. */
public class UnsupportedSubsetMembershipException extends IllegalArgumentException {

  private static final long serialVersionUID = 1L;

  /**
   * Keep unsupported membership distinct from unexpected argument failures during query building.
   */
  public UnsupportedSubsetMembershipException() {
    super("No searched terminology has a subset membership association (metadata subsetMember)");
  }
}
