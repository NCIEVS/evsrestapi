package gov.nih.nci.evs.api.fhir.vcl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

/** Unit tests for {@link VclUrl}: recognizing VCL URLs and decoding their expression once. */
class VclUrlUnitTest {

  private static final String NCIT_URI = "http://ncicb.nci.nih.gov/xml/owl/EVS/Thesaurus.owl";

  private static final String EXPRESSION = "(" + NCIT_URI + ")concept<<C3224";

  private static final String ENCODED_EXPRESSION =
      "%28http%3A%2F%2Fncicb.nci.nih.gov%2Fxml%2Fowl%2FEVS%2FThesaurus.owl%29concept%3C%3CC3224";

  @Test
  void testVclUrlIsRecognized() {
    assertThat(VclUrl.getIsVcl("http://fhir.org/VCL?v1=" + ENCODED_EXPRESSION)).isTrue();
  }

  @Test
  void testStoredValueSetUrlIsNotVcl() {
    assertThat(VclUrl.getIsVcl(NCIT_URI + "?fhir_vs")).isFalse();
  }

  @Test
  void testUrlStartingWithVclBaseButLongerIsNotVcl() {
    assertThat(VclUrl.getIsVcl("http://fhir.org/VCLX?v1=A")).isFalse();
  }

  @Test
  void testEncodedExpressionIsDecodedOnce() {
    assertThat(VclUrl.getExpression("http://fhir.org/VCL?v1=" + ENCODED_EXPRESSION))
        .isEqualTo(EXPRESSION);
  }

  @Test
  void testUnencodedBracketsAreAccepted() {
    assertThat(VclUrl.getExpression("http://fhir.org/VCL?v1=" + EXPRESSION)).isEqualTo(EXPRESSION);
  }

  @Test
  void testDoubleEncodedExpressionIsNotDecodedTwice() {
    assertThat(VclUrl.getExpression("http://fhir.org/VCL?v1=%2528A%2529")).isEqualTo("%28A%29");
  }

  @Test
  void testPlusIsKeptRatherThanDecodedAsSpace() {
    assertThat(VclUrl.getExpression("http://fhir.org/VCL?v1=a+b")).isEqualTo("a+b");
  }

  @Test
  void testUnknownVclQueryKeyIsRejected() {
    assertThatThrownBy(() -> VclUrl.getExpression("http://fhir.org/VCL?v2=concept<<C3224"))
        .isInstanceOf(InvalidVclException.class)
        .hasMessageContaining("v2")
        .hasMessageContaining("the only supported parameter is v1");
  }

  @Test
  void testVclUrlWithoutExpressionIsRejected() {
    assertThatThrownBy(() -> VclUrl.getExpression("http://fhir.org/VCL"))
        .isInstanceOf(InvalidVclException.class)
        .hasMessageContaining("exactly one v1");
  }

  @Test
  void testVclUrlWithEmptyExpressionIsRejected() {
    assertThatThrownBy(() -> VclUrl.getExpression("http://fhir.org/VCL?v1="))
        .isInstanceOf(InvalidVclException.class)
        .hasMessageContaining("empty v1");
  }

  @Test
  void testRepeatedExpressionParameterIsRejected() {
    assertThatThrownBy(() -> VclUrl.getExpression("http://fhir.org/VCL?v1=A&v1=B"))
        .isInstanceOf(InvalidVclException.class)
        .hasMessageContaining("exactly one v1");
  }

  @Test
  void testInvalidPercentEncodingIsRejected() {
    assertThatThrownBy(() -> VclUrl.getExpression("http://fhir.org/VCL?v1=concept%3"))
        .isInstanceOf(InvalidVclException.class)
        .hasMessageContaining("percent-encoded");
  }
}
