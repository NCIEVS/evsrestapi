package gov.nih.nci.evs.api.query;

import static gov.nih.nci.evs.api.query.QueryValidation.getUnknownSelectorMessage;

import java.util.Map;
import java.util.Set;

/**
 * Thrown when a query names a role the searched terminology doesn't have, by code or by name. The
 * message names the role and lists the terminology's roles, so the client can fix the query; the
 * query endpoint reports it as a bad request.
 */
public class UnknownRoleException extends IllegalArgumentException {

  /** The serial version UID. */
  private static final long serialVersionUID = 1L;

  /**
   * Instantiates an {@link UnknownRoleException}.
   *
   * @param role the role the query named
   * @param terminology the terminology searched, e.g. ncit 25.12e
   * @param roleNameByCode the terminology's roles, each code with its name
   */
  public UnknownRoleException(
      final String role, final String terminology, final Map<String, String> roleNameByCode) {
    super(
        getUnknownSelectorMessage(
            "role: '%s' isn't a role of %s; its roles are %s",
            role, terminology, roleNameByCode, Set.of()));
  }
}
