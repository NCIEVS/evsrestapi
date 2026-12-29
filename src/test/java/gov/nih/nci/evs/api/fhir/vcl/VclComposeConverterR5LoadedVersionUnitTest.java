package gov.nih.nci.evs.api.fhir.vcl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import gov.nih.nci.evs.api.fhir.R5.VclComposeConverterR5;
import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.model.TerminologyMetadata;
import java.util.List;
import org.hl7.fhir.r5.model.ValueSet;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link VclComposeConverterR5#setLoadedVersions}: a code system written without a
 * version gets the newest loaded version, a written version is kept, and a system that isn't loaded
 * is rejected. Uses made-up terminologies, so it doesn't depend on which releases are indexed.
 */
class VclComposeConverterR5LoadedVersionUnitTest {

  private static final String NCIT_URI = "http://ncicb.nci.nih.gov/xml/owl/EVS/Thesaurus.owl";

  private static final String NCIT = "(" + NCIT_URI + ")";

  private static final String OTHER_URI = "http://example.org/other";

  /** Three loaded NCIt releases, newest in the middle, plus one other system. */
  private static final List<Terminology> LOADED =
      List.of(
          getTerminology(NCIT_URI, "25.11d"),
          getTerminology(NCIT_URI, "26.01a"),
          getTerminology(NCIT_URI, "25.12e"),
          getTerminology(OTHER_URI, "1.0"));

  private static Terminology getTerminology(final String fhirUri, final String version) {
    final TerminologyMetadata metadata = new TerminologyMetadata();
    metadata.setFhirUri(fhirUri);
    final Terminology terminology = new Terminology();
    terminology.setVersion(version);
    terminology.setMetadata(metadata);
    return terminology;
  }

  private static ValueSet getLoadedValueSet(final String expression) {
    final ValueSet valueSet = VclComposeConverterR5.getValueSet(VclParser.parse(expression));
    VclComposeConverterR5.setLoadedVersions(valueSet, LOADED);
    return valueSet;
  }

  @Test
  void testMissingVersionBecomesNewestLoadedVersion() {
    assertThat(
            getLoadedValueSet(NCIT + "concept<<C3224")
                .getCompose()
                .getIncludeFirstRep()
                .getVersion())
        .isEqualTo("26.01a");
  }

  @Test
  void testWrittenVersionIsKept() {
    assertThat(
            getLoadedValueSet("(" + NCIT_URI + "|25.12e)concept<<C3224")
                .getCompose()
                .getIncludeFirstRep()
                .getVersion())
        .isEqualTo("25.12e");
  }

  @Test
  void testMissingVersionOnExcludeBecomesNewestLoadedVersion() {
    assertThat(
            getLoadedValueSet(NCIT + "(concept<<C4872 - concept<<C5214)")
                .getCompose()
                .getExcludeFirstRep()
                .getVersion())
        .isEqualTo("26.01a");
  }

  @Test
  void testEachSystemGetsItsOwnNewestVersion() {
    assertThat(
            getLoadedValueSet(NCIT + "C3224;(" + OTHER_URI + ")C1")
                .getCompose()
                .getInclude()
                .stream()
                .map(ValueSet.ConceptSetComponent::getVersion)
                .toList())
        .containsExactly("26.01a", "1.0");
  }

  @Test
  void testSystemThatIsNotLoadedIsRejected() {
    assertThatThrownBy(() -> getLoadedValueSet("(http://example.org/foo)concept<<C3224"))
        .isInstanceOf(UnknownVclSystemException.class)
        .hasMessage("system: 'http://example.org/foo' isn't a code system of this server");
  }
}
