package gov.nih.nci.evs.api.fhir.vcl;

import gov.nih.nci.evs.api.fhir.vcl.antlr.VCLParser;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.TokenStream;

/**
 * Stops at the first VCL syntax error with a message a client can act on. Two mistakes are common
 * enough to name: a hierarchy operator with no property in front of it ({@code <<C3224} instead of
 * {@code concept<<C3224}), and {@code ,}, {@code ;} or {@code -} mixed without parentheses, which
 * VCL doesn't allow because it has no precedence between them. Anything else gets ANTLR's message
 * and the position.
 */
final class VclParserErrorListener extends BaseErrorListener {

  /** Tokens that sit between a property and its value. */
  private static final Set<Integer> OPERATOR_TOKEN_TYPES =
      Set.of(
          VCLParser.EQ,
          VCLParser.IS_A,
          VCLParser.DESC_OF,
          VCLParser.IS_NOT_A,
          VCLParser.REGEX,
          VCLParser.NOT_IN,
          VCLParser.GENERALIZES,
          VCLParser.CHILD_OF,
          VCLParser.DESC_LEAF,
          VCLParser.EXISTS);

  /** Tokens that start a new operand, so a property can't come right before them. */
  private static final Set<Integer> OPERAND_START_TOKEN_TYPES =
      Set.of(VCLParser.OPEN, VCLParser.CLOSE, VCLParser.COMMA, VCLParser.SEMI, VCLParser.DASH);

  /** Tokens that join operands. */
  private static final Set<Integer> CONNECTIVE_TOKEN_TYPES =
      Set.of(VCLParser.COMMA, VCLParser.SEMI, VCLParser.DASH);

  /** Tokens that end a complete operand. */
  private static final Set<Integer> OPERAND_END_TOKEN_TYPES =
      Set.of(
          VCLParser.SCODE,
          VCLParser.QUOTED_VALUE,
          VCLParser.CLOSE,
          VCLParser.STAR,
          VCLParser.URI,
          VCLParser.RCRLY);

  /** The index of the first token in the expression. */
  private static final int FIRST_TOKEN_INDEX = 0;

  /**
   * Grammar names in ANTLR's messages and the words a client understands, most specific first so a
   * set like {@code {SCODE, QUOTED_VALUE}} is replaced before its members.
   */
  private static final List<Map.Entry<String, String>> READABLE_TOKEN_NAMES =
      List.of(
          Map.entry("{SCODE, QUOTED_VALUE}", "a code"),
          Map.entry("SCODE", "a code"),
          Map.entry("QUOTED_VALUE", "a quoted code"),
          Map.entry("'<EOF>'", "the end of the expression"),
          Map.entry("<EOF>", "the end of the expression"));

  /** The tokens the parser reads, to look at the one before an error. */
  private final TokenStream tokens;

  /**
   * Instantiates a {@link VclParserErrorListener}.
   *
   * @param tokens the tokens the parser reads
   */
  VclParserErrorListener(final TokenStream tokens) {
    this.tokens = tokens;
  }

  /* see superclass */
  @Override
  public void syntaxError(
      final Recognizer<?, ?> recognizer,
      final Object offendingSymbol,
      final int line,
      final int charPositionInLine,
      final String msg,
      final RecognitionException e) {
    final String position = " (at position " + charPositionInLine + ")";

    final boolean hasOffendingToken = offendingSymbol instanceof Token;
    if (!hasOffendingToken) {
      throw new InvalidVclException(
          "invalid VCL: " + getReadable(msg) + position, charPositionInLine);
    }

    final Token offendingToken = Token.class.cast(offendingSymbol);
    throw new InvalidVclException(
        getMessage(offendingToken, getPreviousToken(offendingToken), msg) + position,
        charPositionInLine);
  }

  /**
   * Returns the token before the offending one.
   *
   * @param offendingToken the token the parser couldn't accept
   * @return the previous token, or null if the offending token is the first
   */
  private Token getPreviousToken(final Token offendingToken) {
    final boolean isFirstToken = offendingToken.getTokenIndex() == FIRST_TOKEN_INDEX;
    if (isFirstToken) {
      return null;
    }

    return tokens.get(offendingToken.getTokenIndex() - 1);
  }

  /**
   * Returns the message for a syntax error.
   *
   * @param offendingToken the token the parser couldn't accept
   * @param previousToken the token before it, or null
   * @param antlrMessage ANTLR's description of the error
   * @return the message
   */
  private static String getMessage(
      final Token offendingToken, final Token previousToken, final String antlrMessage) {
    final boolean isOperator = OPERATOR_TOKEN_TYPES.contains(offendingToken.getType());
    final boolean isAtOperandStart =
        previousToken == null || OPERAND_START_TOKEN_TYPES.contains(previousToken.getType());
    final boolean isMissingProperty = isOperator && isAtOperandStart;
    if (isMissingProperty) {
      return "a property is required before '"
          + offendingToken.getText()
          + "', e.g. concept"
          + offendingToken.getText()
          + "C3224";
    }

    final boolean isConnective = CONNECTIVE_TOKEN_TYPES.contains(offendingToken.getType());
    final boolean isAfterOperand =
        previousToken != null && OPERAND_END_TOKEN_TYPES.contains(previousToken.getType());
    final boolean isUnbracketedMix = isConnective && isAfterOperand;
    if (isUnbracketedMix) {
      return "',' (and), ';' (or) and '-' (exclude) can't be combined without parentheses;"
          + " group them, e.g. (A,B);C";
    }

    return "invalid VCL: " + getReadable(antlrMessage);
  }

  /**
   * Returns ANTLR's message with grammar token names replaced by words a client understands.
   *
   * @param antlrMessage ANTLR's description of the error, e.g. {@code missing {SCODE, QUOTED_VALUE}
   *     at '<EOF>'}
   * @return the readable message, e.g. {@code missing a code at the end of the expression}
   */
  private static String getReadable(final String antlrMessage) {
    return READABLE_TOKEN_NAMES.stream()
        .reduce(
            antlrMessage,
            (message, name) -> message.replace(name.getKey(), name.getValue()),
            (first, second) -> second);
  }
}
