package gov.nih.nci.evs.api.fhir.vcl;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

/** Unit tests for {@link VclParser} on expressions it must reject, one per kind of mistake. */
class VclParserInputValidationUnitTest {

  @Test
  void testEmptyExpressionIsRejected() {
    assertThatThrownBy(() -> VclParser.parse(" "))
        .isInstanceOf(InvalidVclException.class)
        .hasMessageContaining("empty");
  }

  @Test
  void testIncompleteFilterReportsPosition() {
    assertThatThrownBy(() -> VclParser.parse("concept<<"))
        .isInstanceOf(InvalidVclException.class)
        .hasMessageContaining("position 9")
        .hasFieldOrPropertyWithValue("position", 9);
  }

  @Test
  void testIncompleteFilterNamesExpectedToken() {
    assertThatThrownBy(() -> VclParser.parse("concept<<"))
        .isInstanceOf(InvalidVclException.class)
        .hasMessageContaining("missing a code at the end of the expression");
  }

  @Test
  void testOperatorWithoutPropertyNamesThePropertyRule() {
    assertThatThrownBy(() -> VclParser.parse("<<C3224"))
        .isInstanceOf(InvalidVclException.class)
        .hasMessageContaining("a property is required before '<<', e.g. concept<<C3224");
  }

  @Test
  void testMixedConnectivesWithoutBracketsFail() {
    assertThatThrownBy(() -> VclParser.parse("concept<<A,concept<<B;concept<<C"))
        .isInstanceOf(InvalidVclException.class)
        .hasMessageContaining("without parentheses");
  }

  @Test
  void testDashInsideUnspacedCodeIsReadAsPartOfTheCode() {
    // VCL simple codes may contain '-', so "C4872-concept" is one code and the second "<<" has no
    // property. Clients exclude with brackets or spaces: (concept<<C4872)-(concept<<C5214).
    assertThatThrownBy(() -> VclParser.parse("concept<<C4872-concept<<C5214"))
        .isInstanceOf(InvalidVclException.class)
        .hasMessageContaining("position 22");
  }

  @Test
  void testNewlineIsRejected() {
    assertThatThrownBy(() -> VclParser.parse("concept<<C3224\n"))
        .isInstanceOf(InvalidVclException.class)
        .hasMessageContaining("position 14");
  }

  @Test
  void testUnbalancedBracketIsRejected() {
    assertThatThrownBy(() -> VclParser.parse("(concept<<C3224"))
        .isInstanceOf(InvalidVclException.class)
        .hasMessageContaining("position 15");
  }

  @Test
  void testAllCodesIsNotSupported() {
    assertThatThrownBy(() -> VclParser.parse("*"))
        .isInstanceOf(UnsupportedVclException.class)
        .hasMessageContaining("'*'");
  }

  @Test
  void testValueSetIncludeIsNotSupported() {
    assertThatThrownBy(() -> VclParser.parse("^http://example.org/ValueSet/1"))
        .isInstanceOf(UnsupportedVclException.class)
        .hasMessageContaining("value set includes");
  }

  @Test
  void testCodeListIsNotSupported() {
    assertThatThrownBy(() -> VclParser.parse("parent^{C1,C2}"))
        .isInstanceOf(UnsupportedVclException.class)
        .hasMessageContaining("code lists");
  }

  @Test
  void testOfFilterIsNotSupported() {
    assertThatThrownBy(() -> VclParser.parse("C3224.parent"))
        .isInstanceOf(UnsupportedVclException.class)
        .hasMessageContaining("(of)");
  }
}
