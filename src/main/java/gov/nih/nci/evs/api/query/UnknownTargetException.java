package gov.nih.nci.evs.api.query;

import gov.nih.nci.evs.api.model.Terminology;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Thrown when a hierarchy query names a target concept that no searched terminology has, by code or
 * by name. The message names the target and the terminologies searched, so the client can fix the
 * query; the query endpoint reports it as a bad request.
 */
public class UnknownTargetException extends IllegalArgumentException {

  /** The serial version UID. */
  private static final long serialVersionUID = 1L;

  /**
   * Instantiates an {@link UnknownTargetException}.
   *
   * @param target the target name or code the query named
   * @param terminologies the terminologies searched
   */
  public UnknownTargetException(final String target, final List<Terminology> terminologies) {
    super(
        "target: '"
            + target
            + "' matches no concept in "
            + getTerminologyList(terminologies)
            + "; give a concept code, or one lowercase word of a concept's name");
  }

  /**
   * Returns the terminologies as "terminology version", separated by commas, e.g. ncit 25.12e.
   *
   * @param terminologies the terminologies
   * @return the terminology list
   */
  private static String getTerminologyList(final List<Terminology> terminologies) {
    return terminologies.stream()
        .map(terminology -> terminology.getTerminology() + " " + terminology.getVersion())
        .collect(Collectors.joining(", "));
  }
}
