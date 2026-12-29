package gov.nih.nci.evs.api.fhir.R5;

import gov.nih.nci.evs.api.fhir.vcl.InvalidVclException;
import gov.nih.nci.evs.api.fhir.vcl.UnknownVclSystemException;
import gov.nih.nci.evs.api.fhir.vcl.UnsupportedVclException;
import gov.nih.nci.evs.api.fhir.vcl.VclExpression;
import gov.nih.nci.evs.api.fhir.vcl.VclOperator;
import gov.nih.nci.evs.api.fhir.vcl.VclSystem;
import gov.nih.nci.evs.api.model.Terminology;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import org.hl7.fhir.r5.model.Enumerations;
import org.hl7.fhir.r5.model.ValueSet;

/**
 * Converts a parsed VCL expression into an R5 {@link ValueSet} whose {@code compose} the existing
 * {@code $expand} code can expand. The expression tree maps onto compose like this:
 *
 * <ul>
 *   <li>a code, e.g. {@code C3224}: an include listing that concept
 *   <li>a filter, e.g. {@code concept<<C3224}: an include with that filter
 *   <li>{@code A;B}: one include per operand (a union)
 *   <li>{@code A,B}: one include holding every operand's filter (all must hold)
 *   <li>{@code A-B}: A's includes, with B's includes as excludes
 * </ul>
 *
 * <p>Each include carries the system and version written for its operands. A version that isn't
 * written stays empty until {@link #setLoadedVersions} fills in the newest loaded one. Only
 * hierarchy filters are supported: the {@code concept} property with {@code <<}, {@code <}, {@code
 * <!}, {@code >>} or {@code ~<<}, and {@code child = X} or {@code parent = X}. {@code ~<<} only
 * narrows, so it must be joined with {@code ,} to a filter that finds concepts: on its own it would
 * mean the whole code system.
 */
public final class VclComposeConverterR5 {

  /** The property hierarchy operators apply to. */
  private static final String CONCEPT_PROPERTY = "concept";

  /** The operators supported on the {@code concept} property. */
  private static final Set<VclOperator> HIERARCHY_OPERATORS =
      EnumSet.of(
          VclOperator.IS_A,
          VclOperator.DESCENDENT_OF,
          VclOperator.CHILD_OF,
          VclOperator.GENERALIZES,
          VclOperator.IS_NOT_A);

  /**
   * The properties supported with {@code =}: {@code child = X} finds X's parents and {@code parent
   * = X} finds X's children.
   */
  private static final Set<String> RELATIVE_PROPERTIES = Set.of("child", "parent");

  /** The error for a code system that isn't loaded. Doesn't list the loaded ones on purpose. */
  private static final String UNKNOWN_SYSTEM_MESSAGE =
      "system: '%s' isn't a code system of this server";

  /** Instantiates an empty {@link VclComposeConverterR5}. */
  private VclComposeConverterR5() {
    // static only
  }

  /**
   * Checks that every include and exclude names a loaded code system, and gives each one written
   * without a version the newest loaded version of its system. Versions are compared as strings, as
   * the expand version filters do.
   *
   * @param valueSet the value set from {@link #getValueSet}
   * @param terminologies the loaded terminologies
   * @throws UnknownVclSystemException if a code system isn't loaded
   */
  public static void setLoadedVersions(
      final ValueSet valueSet, final List<Terminology> terminologies) {
    final ValueSet.ValueSetComposeComponent compose = valueSet.getCompose();
    Stream.concat(compose.getInclude().stream(), compose.getExclude().stream())
        .forEach(conceptSet -> setLoadedVersion(conceptSet, terminologies));
  }

  /**
   * Checks that an include or exclude names a loaded code system, and gives it the newest loaded
   * version when none was written.
   *
   * @param conceptSet the include or exclude
   * @param terminologies the loaded terminologies
   */
  private static void setLoadedVersion(
      final ValueSet.ConceptSetComponent conceptSet, final List<Terminology> terminologies) {
    final List<String> loadedVersions =
        terminologies.stream()
            .filter(term -> term.getMetadata() != null)
            .filter(term -> conceptSet.getSystem().equals(term.getMetadata().getFhirUri()))
            .map(Terminology::getVersion)
            .filter(Objects::nonNull)
            .sorted(Comparator.reverseOrder())
            .toList();
    final boolean isLoadedSystem = !loadedVersions.isEmpty();
    if (!isLoadedSystem) {
      throw new UnknownVclSystemException(UNKNOWN_SYSTEM_MESSAGE.formatted(conceptSet.getSystem()));
    }

    if (!conceptSet.hasVersion()) {
      conceptSet.setVersion(loadedVersions.getFirst());
    }
  }

  /**
   * Returns a value set whose compose matches the expression.
   *
   * @param expression the parsed expression
   * @return an active value set with only a compose
   * @throws InvalidVclException if a code or filter has no code system
   * @throws UnsupportedVclException if the expression uses a filter or shape compose can't express
   */
  public static ValueSet getValueSet(final VclExpression expression) {
    final ValueSet valueSet = new ValueSet();
    valueSet.setStatus(Enumerations.PublicationStatus.ACTIVE);
    final ValueSet.ValueSetComposeComponent compose = valueSet.getCompose();

    switch (expression) {
      case VclExpression.Excluding excluding -> {
        getIncludes(excluding.included()).forEach(compose::addInclude);
        getIncludes(excluding.excluded()).forEach(compose::addExclude);
      }
      default -> getIncludes(expression).forEach(compose::addInclude);
    }

    return valueSet;
  }

  /**
   * Returns the includes whose union is the expression.
   *
   * @param expression the expression, without {@code -}
   * @return the includes
   */
  private static List<ValueSet.ConceptSetComponent> getIncludes(final VclExpression expression) {
    return switch (expression) {
      case VclExpression.Code code -> List.of(getCodeInclude(code));
      case VclExpression.Filter filter -> List.of(getFilterInclude(List.of(filter)));
      case VclExpression.AnyOf anyOf ->
          anyOf.operands().stream()
              .map(VclComposeConverterR5::getIncludes)
              .flatMap(List::stream)
              .toList();
      case VclExpression.AllOf allOf -> List.of(getFilterInclude(getFilters(allOf)));
      case VclExpression.Excluding excluding ->
          throw new UnsupportedVclException(
              "'-' is only supported once, around the whole expression, e.g. A-B");
    };
  }

  /**
   * Returns an include listing a single concept.
   *
   * @param code the code
   * @return the include
   */
  private static ValueSet.ConceptSetComponent getCodeInclude(final VclExpression.Code code) {
    final ValueSet.ConceptSetComponent include = getSystemInclude(code.system(), code.code());
    include.addConcept().setCode(code.code());
    return include;
  }

  /**
   * Returns an include holding every filter, so a concept must pass them all.
   *
   * @param filters the filters, one or more, all with the same system
   * @return the include
   */
  private static ValueSet.ConceptSetComponent getFilterInclude(
      final List<VclExpression.Filter> filters) {
    final VclExpression.Filter first = filters.getFirst();
    final ValueSet.ConceptSetComponent include =
        getSystemInclude(first.system(), getFilterText(first));
    final boolean isOnlyExclusions =
        filters.stream().allMatch(filter -> filter.operator() == VclOperator.IS_NOT_A);
    if (isOnlyExclusions) {
      throw new UnsupportedVclException(
          "'"
              + getFilterText(first)
              + "' needs a filter that finds concepts beside it, e.g. concept<<A,concept~<<B;"
              + " or remove a tree with A - concept<<B");
    }
    for (final VclExpression.Filter filter : filters) {
      checkFilter(filter);
      include
          .addFilter()
          .setProperty(filter.property())
          .setOp(Enumerations.FilterOperator.fromCode(filter.operator().getFhirCode()))
          .setValue(filter.value());
    }

    return include;
  }

  /**
   * Returns the operands of {@code A,B,...}, which must all be filters on one code system.
   *
   * @param allOf the expression
   * @return the filters
   */
  private static List<VclExpression.Filter> getFilters(final VclExpression.AllOf allOf) {
    final List<VclExpression.Filter> filters =
        allOf.operands().stream().map(VclComposeConverterR5::getConjunctionFilter).toList();
    final long systemCount = filters.stream().map(VclExpression.Filter::system).distinct().count();
    final boolean isOneSystem = systemCount == 1;
    if (!isOneSystem) {
      throw new UnsupportedVclException("',' only joins filters on the same code system");
    }

    return filters;
  }

  /**
   * Returns an operand of {@code A,B,...}, which must be a filter.
   *
   * @param operand the operand
   * @return the filter
   */
  private static VclExpression.Filter getConjunctionFilter(final VclExpression operand) {
    return switch (operand) {
      case VclExpression.Filter filter -> filter;
      default ->
          throw new UnsupportedVclException(
              "',' only joins filters, e.g. concept<<A,concept~<<B; not codes or bracketed"
                  + " groups");
    };
  }

  /**
   * Returns an include for a code system, rejecting a missing one.
   *
   * @param system the code system, or null if none was written
   * @param operand the operand it applies to, named in the error
   * @return the include, with its system and any version set
   */
  private static ValueSet.ConceptSetComponent getSystemInclude(
      final VclSystem system, final String operand) {
    final boolean hasSystem = system != null;
    if (!hasSystem) {
      throw new InvalidVclException(
          "no code system is given for '"
              + operand
              + "'; write one in brackets in front of it, e.g. (uri)"
              + operand);
    }

    final ValueSet.ConceptSetComponent include = new ValueSet.ConceptSetComponent();
    include.setSystem(system.uri());
    final boolean hasVersion = system.version() != null;
    if (hasVersion) {
      include.setVersion(system.version());
    }

    return include;
  }

  /**
   * Rejects a filter that isn't a supported hierarchy filter.
   *
   * @param filter the filter
   */
  private static void checkFilter(final VclExpression.Filter filter) {
    final boolean isHierarchyFilter =
        CONCEPT_PROPERTY.equals(filter.property())
            && HIERARCHY_OPERATORS.contains(filter.operator());
    final boolean isRelativeFilter =
        filter.operator() == VclOperator.EQUALS && RELATIVE_PROPERTIES.contains(filter.property());
    final boolean isSupported = isHierarchyFilter || isRelativeFilter;
    if (!isSupported) {
      throw new UnsupportedVclException(
          "'"
              + getFilterText(filter)
              + "' isn't supported; supported filters are concept<<X, concept<X, concept<!X,"
              + " concept>>X, concept~<<X, child=X and parent=X");
    }
  }

  /**
   * Returns a filter as VCL text, for error messages.
   *
   * @param filter the filter
   * @return the text, e.g. {@code concept<<C3224}
   */
  private static String getFilterText(final VclExpression.Filter filter) {
    return filter.property() + filter.operator().getSymbol() + filter.value();
  }
}
