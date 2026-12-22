package gov.nih.nci.evs.api.fhir.vcl;

import gov.nih.nci.evs.api.fhir.vcl.antlr.VCLLexer;
import gov.nih.nci.evs.api.fhir.vcl.antlr.VCLParser;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;

/**
 * Parses a decoded VCL expression into a {@link VclExpression} tree, using the ANTLR parser
 * generated from {@code VCL.g4}. The first syntax error stops parsing with an {@link
 * InvalidVclException} that names its position. Grammar constructs with no tree node yet (all
 * codes, value set includes, code lists, nested filters, "of") throw {@link
 * UnsupportedVclException}.
 */
public final class VclParser {

  /** A tree with no {@code (system)} written above it. */
  private static final VclSystem NO_SYSTEM = null;

  /** Instantiates an empty {@link VclParser}. */
  private VclParser() {
    // static only
  }

  /**
   * Parses a decoded VCL expression.
   *
   * @param expression the expression, already percent-decoded, e.g. {@code concept<<C3224}
   * @return the expression tree
   * @throws InvalidVclException if the expression is empty or isn't valid VCL
   * @throws UnsupportedVclException if the expression uses a construct EVS doesn't support yet
   */
  public static VclExpression parse(final String expression) {
    final boolean isEmpty = expression == null || expression.isBlank();
    if (isEmpty) {
      throw new InvalidVclException("the VCL expression is empty");
    }

    final VCLLexer lexer = new VCLLexer(CharStreams.fromString(expression));
    lexer.removeErrorListeners();
    lexer.addErrorListener(new VclLexerErrorListener());
    final CommonTokenStream tokens = new CommonTokenStream(lexer);
    final VCLParser parser = new VCLParser(tokens);
    parser.removeErrorListeners();
    parser.addErrorListener(new VclParserErrorListener(tokens));
    final VCLParser.VclContext tree = parser.vcl();

    return new VclTreeBuilder().getExpression(tree.expr(), NO_SYSTEM);
  }
}
