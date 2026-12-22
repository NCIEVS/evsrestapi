package gov.nih.nci.evs.api.fhir.vcl;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/**
 * A VCL implicit value set URL: {@code http://fhir.org/VCL?v1=<percent-encoded expression>}. The
 * spec requires servers to percent-decode the expression before parsing it; this decodes it exactly
 * once, so an expression that a client encoded twice keeps its {@code %XX} sequences and fails to
 * parse rather than being silently accepted.
 */
public final class VclUrl {

  /** The base of every VCL implicit value set URL. */
  public static final String BASE_URL = "http://fhir.org/VCL";

  /** The query parameter holding the expression, for VCL version 1. */
  public static final String EXPRESSION_PARAMETER = "v1";

  /** Starts the query part of the URL. */
  private static final String QUERY_START = "?";

  /** Separates query parameters. */
  private static final String PARAMETER_SEPARATOR = "&";

  /** Separates a query parameter's name from its value. */
  private static final String NAME_VALUE_SEPARATOR = "=";

  /** A literal {@code +}, which is not a space in a VCL expression. */
  private static final String PLUS = "+";

  /** The percent-encoding of {@code +}, so form decoding keeps it as {@code +}. */
  private static final String ENCODED_PLUS = "%2B";

  /** Instantiates an empty {@link VclUrl}. */
  private VclUrl() {
    // static only
  }

  /**
   * Returns whether a value set URL is a VCL implicit value set URL.
   *
   * @param url the value set URL, e.g. from {@code $expand?url=}
   * @return true if it starts with {@value #BASE_URL}
   */
  public static boolean getIsVcl(final String url) {
    final boolean isBaseUrl = BASE_URL.equals(url);

    return isBaseUrl || (url != null && url.startsWith(BASE_URL + QUERY_START));
  }

  /**
   * Returns the decoded VCL expression from a VCL implicit value set URL.
   *
   * @param url the value set URL, e.g. {@code http://fhir.org/VCL?v1=concept%3C%3CC3224}
   * @return the expression, percent-decoded once, e.g. {@code concept<<C3224}
   * @throws InvalidVclException if the URL has no expression, has a parameter other than {@value
   *     #EXPRESSION_PARAMETER}, or isn't validly percent-encoded
   */
  public static String getExpression(final String url) {
    final boolean isVcl = getIsVcl(url);
    if (!isVcl) {
      throw new InvalidVclException("not a VCL URL; expected " + BASE_URL + "?v1=<expression>");
    }

    final List<String> parameters = getParameters(url);
    final List<String> unknownParameters =
        parameters.stream().filter(parameter -> !getIsExpression(parameter)).toList();
    final boolean hasUnknownParameters = !unknownParameters.isEmpty();
    if (hasUnknownParameters) {
      throw new InvalidVclException(
          "unknown VCL URL parameter "
              + unknownParameters
              + "; the only supported parameter is "
              + EXPRESSION_PARAMETER);
    }

    final boolean hasOneExpression = parameters.size() == 1;
    if (!hasOneExpression) {
      throw new InvalidVclException(
          "a VCL URL needs exactly one " + EXPRESSION_PARAMETER + "=<expression>");
    }

    final String encodedExpression =
        parameters.get(0).substring(EXPRESSION_PARAMETER.length() + NAME_VALUE_SEPARATOR.length());
    final boolean isEmpty = encodedExpression.isBlank();
    if (isEmpty) {
      throw new InvalidVclException("the VCL URL has an empty " + EXPRESSION_PARAMETER);
    }

    return getDecoded(encodedExpression);
  }

  /**
   * Returns the query parameters of a VCL URL, each as {@code name=value}, still encoded.
   *
   * @param url the VCL URL
   * @return the parameters, empty if there is no query
   */
  private static List<String> getParameters(final String url) {
    final String query = url.substring(Math.min(url.length(), (BASE_URL + QUERY_START).length()));
    final boolean hasQuery = !query.isEmpty();
    if (!hasQuery) {
      return List.of();
    }

    return Arrays.asList(query.split(PARAMETER_SEPARATOR, -1));
  }

  /**
   * Returns whether a query parameter is the expression parameter.
   *
   * @param parameter the parameter, {@code name=value}
   * @return true if its name is {@value #EXPRESSION_PARAMETER}
   */
  private static boolean getIsExpression(final String parameter) {
    return parameter.startsWith(EXPRESSION_PARAMETER + NAME_VALUE_SEPARATOR);
  }

  /**
   * Returns a percent-decoded expression. Unlike form decoding, {@code +} stays {@code +}.
   *
   * @param encodedExpression the expression as it appears in the URL
   * @return the decoded expression
   * @throws InvalidVclException if a {@code %} isn't followed by two hex digits
   */
  private static String getDecoded(final String encodedExpression) {
    try {
      return URLDecoder.decode(
          encodedExpression.replace(PLUS, ENCODED_PLUS), StandardCharsets.UTF_8);
    } catch (final IllegalArgumentException e) {
      throw new InvalidVclException(
          "the VCL expression isn't validly percent-encoded: " + e.getMessage());
    }
  }
}
