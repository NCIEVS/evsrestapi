package gov.nih.nci.evs.api.fhir.vcl;

import static org.assertj.core.api.Assertions.assertThat;

import gov.nih.nci.evs.api.fhir.R5.VclComposeConverterR5;
import java.util.List;
import java.util.stream.Collectors;
import org.hl7.fhir.r5.model.Enumerations;
import org.hl7.fhir.r5.model.ValueSet;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link VclComposeConverterR5} on supported expressions: each VCL form EVS uses and
 * the compose it becomes. Each include is compared as text: {@code (system|version)} followed by
 * its concept codes or its filters, e.g. {@code (uri)concept is-a C3224}.
 */
class VclComposeConverterR5UnitTest {

  private static final String NCIT_URI = "http://ncicb.nci.nih.gov/xml/owl/EVS/Thesaurus.owl";

  private static final String OTHER_URI = "http://example.org/other";

  private static final String NCIT = "(" + NCIT_URI + ")";

  private static ValueSet.ValueSetComposeComponent getCompose(final String expression) {
    return VclComposeConverterR5.getValueSet(VclParser.parse(expression)).getCompose();
  }

  private static List<String> getTexts(final List<ValueSet.ConceptSetComponent> conceptSets) {
    return conceptSets.stream().map(VclComposeConverterR5UnitTest::getText).toList();
  }

  private static String getText(final ValueSet.ConceptSetComponent conceptSet) {
    final String version = conceptSet.hasVersion() ? "|" + conceptSet.getVersion() : "";
    final String concepts =
        conceptSet.getConcept().stream()
            .map(ValueSet.ConceptReferenceComponent::getCode)
            .collect(Collectors.joining(","));
    final String filters =
        conceptSet.getFilter().stream()
            .map(
                filter ->
                    filter.getProperty() + " " + filter.getOp().toCode() + " " + filter.getValue())
            .collect(Collectors.joining(","));

    return "(" + conceptSet.getSystem() + version + ")" + concepts + filters;
  }

  @Test
  void testIsABecomesIsAFilter() {
    assertThat(getTexts(getCompose(NCIT + "concept<<C3224").getInclude()))
        .containsExactly(NCIT + "concept is-a C3224");
  }

  @Test
  void testDescendentOfBecomesDescendentOfFilter() {
    assertThat(getTexts(getCompose(NCIT + "concept<C3224").getInclude()))
        .containsExactly(NCIT + "concept descendent-of C3224");
  }

  @Test
  void testChildOfBecomesChildOfFilter() {
    assertThat(getTexts(getCompose(NCIT + "concept<!C3224").getInclude()))
        .containsExactly(NCIT + "concept child-of C3224");
  }

  @Test
  void testGeneralizesBecomesGeneralizesFilter() {
    assertThat(getTexts(getCompose(NCIT + "concept>>C3224").getInclude()))
        .containsExactly(NCIT + "concept generalizes C3224");
  }

  @Test
  void testIsNotABecomesIsNotAFilter() {
    assertThat(getTexts(getCompose(NCIT + "concept~<<C3224").getInclude()))
        .containsExactly(NCIT + "concept is-not-a C3224");
  }

  @Test
  void testChildEqualsBecomesChildPropertyFilterForParents() {
    assertThat(getTexts(getCompose(NCIT + "child=C3224").getInclude()))
        .containsExactly(NCIT + "child = C3224");
  }

  @Test
  void testParentEqualsBecomesParentPropertyFilterForChildren() {
    assertThat(getTexts(getCompose(NCIT + "parent=C3224").getInclude()))
        .containsExactly(NCIT + "parent = C3224");
  }

  @Test
  void testCodeBecomesIncludedConcept() {
    assertThat(getTexts(getCompose(NCIT + "C3224").getInclude())).containsExactly(NCIT + "C3224");
  }

  @Test
  void testSystemVersionBecomesIncludeVersion() {
    assertThat(getTexts(getCompose("(" + NCIT_URI + "|25.12e)concept<<C3224").getInclude()))
        .containsExactly("(" + NCIT_URI + "|25.12e)concept is-a C3224");
  }

  @Test
  void testMissingVersionLeavesIncludeVersionEmpty() {
    assertThat(getCompose(NCIT + "concept<<C3224").getIncludeFirstRep().hasVersion()).isFalse();
  }

  @Test
  void testDisjunctionBecomesOneIncludePerOperand() {
    assertThat(getTexts(getCompose(NCIT + "(concept<<C3224;concept<<C4872)").getInclude()))
        .containsExactly(NCIT + "concept is-a C3224", NCIT + "concept is-a C4872");
  }

  @Test
  void testConjunctionBecomesOneIncludeWithEveryFilter() {
    assertThat(getTexts(getCompose(NCIT + "(concept<<C3224,concept~<<C3802)").getInclude()))
        .containsExactly(NCIT + "concept is-a C3224,concept is-not-a C3802");
  }

  @Test
  void testExclusionKeepsIncludedOperandAsInclude() {
    assertThat(getTexts(getCompose(NCIT + "(concept<<C4872 - concept<<C5214)").getInclude()))
        .containsExactly(NCIT + "concept is-a C4872");
  }

  @Test
  void testExclusionTurnsExcludedOperandIntoExclude() {
    assertThat(getTexts(getCompose(NCIT + "(concept<<C4872 - concept<<C5214)").getExclude()))
        .containsExactly(NCIT + "concept is-a C5214");
  }

  @Test
  void testExcludedDisjunctionBecomesOneExcludePerOperand() {
    assertThat(
            getTexts(
                getCompose(NCIT + "(concept<<C4872 - (concept<<C5214;concept<<C3224))")
                    .getExclude()))
        .containsExactly(NCIT + "concept is-a C5214", NCIT + "concept is-a C3224");
  }

  @Test
  void testEachDisjunctionOperandKeepsItsOwnSystem() {
    assertThat(getTexts(getCompose(NCIT + "C3224;(" + OTHER_URI + ")C1").getInclude()))
        .containsExactly(NCIT + "C3224", "(" + OTHER_URI + ")C1");
  }

  @Test
  void testValueSetIsActive() {
    assertThat(VclComposeConverterR5.getValueSet(VclParser.parse(NCIT + "C3224")).getStatus())
        .isEqualTo(Enumerations.PublicationStatus.ACTIVE);
  }
}
