package gov.nih.nci.evs.api.query;

import static gov.nih.nci.evs.api.query.RawBoolQueries.getAnyOfQuery;

import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.model.TerminologyMetadata;
import jakarta.validation.constraints.NotNull;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.opensearch.data.core.OpenSearchOperations;
import org.opensearch.index.query.QueryBuilder;

/**
 * Matches concepts that are members of the given subset, e.g. every concept in CDISC SDTM
 * Terminology (C66830). A subset is itself a concept, and membership is an association from the
 * member to the subset: in NCIt, Concept_In_Subset (A8). So this is a {@link HasAssociation} whose
 * type is the terminology's membership association, read from {@link
 * TerminologyMetadata#getSubsetMember}.
 *
 * <p>The subset is given by its code or name, like any relationship's target.
 *
 * <p>This node only checks stored membership associations. CDISC grouper filtering is outside its
 * scope: unlike the legacy search's {@code subset} parameter, it does not restrict a grouper's
 * members to concepts named "CDISC ...". A separate filter may add that behavior later.
 *
 * <p>Subset combinations are deferred to the logical nodes ({@link And}, {@link Or}, and {@link
 * Not}); this node takes one subset target.
 */
public final class InSubset extends EvsQuery {

  /** The subset's code or name. */
  @NotNull private String target;

  /** Instantiates an empty {@link InSubset}. */
  public InSubset() {
    // n/a
  }

  /**
   * Instantiates an {@link InSubset} that matches members of the subset.
   *
   * @param target the subset's code or name
   */
  public InSubset(final String target) {
    this.target = Objects.requireNonNull(target, "target");
  }

  /**
   * Returns the subset's code or name.
   *
   * @return the subset code or name
   */
  public String getTarget() {
    return target;
  }

  /**
   * Sets the subset's code or name.
   *
   * @param target the subset code or name
   */
  public void setTarget(final String target) {
    this.target = target;
  }

  /**
   * Returns the query matching members of the subset. The association types marking membership
   * (e.g. A8) are gathered across every searched terminology, and a concept is a member through any
   * of them.
   *
   * @param operations the OpenSearch operations
   * @param terminologies the terminologies being searched
   * @return the query builder
   * @throws IllegalArgumentException if no terminology has a subset membership association
   */
  @Override
  public QueryBuilder fetchOpenSearchQuery(
      final OpenSearchOperations operations, final List<Terminology> terminologies) {
    final List<QueryBuilder> memberships =
        getMembershipTypeNamesOrCodes(terminologies).stream()
            .map(
                membershipType ->
                    new HasAssociation(membershipType, target)
                        .fetchOpenSearchQuery(operations, terminologies))
            .toList();

    return getAnyOfQuery(memberships);
  }

  /**
   * Returns every searched terminology's subset membership associations. Fails when there are none,
   * since nothing could match.
   *
   * @param terminologies the terminologies being searched
   * @return the membership association names or codes
   * @throws IllegalArgumentException if no terminology has a subset membership association
   */
  private static Set<String> getMembershipTypeNamesOrCodes(final List<Terminology> terminologies) {
    final Set<String> membershipTypeNamesOrCodes = new HashSet<>();
    for (final Terminology terminology : terminologies) {
      final boolean hasMetadata = terminology.getMetadata() != null;
      if (hasMetadata) {
        membershipTypeNamesOrCodes.addAll(terminology.getMetadata().getSubsetMember());
      }
    }

    final boolean hasMembershipType = !membershipTypeNamesOrCodes.isEmpty();
    if (!hasMembershipType) {
      throw new IllegalArgumentException(
          "No searched terminology has a subset membership association (metadata subsetMember)");
    }

    return Set.copyOf(membershipTypeNamesOrCodes);
  }
}
