package gov.nih.nci.evs.api.fhir.vcl;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import gov.nih.nci.evs.api.fhir.R5.VclComposeConverterR5;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link VclComposeConverterR5} on expressions that parse but can't be converted:
 * each is rejected with an exception whose message names the problem.
 */
class VclComposeConverterR5InputValidationUnitTest {

  private static final String NCIT = "(http://ncicb.nci.nih.gov/xml/owl/EVS/Thesaurus.owl)";

  private static void convert(final String expression) {
    VclComposeConverterR5.getValueSet(VclParser.parse(expression));
  }

  @Test
  void testFilterWithoutSystemIsInvalid() {
    assertThatThrownBy(() -> convert("concept<<C3224"))
        .isInstanceOf(InvalidVclException.class)
        .hasMessageContaining("no code system is given for 'concept<<C3224'");
  }

  @Test
  void testCodeWithoutSystemIsInvalid() {
    assertThatThrownBy(() -> convert("C3224"))
        .isInstanceOf(InvalidVclException.class)
        .hasMessageContaining("no code system is given for 'C3224'");
  }

  @Test
  void testDisjunctionOperandWithoutSystemIsInvalid() {
    assertThatThrownBy(() -> convert(NCIT + "concept<<C3224;concept<<C4872"))
        .isInstanceOf(InvalidVclException.class)
        .hasMessageContaining("no code system is given for 'concept<<C4872'");
  }

  @Test
  void testIsNotAAloneIsUnsupported() {
    assertThatThrownBy(() -> convert(NCIT + "concept~<<C3224"))
        .isInstanceOf(UnsupportedVclException.class)
        .hasMessageContaining("'concept~<<C3224' needs a filter that finds concepts beside it");
  }

  @Test
  void testDescendentLeafIsUnsupported() {
    assertThatThrownBy(() -> convert(NCIT + "concept!!<C3224"))
        .isInstanceOf(UnsupportedVclException.class)
        .hasMessageContaining("'concept!!<C3224' isn't supported");
  }

  @Test
  void testRegexIsUnsupported() {
    assertThatThrownBy(() -> convert(NCIT + "concept/\"C32.*\""))
        .isInstanceOf(UnsupportedVclException.class)
        .hasMessageContaining("'concept/C32.*' isn't supported");
  }

  @Test
  void testExistsIsUnsupported() {
    assertThatThrownBy(() -> convert(NCIT + "child?true"))
        .isInstanceOf(UnsupportedVclException.class)
        .hasMessageContaining("'child?true' isn't supported");
  }

  @Test
  void testEqualsOnOtherPropertyIsUnsupported() {
    assertThatThrownBy(() -> convert(NCIT + "Disease_Has_Abnormal_Cell=C12917"))
        .isInstanceOf(UnsupportedVclException.class)
        .hasMessageContaining("'Disease_Has_Abnormal_Cell=C12917' isn't supported");
  }

  @Test
  void testHierarchyOperatorOnOtherPropertyIsUnsupported() {
    assertThatThrownBy(() -> convert(NCIT + "child<<C3224"))
        .isInstanceOf(UnsupportedVclException.class)
        .hasMessageContaining("'child<<C3224' isn't supported");
  }

  @Test
  void testConjunctionWithCodeIsUnsupported() {
    assertThatThrownBy(() -> convert(NCIT + "(concept<<C3224,C3802)"))
        .isInstanceOf(UnsupportedVclException.class)
        .hasMessageContaining("',' only joins filters");
  }

  @Test
  void testConjunctionAcrossSystemsIsUnsupported() {
    assertThatThrownBy(() -> convert(NCIT + "concept<<C3224,(http://example.org/other)concept<<C1"))
        .isInstanceOf(UnsupportedVclException.class)
        .hasMessageContaining("',' only joins filters on the same code system");
  }

  @Test
  void testNestedExclusionIsUnsupported() {
    assertThatThrownBy(() -> convert(NCIT + "(concept<<C3224;(concept<<C4872 - concept<<C5214))"))
        .isInstanceOf(UnsupportedVclException.class)
        .hasMessageContaining("'-' is only supported once");
  }
}
