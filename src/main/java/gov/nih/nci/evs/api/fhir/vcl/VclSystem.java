package gov.nih.nci.evs.api.fhir.vcl;

import java.util.Objects;

/**
 * The code system a VCL sub-expression applies to, written {@code (uri)} or {@code (uri|version)}
 * in front of it, e.g. {@code (http://ncicb.nci.nih.gov/xml/owl/EVS/Thesaurus.owl|25.12e)}.
 *
 * @param uri the code system URI
 * @param version the code system version, or null for none
 */
public record VclSystem(String uri, String version) {

  /** Separates the URI from the version in the grammar's URI token. */
  private static final String VERSION_SEPARATOR = "|";

  /**
   * Instantiates a {@link VclSystem}.
   *
   * @param uri the code system URI
   * @param version the code system version, or null for none
   */
  public VclSystem {
    Objects.requireNonNull(uri, "uri");
  }

  /**
   * Returns the system written by a URI token, splitting off a version after {@code |}.
   *
   * @param uriToken the URI token text, e.g. {@code http://example.org|1.0}
   * @return the system
   */
  public static VclSystem getSystem(final String uriToken) {
    final int versionSeparatorIndex = uriToken.indexOf(VERSION_SEPARATOR);
    final boolean hasVersion = versionSeparatorIndex >= 0;
    if (!hasVersion) {
      return new VclSystem(uriToken, null);
    }

    return new VclSystem(
        uriToken.substring(0, versionSeparatorIndex),
        uriToken.substring(versionSeparatorIndex + VERSION_SEPARATOR.length()));
  }
}
