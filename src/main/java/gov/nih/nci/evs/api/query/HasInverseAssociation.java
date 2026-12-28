package gov.nih.nci.evs.api.query;

import static gov.nih.nci.evs.api.query.QueryValidation.getNamesByCode;

import gov.nih.nci.evs.api.model.IncludeParam;
import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.service.OpensearchQueryService;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;

/**
 * Matches concepts that another concept's association of the given type points to, optionally from
 * the given source: {@link HasAssociation} in the other direction. E.g. the subsets Cutaneous
 * Melanoma is in, which are the concepts its Concept_In_Subset associations point to.
 *
 * <p>A {@link HasRelationship} on the concept's {@code inverseAssociations}: see it for how
 * matching works. Each entry there mirrors another concept's association, with the same type, and
 * with that other concept as the entry's related concept. So the target here is the association's
 * source: the concept holding the association, not the one it points to.
 *
 * <p>The selector is required and must exactly equal a code or name from the searched terminology
 * metadata. Unknown selectors return HTTP 400. The target is an optional string; omitted/null means
 * any target, and an accepted nonmatching string returns an empty result.
 */
public final class HasInverseAssociation extends HasRelationship {

  /**
   * The concept document's list of inverse associations, mapped as nested so they can be searched.
   */
  private static final String INVERSE_ASSOCIATIONS_FIELD_NAME = "inverseAssociations";

  /** Instantiates an empty {@link HasInverseAssociation}. */
  public HasInverseAssociation() {
    // n/a
  }

  /**
   * Instantiates a {@link HasInverseAssociation} that matches concepts an association of the given
   * type points to, from any concept.
   *
   * @param association the association's type name or code
   */
  public HasInverseAssociation(final String association) {
    super(association);
  }

  /**
   * Instantiates a {@link HasInverseAssociation} that matches concepts an association of the given
   * type points to, from the given source.
   *
   * @param association the association's type name or code
   * @param source how the name or code of the concept the association must come from
   */
  public HasInverseAssociation(final String association, final String source) {
    super(association, source);
  }

  /**
   * Returns the name or code of the association's type, e.g. Concept_In_Subset (A8).
   *
   * @return the association name or code
   */
  @NotBlank
  public String getAssociation() {
    return getRelationshipType();
  }

  /**
   * Sets the name or code of the association's type, e.g. Concept_In_Subset (A8).
   *
   * @param association the association name or code
   */
  public void setAssociation(final String association) {
    setRelationshipType(association);
  }

  /**
   * Incoming edges retain the forward association's type, so reversing direction must use the same
   * selector catalog and reject the same unknown values.
   */
  @Override
  public void validate(final Terminology terminology, final OpensearchQueryService osQueryService)
      throws Exception {
    final Map<String, String> associationNameByCode =
        getNamesByCode(osQueryService.getAssociations(terminology, new IncludeParam("minimal")));

    final boolean isKnownAssociation =
        associationNameByCode.containsKey(getAssociation())
            || associationNameByCode.containsValue(getAssociation());
    if (!isKnownAssociation) {
      throw new UnknownAssociationException(
          getAssociation(),
          terminology.getTerminology() + " " + terminology.getVersion(),
          associationNameByCode);
    }
  }

  /* see superclass */
  @Override
  protected String getRelationshipListFieldName() {
    return INVERSE_ASSOCIATIONS_FIELD_NAME;
  }
}
