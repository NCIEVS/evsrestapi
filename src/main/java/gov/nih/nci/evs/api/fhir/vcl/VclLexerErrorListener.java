package gov.nih.nci.evs.api.fhir.vcl;

import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;

/**
 * Stops at the first character the VCL lexer can't read, e.g. a newline or {@code #}, instead of
 * printing it to the console and skipping it.
 */
final class VclLexerErrorListener extends BaseErrorListener {

  /* see superclass */
  @Override
  public void syntaxError(
      final Recognizer<?, ?> recognizer,
      final Object offendingSymbol,
      final int line,
      final int charPositionInLine,
      final String msg,
      final RecognitionException e) {
    throw new InvalidVclException(
        "invalid VCL at position " + charPositionInLine + ": " + msg, charPositionInLine);
  }
}
