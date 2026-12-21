package gov.nih.nci.evs.api.query;

import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.IncludeParam;
import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.service.OpensearchQueryService;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.apache.lucene.search.join.ScoreMode;
import org.opensearch.data.core.OpenSearchOperations;
import org.opensearch.index.query.BoolQueryBuilder;
import org.opensearch.index.query.QueryBuilder;
import org.opensearch.index.query.QueryBuilders;

/**
 * The leaf {@link QualifierCondition}: a qualifier a property must have for {@link HasProperty} to
 * match, e.g. a GO_Annotation whose go-evi (P389) is "TAS". The qualifier's type and value must
 * match on the same qualifier entry, of the same property entry.
 *
 * <p>The selector must be nonblank and exactly match a code or name in the searched terminology's
 * qualifier metadata. Targets are literal values; omission/null means any value for that qualifier.
 *
 * <p>Built into the property's query rather than run as a separate search: qualifiers are in the
 * concept's own document, and a separate search would only say which concepts have the qualifier,
 * not which property it's on.
 */
public final class PropertyQualifier implements QualifierCondition {

  /** A qualifier entry's type name, e.g. "go-evi", under the qualifier list field. */
  private static final String TYPE_NAME_FIELD = "type";

  /** A qualifier entry's type code, e.g. "P389", under the qualifier list field. */
  private static final String TYPE_CODE_FIELD = "code";

  /** A qualifier entry's value, e.g. "TAS", under the qualifier list field. */
  private static final String VALUE_FIELD = "value";

  /** Separates the qualifier list field from a qualifier entry's field. */
  private static final String ENTRY_FIELD_SEPARATOR = ".";

  /** The qualifier's type name or code, e.g. "go-evi" or "P389". */
  @NotBlank private String qualifier;

  /** The qualifier's value, or null to match any value. */
  private String target;

  /** Instantiates an empty {@link PropertyQualifier}. */
  public PropertyQualifier() {
    // n/a
  }

  /**
   * Instantiates a {@link PropertyQualifier} that matches a qualifier of the given type, with any
   * value.
   *
   * @param qualifier the qualifier's type name or code
   */
  public PropertyQualifier(final String qualifier) {
    this.qualifier = Objects.requireNonNull(qualifier, "qualifier");
    this.target = null;
  }

  /**
   * Instantiates a {@link PropertyQualifier} that matches a qualifier of the given type with the
   * given value.
   *
   * @param qualifier the qualifier's type name or code
   * @param target the qualifier's value
   */
  public PropertyQualifier(final String qualifier, final String target) {
    this.qualifier = Objects.requireNonNull(qualifier, "qualifier");
    this.target = Objects.requireNonNull(target, "target");
  }

  /**
   * Returns the qualifier's type name or code.
   *
   * @return the type name or code
   */
  public String getQualifier() {
    return qualifier;
  }

  /**
   * Sets the qualifier's type name or code.
   *
   * @param qualifier the type name or code
   */
  public void setQualifier(final String qualifier) {
    this.qualifier = qualifier;
  }

  /**
   * Returns the qualifier's value.
   *
   * @return the value, or null to match any value
   */
  public String getTarget() {
    return target;
  }

  /**
   * Sets the qualifier's value.
   *
   * @param target the value, or null to match any value
   */
  public void setTarget(final String target) {
    this.target = target;
  }

  @Override
  public void validate(final Terminology terminology, final OpensearchQueryService osQueryService)
      throws Exception {
    final Map<String, String> qualifierNameByCode =
        osQueryService.getQualifiers(terminology, new IncludeParam("minimal")).stream()
            .collect(
                Collectors.toMap(
                    Concept::getCode, Concept::getName, (first, second) -> first, TreeMap::new));
    final boolean isKnownQualifier =
        qualifierNameByCode.containsKey(qualifier) || qualifierNameByCode.containsValue(qualifier);
    if (!isKnownQualifier) {
      throw new UnknownQualifierException(
          qualifier,
          terminology.getTerminology() + " " + terminology.getVersion(),
          qualifierNameByCode);
    }
  }

  /**
   * Returns a query matching property entries with at least one qualifier entry matching this
   * qualifier. Runs inside the query over the property entries.
   *
   * @param qualifierListField the property entry's list of qualifiers, mapped as nested
   * @param operations the OpenSearch operations
   * @param terminologies the terminologies being searched
   * @return the query
   */
  @Override
  public QueryBuilder getPropertiesMatching(
      final String qualifierListField,
      final OpenSearchOperations operations,
      final List<Terminology> terminologies) {
    final NameOrCodeMatch typeMatch =
        new NameOrCodeMatch(
            getEntryFieldName(qualifierListField, TYPE_NAME_FIELD),
            getEntryFieldName(qualifierListField, TYPE_CODE_FIELD),
            Set.of(qualifier));
    final BoolQueryBuilder entryConditions =
        QueryBuilders.boolQuery().must(typeMatch.fetchOpenSearchQuery(operations, terminologies));

    final boolean hasValue = target != null;
    if (hasValue) {
      final MatchAnyOf qualifierValueMatch =
          new MatchAnyOf(getEntryFieldName(qualifierListField, VALUE_FIELD), Set.of(target));
      entryConditions.must(qualifierValueMatch.fetchOpenSearchQuery(operations, terminologies));
    }

    return QueryBuilders.nestedQuery(qualifierListField, entryConditions, ScoreMode.None);
  }

  /**
   * Returns the full name of a qualifier entry's field.
   *
   * @param qualifierListField the property entry's list of qualifiers
   * @param entryField the field within a qualifier entry
   * @return the field name
   */
  private static String getEntryFieldName(
      final String qualifierListField, final String entryField) {
    return qualifierListField + ENTRY_FIELD_SEPARATOR + entryField;
  }
}
