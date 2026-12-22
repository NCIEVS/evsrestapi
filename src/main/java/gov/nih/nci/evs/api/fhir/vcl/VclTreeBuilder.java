package gov.nih.nci.evs.api.fhir.vcl;

import gov.nih.nci.evs.api.fhir.vcl.antlr.VCLParser;
import gov.nih.nci.evs.api.fhir.vcl.antlr.VCLParser.CodeContext;
import gov.nih.nci.evs.api.fhir.vcl.antlr.VCLParser.ExprContext;
import gov.nih.nci.evs.api.fhir.vcl.antlr.VCLParser.FilterContext;
import gov.nih.nci.evs.api.fhir.vcl.antlr.VCLParser.SimpleExprContext;
import gov.nih.nci.evs.api.fhir.vcl.antlr.VCLParser.SubExprContext;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Builds a {@link VclExpression} from the generated ANTLR parse tree. Walks the tree directly,
 * passing the system down from each {@code (system)} prefix, rather than implementing the generated
 * visitor, because the system is an argument the visitor methods can't take.
 */
final class VclTreeBuilder {

  /** The operator each filter operator token stands for. */
  private static final Map<Integer, VclOperator> OPERATOR_BY_TOKEN_TYPE =
      Map.ofEntries(
          Map.entry(VCLParser.EQ, VclOperator.EQUALS),
          Map.entry(VCLParser.IS_A, VclOperator.IS_A),
          Map.entry(VCLParser.DESC_OF, VclOperator.DESCENDENT_OF),
          Map.entry(VCLParser.IS_NOT_A, VclOperator.IS_NOT_A),
          Map.entry(VCLParser.REGEX, VclOperator.REGEX),
          Map.entry(VCLParser.IN, VclOperator.IN),
          Map.entry(VCLParser.NOT_IN, VclOperator.NOT_IN),
          Map.entry(VCLParser.GENERALIZES, VclOperator.GENERALIZES),
          Map.entry(VCLParser.CHILD_OF, VclOperator.CHILD_OF),
          Map.entry(VCLParser.DESC_LEAF, VclOperator.DESCENDENT_LEAF),
          Map.entry(VCLParser.EXISTS, VclOperator.EXISTS));

  /** The first child of a token type, when a rule has at most one. */
  private static final int FIRST = 0;

  /** Matches an escaped quote or backslash inside a quoted value. */
  private static final String ESCAPED_CHARACTER = "\\\\([\"\\\\])";

  /** Replaces an escape sequence with the character it escapes. */
  private static final String UNESCAPED_CHARACTER = "$1";

  /** The length of the double quote around a quoted value. */
  private static final int QUOTE_LENGTH = 1;

  /**
   * Returns the expression for an {@code expr}: a single sub-expression, or several joined by
   * {@code ,}, {@code ;} or {@code -}.
   *
   * @param expr the parse tree node
   * @param system the system written above it, or null
   * @return the expression
   */
  VclExpression getExpression(final ExprContext expr, final VclSystem system) {
    final VclExpression first = getSubExpression(expr.subExpr(), system);

    final boolean isConjunction = expr.conjunction() != null;
    if (isConjunction) {
      return new VclExpression.AllOf(getOperands(first, expr.conjunction().subExpr(), system));
    }

    final boolean isDisjunction = expr.disjunction() != null;
    if (isDisjunction) {
      return new VclExpression.AnyOf(getOperands(first, expr.disjunction().subExpr(), system));
    }

    final boolean isExclusion = expr.exclusion() != null;
    if (isExclusion) {
      return new VclExpression.Excluding(
          first, getSubExpression(expr.exclusion().subExpr(), system));
    }

    return first;
  }

  /**
   * Returns the first operand followed by the rest, in order.
   *
   * @param first the first operand, already built
   * @param rest the remaining sub-expressions
   * @param system the system written above them, or null
   * @return the operands
   */
  private List<VclExpression> getOperands(
      final VclExpression first, final List<SubExprContext> rest, final VclSystem system) {
    return Stream.concat(
            Stream.of(first), rest.stream().map(subExpr -> getSubExpression(subExpr, system)))
        .toList();
  }

  /**
   * Returns the expression for a {@code subExpr}, applying its {@code (system)} prefix, if any, to
   * everything inside it.
   *
   * @param subExpr the parse tree node
   * @param inheritedSystem the system written above it, or null
   * @return the expression
   */
  private VclExpression getSubExpression(
      final SubExprContext subExpr, final VclSystem inheritedSystem) {
    final boolean hasOwnSystem = subExpr.systemUri() != null;
    final VclSystem system =
        hasOwnSystem ? VclSystem.getSystem(subExpr.systemUri().URI().getText()) : inheritedSystem;

    final boolean isBracketed = subExpr.expr() != null;
    if (isBracketed) {
      return getExpression(subExpr.expr(), system);
    }

    return getSimpleExpression(subExpr.simpleExpr(), system);
  }

  /**
   * Returns the expression for a {@code simpleExpr}: a code or a filter.
   *
   * @param simpleExpr the parse tree node
   * @param system the system that applies, or null
   * @return the expression
   */
  private VclExpression getSimpleExpression(
      final SimpleExprContext simpleExpr, final VclSystem system) {
    final boolean isAllCodes = simpleExpr.STAR() != null;
    if (isAllCodes) {
      throw new UnsupportedVclException("'*' (all codes) isn't supported");
    }

    final boolean isValueSetInclude = simpleExpr.includeVs() != null;
    if (isValueSetInclude) {
      throw new UnsupportedVclException("'^' value set includes aren't supported");
    }

    final boolean isCode = simpleExpr.code() != null;
    if (isCode) {
      return new VclExpression.Code(system, getCodeText(simpleExpr.code()));
    }

    return getFilter(simpleExpr.filter(), system);
  }

  /**
   * Returns the expression for a {@code filter}: {@code property operator value}.
   *
   * @param filter the parse tree node
   * @param system the system that applies, or null
   * @return the filter
   */
  private VclExpression getFilter(final FilterContext filter, final VclSystem system) {
    final boolean isOf = filter.DOT() != null;
    if (isOf) {
      throw new UnsupportedVclException("'.' (of) filters aren't supported");
    }

    return new VclExpression.Filter(
        system, getCodeText(filter.property().code()), getOperator(filter), getFilterValue(filter));
  }

  /**
   * Returns the operator of a {@code property operator value} filter.
   *
   * @param filter the parse tree node
   * @return the operator
   */
  private VclOperator getOperator(final FilterContext filter) {
    return OPERATOR_BY_TOKEN_TYPE.entrySet().stream()
        .filter(entry -> filter.getToken(entry.getKey(), FIRST) != null)
        .map(Map.Entry::getValue)
        .findFirst()
        .orElseThrow();
  }

  /**
   * Returns the value of a {@code property operator value} filter: a code, a quoted string, or a
   * value set URI.
   *
   * @param filter the parse tree node
   * @return the value
   */
  private String getFilterValue(final FilterContext filter) {
    final boolean isCodeList = filter.codeList() != null;
    if (isCodeList) {
      throw new UnsupportedVclException("'{...}' code lists aren't supported");
    }

    final boolean isFilterList = filter.filterList() != null;
    if (isFilterList) {
      throw new UnsupportedVclException("'{...}' nested filters aren't supported");
    }

    final boolean isString = filter.str() != null;
    if (isString) {
      return getUnquoted(filter.str().QUOTED_VALUE().getText());
    }

    final boolean isUri = filter.URI() != null;
    if (isUri) {
      return filter.URI().getText();
    }

    return getCodeText(filter.code());
  }

  /**
   * Returns a code as written, without quotes and escapes.
   *
   * @param code the parse tree node
   * @return the code
   */
  private String getCodeText(final CodeContext code) {
    final boolean isQuoted = code.QUOTED_VALUE() != null;
    if (isQuoted) {
      return getUnquoted(code.QUOTED_VALUE().getText());
    }

    return code.SCODE().getText();
  }

  /**
   * Returns a quoted value without its quotes, with {@code \"} and {@code \\} unescaped.
   *
   * @param quotedValue the value with its quotes, e.g. {@code "a\"b"}
   * @return the value, e.g. {@code a"b}
   */
  private static String getUnquoted(final String quotedValue) {
    final String escapedValue =
        quotedValue.substring(QUOTE_LENGTH, quotedValue.length() - QUOTE_LENGTH);

    return escapedValue.replaceAll(ESCAPED_CHARACTER, UNESCAPED_CHARACTER);
  }
}
