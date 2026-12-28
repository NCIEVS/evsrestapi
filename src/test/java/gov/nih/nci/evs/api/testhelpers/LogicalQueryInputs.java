package gov.nih.nci.evs.api.testhelpers;

import gov.nih.nci.evs.api.query.And;
import gov.nih.nci.evs.api.query.EvsQuery;
import gov.nih.nci.evs.api.query.Exact;
import gov.nih.nci.evs.api.query.Not;
import gov.nih.nci.evs.api.query.Or;
import java.util.Arrays;
import java.util.List;

/** Build valid Boolean trees without duplicating the leaves' string and JSON input domains. */
public final class LogicalQueryInputs {
  private LogicalQueryInputs() {}

  public static EvsQuery getAnd(final EvsQuery... children) {
    return new And(List.of(children));
  }

  public static EvsQuery getOr(final EvsQuery... children) {
    return new Or(List.of(children));
  }

  public static EvsQuery getNot(final EvsQuery child) {
    return new Not(child);
  }

  public static EvsQuery getCodes(final String... codes) {
    return new Or(Arrays.stream(codes).map(code -> (EvsQuery) new Exact(code)).toList());
  }

  /** Both sibling positions matter: visiting only the first or last child is insufficient. */
  public enum Context {
    AND_FIRST {
      @Override
      public EvsQuery getQuery(final EvsQuery child) {
        return getAnd(child, new Exact("C12971"));
      }
    },
    AND_LAST {
      @Override
      public EvsQuery getQuery(final EvsQuery child) {
        return getAnd(new Exact("C12971"), child);
      }
    },
    OR_FIRST {
      @Override
      public EvsQuery getQuery(final EvsQuery child) {
        return getOr(child, new Exact("C12971"));
      }
    },
    OR_LAST {
      @Override
      public EvsQuery getQuery(final EvsQuery child) {
        return getOr(new Exact("C12971"), child);
      }
    },
    NOT {
      @Override
      public EvsQuery getQuery(final EvsQuery child) {
        return getNot(child);
      }
    },
    MIXED {
      @Override
      public EvsQuery getQuery(final EvsQuery child) {
        return getAnd(new Exact("C12971"), getOr(new Exact("C12971"), getNot(child)));
      }
    };

    public abstract EvsQuery getQuery(EvsQuery child);
  }
}
