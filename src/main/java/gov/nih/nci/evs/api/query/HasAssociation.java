package gov.nih.nci.evs.api.query;

import static gov.nih.nci.evs.api.query.QueryValidation.getNamesByCode;

import gov.nih.nci.evs.api.model.IncludeParam;
import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.service.OpensearchQueryService;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;

/**
 * Matches concepts that have an association of the given type, optionally pointing to the given
 * target, e.g. concepts in a subset of the CTRP Terminology. A {@link HasRelationship} on the
 * concept's {@code associations}: see it for how matching works.
 *
 * <p>The selector is required and must exactly equal a code or name from the searched terminology
 * metadata. Unknown selectors return HTTP 400. The target is an optional string; omitted/null means
 * any target, and an accepted nonmatching string returns an empty result.
 */
public final class HasAssociation extends HasRelationship {

  /** The concept document's list of associations, mapped as nested so they can be searched. */
  private static final String ASSOCIATIONS_FIELD_NAME = "associations";

  /** Instantiates an empty {@link HasAssociation}. */
  public HasAssociation() {
    // n/a
  }

  /**
   * Instantiates a {@link HasAssociation} that matches an association of the given type, pointing
   * to any concept.
   *
   * @param association the association's type name or code
   */
  public HasAssociation(final String association) {
    super(association);
  }

  /**
   * Instantiates a {@link HasAssociation} that matches an association of the given type pointing to
   * the target.
   *
   * @param association the association's type name or code
   * @param target how the name or code of the concept the association must point to
   */
  public HasAssociation(final String association, final String target) {
    super(association, target);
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

  /** Check metadata so an unknown selector is rejected even when no concepts would match it. */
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
    return ASSOCIATIONS_FIELD_NAME;
  }
}
