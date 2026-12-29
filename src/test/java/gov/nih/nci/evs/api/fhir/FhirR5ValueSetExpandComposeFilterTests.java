package gov.nih.nci.evs.api.fhir;

import static org.assertj.core.api.Assertions.assertThat;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.IParser;
import java.util.List;
import org.hl7.fhir.r5.model.Enumerations;
import org.hl7.fhir.r5.model.IntegerType;
import org.hl7.fhir.r5.model.Parameters;
import org.hl7.fhir.r5.model.ValueSet;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.junit.jupiter.SpringExtension;

/**
 * Tests R5 {@code ValueSet/$expand} compose filters that VCL relies on, against frozen NCIt 25.12e:
 * every filter in an include or exclude must hold, and {@code child = X} / {@code parent = X} find
 * X's parents / children, alone or narrowing other filters. Melanoma (C3224) has parents Malignant
 * Neoplasm (C9305) and Melanocytic Neoplasm (C7058), 19 children, and Cutaneous Melanoma (C3510)
 * below it.
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@AutoConfigureTestRestTemplate
class FhirR5ValueSetExpandComposeFilterTests {

  private static final String NCIT_URI = "http://ncicb.nci.nih.gov/xml/owl/EVS/Thesaurus.owl";

  private static final String NCIT_VERSION = "25.12e";

  private static final String MELANOMA = "C3224";

  private static final String CUTANEOUS_MELANOMA = "C3510";

  private static final int MELANOMA_IS_A_TOTAL = 308;

  private static final int MELANOMA_CHILDREN_TOTAL = 19;

  /** Melanoma and its ancestors up to the root. */
  private static final int MELANOMA_GENERALIZES_TOTAL = 8;

  /**
   * Melanoma's tree (308) plus Breast Carcinoma's (C4872, 324), which don't overlap, as the JSON
   * hierarchy search counts them on NCIt 25.12e.
   */
  private static final int MELANOMA_OR_BREAST_CARCINOMA_IS_A_TOTAL = 632;

  private static final List<String> MELANOMA_PARENTS = List.of("C7058", "C9305");

  private static final int PAGE_SIZE = 1000;

  private static IParser parser;

  @LocalServerPort private int port;

  @Autowired private TestRestTemplate restTemplate;

  @BeforeAll
  static void setUpOnce() {
    parser = FhirContext.forR5().newJsonParser();
  }

  private static ValueSet.ConceptSetComponent getNcitSet() {
    final ValueSet.ConceptSetComponent conceptSet = new ValueSet.ConceptSetComponent();
    conceptSet.setSystem(NCIT_URI);
    conceptSet.setVersion(NCIT_VERSION);
    return conceptSet;
  }

  private static ValueSet.ConceptSetComponent addFilter(
      final ValueSet.ConceptSetComponent conceptSet,
      final String property,
      final Enumerations.FilterOperator operator,
      final String value) {
    conceptSet.addFilter().setProperty(property).setOp(operator).setValue(value);
    return conceptSet;
  }

  private static ValueSet.ConceptSetComponent getMelanomaIsA() {
    return addFilter(getNcitSet(), "concept", Enumerations.FilterOperator.ISA, MELANOMA);
  }

  /** Melanoma and Cutaneous Melanoma: the concepts below Melanoma that are above C3510. */
  private static ValueSet.ConceptSetComponent getMelanomaIsAAndCutaneousGeneralizes() {
    return addFilter(
        getMelanomaIsA(), "concept", Enumerations.FilterOperator.GENERALIZES, CUTANEOUS_MELANOMA);
  }

  private ValueSet.ValueSetExpansionComponent fetchExpansion(
      final List<ValueSet.ConceptSetComponent> includes,
      final List<ValueSet.ConceptSetComponent> excludes) {
    final ValueSet valueSet = new ValueSet();
    valueSet.setStatus(Enumerations.PublicationStatus.ACTIVE);
    includes.forEach(valueSet.getCompose()::addInclude);
    excludes.forEach(valueSet.getCompose()::addExclude);
    final Parameters parameters = new Parameters();
    parameters.addParameter().setName("valueSet").setResource(valueSet);
    parameters.addParameter("count", new IntegerType(PAGE_SIZE));
    final HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    final String body =
        restTemplate.postForObject(
            "http://localhost:" + port + "/fhir/r5/ValueSet/" + FhirOperations.OPERATION_EXPAND,
            new HttpEntity<>(parser.encodeResourceToString(parameters), headers),
            String.class);
    return parser.parseResource(ValueSet.class, body).getExpansion();
  }

  private static List<String> getCodes(final ValueSet.ValueSetExpansionComponent expansion) {
    return expansion.getContains().stream()
        .map(ValueSet.ValueSetExpansionContainsComponent::getCode)
        .toList();
  }

  @Test
  void testTwoConceptFiltersInOneIncludeMustBothHold() {
    assertThat(
            getCodes(fetchExpansion(List.of(getMelanomaIsAAndCutaneousGeneralizes()), List.of())))
        .containsExactly(MELANOMA, CUTANEOUS_MELANOMA);
  }

  @Test
  void testTwoConceptFiltersInOneExcludeMustBothHold() {
    assertThat(
            fetchExpansion(
                    List.of(getMelanomaIsA()), List.of(getMelanomaIsAAndCutaneousGeneralizes()))
                .getTotal())
        .isEqualTo(MELANOMA_IS_A_TOTAL - 2);
  }

  @Test
  void testChildFilterAloneFindsParents() {
    assertThat(
            getCodes(
                fetchExpansion(
                    List.of(
                        addFilter(
                            getNcitSet(), "child", Enumerations.FilterOperator.EQUAL, MELANOMA)),
                    List.of())))
        .containsExactlyElementsOf(MELANOMA_PARENTS);
  }

  @Test
  void testParentFilterAloneFindsChildren() {
    assertThat(
            fetchExpansion(
                    List.of(
                        addFilter(
                            getNcitSet(), "parent", Enumerations.FilterOperator.EQUAL, MELANOMA)),
                    List.of())
                .getTotal())
        .isEqualTo(MELANOMA_CHILDREN_TOTAL);
  }

  @Test
  void testChildFilterNarrowsConceptFilter() {
    // Melanoma and its ancestors, narrowed to the ones that have Melanoma as a child.
    assertThat(
            getCodes(
                fetchExpansion(
                    List.of(
                        addFilter(
                            addFilter(
                                getNcitSet(),
                                "concept",
                                Enumerations.FilterOperator.GENERALIZES,
                                MELANOMA),
                            "child",
                            Enumerations.FilterOperator.EQUAL,
                            MELANOMA)),
                    List.of())))
        .containsExactlyElementsOf(MELANOMA_PARENTS);
  }

  @Test
  void testChildFilterAloneInExcludeRemovesParents() {
    // Melanoma and its 7 ancestors, minus its 2 parents.
    assertThat(
            fetchExpansion(
                    List.of(
                        addFilter(
                            getNcitSet(),
                            "concept",
                            Enumerations.FilterOperator.GENERALIZES,
                            MELANOMA)),
                    List.of(
                        addFilter(
                            getNcitSet(), "child", Enumerations.FilterOperator.EQUAL, MELANOMA)))
                .getTotal())
        .isEqualTo(MELANOMA_GENERALIZES_TOTAL - MELANOMA_PARENTS.size());
  }

  @Test
  void testTwoIncludesAreUnioned() {
    assertThat(
            fetchExpansion(
                    List.of(
                        getMelanomaIsA(),
                        addFilter(
                            getNcitSet(), "concept", Enumerations.FilterOperator.ISA, "C4872")),
                    List.of())
                .getTotal())
        .isEqualTo(MELANOMA_OR_BREAST_CARCINOMA_IS_A_TOTAL);
  }
}
