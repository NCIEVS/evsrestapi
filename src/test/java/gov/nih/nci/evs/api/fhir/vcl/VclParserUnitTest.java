package gov.nih.nci.evs.api.fhir.vcl;

import static org.assertj.core.api.Assertions.assertThat;

import gov.nih.nci.evs.api.fhir.vcl.VclExpression.AllOf;
import gov.nih.nci.evs.api.fhir.vcl.VclExpression.AnyOf;
import gov.nih.nci.evs.api.fhir.vcl.VclExpression.Code;
import gov.nih.nci.evs.api.fhir.vcl.VclExpression.Excluding;
import gov.nih.nci.evs.api.fhir.vcl.VclExpression.Filter;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit tests for {@link VclParser} on valid expressions: each grammar form EVS uses. */
class VclParserUnitTest {

  private static final String NCIT_URI = "http://ncicb.nci.nih.gov/xml/owl/EVS/Thesaurus.owl";

  private static final VclSystem NCIT = new VclSystem(NCIT_URI, null);

  private static final VclSystem NO_SYSTEM = null;

  private static final String CONCEPT = "concept";

  private static Filter getFilter(
      final VclSystem system, final VclOperator operator, final String code) {
    return new Filter(system, CONCEPT, operator, code);
  }

  @Test
  void testIsAFilterParses() {
    assertThat(VclParser.parse("concept<<C3224"))
        .isEqualTo(getFilter(NO_SYSTEM, VclOperator.IS_A, "C3224"));
  }

  @Test
  void testDescendentOfFilterParses() {
    assertThat(VclParser.parse("concept<C3224"))
        .isEqualTo(getFilter(NO_SYSTEM, VclOperator.DESCENDENT_OF, "C3224"));
  }

  @Test
  void testChildOfFilterParses() {
    assertThat(VclParser.parse("concept<!C3224"))
        .isEqualTo(getFilter(NO_SYSTEM, VclOperator.CHILD_OF, "C3224"));
  }

  @Test
  void testGeneralizesFilterParses() {
    assertThat(VclParser.parse("concept>>C3224"))
        .isEqualTo(getFilter(NO_SYSTEM, VclOperator.GENERALIZES, "C3224"));
  }

  @Test
  void testIsNotAFilterParses() {
    assertThat(VclParser.parse("concept~<<C3224"))
        .isEqualTo(getFilter(NO_SYSTEM, VclOperator.IS_NOT_A, "C3224"));
  }

  @Test
  void testDescendentLeafFilterParsesForTheTranslatorToReject() {
    assertThat(VclParser.parse("concept!!<C3224"))
        .isEqualTo(getFilter(NO_SYSTEM, VclOperator.DESCENDENT_LEAF, "C3224"));
  }

  @Test
  void testEqualsFilterOnOtherPropertyParses() {
    assertThat(VclParser.parse("Disease_Has_Abnormal_Cell=C12917"))
        .isEqualTo(
            new Filter(NO_SYSTEM, "Disease_Has_Abnormal_Cell", VclOperator.EQUALS, "C12917"));
  }

  @Test
  void testSingleCodeParses() {
    assertThat(VclParser.parse("C3224")).isEqualTo(new Code(NO_SYSTEM, "C3224"));
  }

  @Test
  void testQuotedCodeIsUnquotedAndUnescaped() {
    assertThat(VclParser.parse("concept<<\"a\\\"b\\\\c\""))
        .isEqualTo(getFilter(NO_SYSTEM, VclOperator.IS_A, "a\"b\\c"));
  }

  @Test
  void testConjunctionParses() {
    assertThat(VclParser.parse("(concept<<C3224,concept>>C3510)"))
        .isEqualTo(
            new AllOf(
                List.of(
                    getFilter(NO_SYSTEM, VclOperator.IS_A, "C3224"),
                    getFilter(NO_SYSTEM, VclOperator.GENERALIZES, "C3510"))));
  }

  @Test
  void testDisjunctionParses() {
    assertThat(VclParser.parse("(concept<<C3224;concept<<C4872)"))
        .isEqualTo(
            new AnyOf(
                List.of(
                    getFilter(NO_SYSTEM, VclOperator.IS_A, "C3224"),
                    getFilter(NO_SYSTEM, VclOperator.IS_A, "C4872"))));
  }

  @Test
  void testExclusionParses() {
    assertThat(VclParser.parse("(concept<<C4872)-(concept<<C5214)"))
        .isEqualTo(
            new Excluding(
                getFilter(NO_SYSTEM, VclOperator.IS_A, "C4872"),
                getFilter(NO_SYSTEM, VclOperator.IS_A, "C5214")));
  }

  @Test
  void testNestedGroupsParse() {
    assertThat(VclParser.parse("((concept<<C3224,concept>>C3510);concept<<C8410)"))
        .isEqualTo(
            new AnyOf(
                List.of(
                    new AllOf(
                        List.of(
                            getFilter(NO_SYSTEM, VclOperator.IS_A, "C3224"),
                            getFilter(NO_SYSTEM, VclOperator.GENERALIZES, "C3510"))),
                    getFilter(NO_SYSTEM, VclOperator.IS_A, "C8410"))));
  }

  @Test
  void testSystemParses() {
    assertThat(VclParser.parse("(" + NCIT_URI + ")concept<<C3224"))
        .isEqualTo(getFilter(NCIT, VclOperator.IS_A, "C3224"));
  }

  @Test
  void testSystemWithVersionParses() {
    assertThat(VclParser.parse("(" + NCIT_URI + "|25.12e)concept<<C3224"))
        .isEqualTo(getFilter(new VclSystem(NCIT_URI, "25.12e"), VclOperator.IS_A, "C3224"));
  }

  @Test
  void testExpressionWithoutSystemParses() {
    assertThat(VclParser.parse("concept<<C3224"))
        .isEqualTo(getFilter(NO_SYSTEM, VclOperator.IS_A, "C3224"));
  }

  @Test
  void testSystemBeforeGroupAppliesToEveryOperand() {
    assertThat(VclParser.parse("(" + NCIT_URI + ")(concept<<C4872 - concept<<C5214)"))
        .isEqualTo(
            new Excluding(
                getFilter(NCIT, VclOperator.IS_A, "C4872"),
                getFilter(NCIT, VclOperator.IS_A, "C5214")));
  }

  @Test
  void testSystemBeforeOneOperandAppliesToThatOperandOnly() {
    assertThat(VclParser.parse("(" + NCIT_URI + ")concept<<C3224,concept<<C4872"))
        .isEqualTo(
            new AllOf(
                List.of(
                    getFilter(NCIT, VclOperator.IS_A, "C3224"),
                    getFilter(NO_SYSTEM, VclOperator.IS_A, "C4872"))));
  }

  @Test
  void testWhitespaceOutsideQuotesIsIgnored() {
    assertThat(VclParser.parse(" concept << C3224 ")).isEqualTo(VclParser.parse("concept<<C3224"));
  }
}
