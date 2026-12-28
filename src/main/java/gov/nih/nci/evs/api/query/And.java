package gov.nih.nci.evs.api.query;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.service.OpensearchQueryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.List;
import org.opensearch.data.core.OpenSearchOperations;
import org.opensearch.index.query.BoolQueryBuilder;
import org.opensearch.index.query.QueryBuilder;
import org.opensearch.index.query.QueryBuilders;

/** Matches concepts that every child query matches. An empty children list matches everything. */
public class And extends EvsQuery {

  /**
   * Keep empty arrays in JSON: omitting them would turn a valid constant query into an invalid
   * missing-field request.
   */
  @JsonInclude(Include.ALWAYS)
  @NotNull
  private List<@NotNull @Valid EvsQuery> children;

  /** Instantiates an empty {@link And}. */
  public And() {
    // n/a
  }

  /**
   * Instantiates an {@link And}.
   *
   * @param children the queries that must all match
   */
  public And(final List<EvsQuery> children) {
    this.children = new ArrayList<>(children);
  }

  /**
   * Returns the queries that must all match.
   *
   * @return the children
   */
  public List<EvsQuery> getChildren() {
    return children;
  }

  /**
   * Sets the queries that must all match.
   *
   * @param children the children
   */
  public void setChildren(final List<EvsQuery> children) {
    this.children = children;
  }

  @Override
  public void validate(final Terminology terminology, final OpensearchQueryService osQueryService)
      throws Exception {
    for (final EvsQuery child : children) {
      child.validate(terminology, osQueryService);
    }
  }

  /* see superclass */
  @Override
  public int getDepth() {
    int deepestChildDepth = 0;
    for (final EvsQuery child : getChildren()) {
      deepestChildDepth = Math.max(deepestChildDepth, child.getDepth());
    }
    return deepestChildDepth + 1;
  }

  /* see superclass */
  @Override
  public QueryBuilder fetchOpenSearchQuery(
      final OpenSearchOperations operations, final List<Terminology> terminologies) {
    final BoolQueryBuilder allChildrenQuery = QueryBuilders.boolQuery();
    children.forEach(
        child -> allChildrenQuery.must(child.fetchOpenSearchQuery(operations, terminologies)));
    return allChildrenQuery;
  }
}
