package gov.nih.nci.evs.api.fhir;

import static org.assertj.core.api.Assertions.assertThat;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.IParser;
import com.fasterxml.jackson.databind.JsonNode;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.hl7.fhir.r5.model.Enumerations;
import org.hl7.fhir.r5.model.IntegerType;
import org.hl7.fhir.r5.model.Parameters;
import org.hl7.fhir.r5.model.ValueSet;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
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
 * Behavior of VCL hierarchy expressions through R5 {@code ValueSet/$expand}, against frozen NCIt
 * 25.12e. Expected values come from sources other than the expand code: the JSON hierarchy search,
 * the REST children, parents and paths-to-root endpoints, and the indexed data. Melanoma (C3224)
 * has 19 children, parents Malignant Neoplasm (C9305) and Melanocytic Neoplasm (C7058), 7
 * ancestors, and Cutaneous Melanoma (C3510) as a child; Breast Melanoma (C8410) has no children.
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@AutoConfigureTestRestTemplate
class FhirR5ValueSetExpandVclBehaviorTests {

  private static final String NCIT_URI = "http://ncicb.nci.nih.gov/xml/owl/EVS/Thesaurus.owl";

  private static final String NCIT_VERSION = "25.12e";

  private static final String NCIT = "(" + NCIT_URI + "|" + NCIT_VERSION + ")";

  private static final String SEMANTIC_NETWORK_URI =
      "http://www.nlm.nih.gov/research/umls/umlssemnet.owl";

  private static final String VCL_URL_PREFIX = "http://fhir.org/VCL?v1=";

  private static final String MELANOMA = "C3224";

  /** Melanoma and everything below it. */
  private static final int MELANOMA_IS_A_TOTAL = 308;

  private static final int PAGE_SIZE = 1000;

  private static final int PAGING_PAGE_SIZE = 100;

  private static IParser parser;

  @LocalServerPort private int port;

  @Autowired private TestRestTemplate restTemplate;

  @BeforeAll
  static void setUpOnce() {
    parser = FhirContext.forR5().newJsonParser();
  }

  private String getBaseUrl() {
    return "http://localhost:" + port;
  }

  /** Percent-encodes a value, with a space as %20, because VCL reads + as a literal plus. */
  private static String getEncoded(final String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
  }

  private ValueSet.ValueSetExpansionComponent fetchVclExpansion(
      final String expression, final int count, final int offset) {
    final URI uri =
        URI.create(
            getBaseUrl()
                + "/fhir/r5/ValueSet/"
                + FhirOperations.OPERATION_EXPAND
                + "?url="
                + getEncoded(VCL_URL_PREFIX + getEncoded(expression))
                + "&count="
                + count
                + "&offset="
                + offset);
    return parser
        .parseResource(ValueSet.class, restTemplate.getForObject(uri, String.class))
        .getExpansion();
  }

  private ValueSet.ValueSetExpansionComponent fetchVclExpansion(final String expression) {
    return fetchVclExpansion(expression, PAGE_SIZE, 0);
  }

  private static List<String> getCodes(final ValueSet.ValueSetExpansionComponent expansion) {
    return expansion.getContains().stream()
        .map(ValueSet.ValueSetExpansionContainsComponent::getCode)
        .toList();
  }

  private List<String> fetchSortedVclCodes(final String expression) {
    return getCodes(fetchVclExpansion(expression)).stream().sorted().toList();
  }

  /** Returns the codes the JSON hierarchy search finds, sorted. Its default NCIt is 25.12e. */
  private List<String> fetchSortedJsonSearchCodes(final String type, final String target)
      throws Exception {
    final HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    final String body =
        restTemplate.postForObject(
            getBaseUrl() + "/api/v1/concept/ncit/search?include=minimal&pageSize=" + PAGE_SIZE,
            new HttpEntity<>("{\"type\":\"" + type + "\",\"target\":\"" + target + "\"}", headers),
            String.class);
    return getSortedCodes(ThreadLocalMapper.get().readTree(body).get("concepts"));
  }

  /** Returns the codes a REST relatives endpoint lists, e.g. children, sorted. */
  private List<String> fetchSortedRestCodes(final String code, final String relatives)
      throws Exception {
    final String body =
        restTemplate.getForObject(
            getBaseUrl() + "/api/v1/concept/ncit/" + code + "/" + relatives, String.class);
    return getSortedCodes(ThreadLocalMapper.get().readTree(body));
  }

  private static List<String> getSortedCodes(final JsonNode concepts) {
    return StreamSupport.stream(concepts.spliterator(), false)
        .map(concept -> concept.get("code").asText())
        .sorted()
        .toList();
  }

  private static Stream<Arguments> getExpressionsWithExpectedTotals() {
    return Stream.of(
        // Self-inclusive operators include Melanoma; strict ones don't.
        Arguments.of(NCIT + "concept<<C3224", MELANOMA_IS_A_TOTAL),
        Arguments.of(NCIT + "concept<C3224", 307),
        Arguments.of(NCIT + "concept<!C3224", 19),
        Arguments.of(NCIT + "concept>>C3224", 8),
        Arguments.of(NCIT + "((concept>>C3224) - C3224)", 7),
        Arguments.of(NCIT + "parent=C3224", 19),
        // A leaf has nothing below it; the root has nothing above it.
        Arguments.of(NCIT + "concept<C8410", 0),
        Arguments.of(NCIT + "((concept>>C7057) - C7057)", 0),
        // Codes are matched exactly: an unknown code or a name finds nothing.
        Arguments.of(NCIT + "concept<<C99999999", 0),
        Arguments.of(NCIT + "concept<<Melanoma", 0),
        // Breast Carcinoma's tree without Ductal Breast Carcinoma's; two trees that don't overlap.
        Arguments.of(NCIT + "((concept<<C4872) - (concept<<C5214))", 122),
        Arguments.of(NCIT + "(concept<<C3224;concept<<C4872)", 632));
  }

  @ParameterizedTest(name = "{index}: {0} has {1} concepts")
  @MethodSource("getExpressionsWithExpectedTotals")
  void testExpressionExpandsToExpectedTotal(final String expression, final int expectedTotal) {
    assertThat(fetchVclExpansion(expression).getTotal()).isEqualTo(expectedTotal);
  }

  @Test
  void testChildFilterFindsParents() {
    assertThat(fetchSortedVclCodes(NCIT + "child=C3224")).containsExactly("C7058", "C9305");
  }

  @Test
  void testConjunctionKeepsConceptsMatchingBothFilters() {
    assertThat(fetchSortedVclCodes(NCIT + "(concept<<C3224,concept>>C3510)"))
        .containsExactly("C3224", "C3510");
  }

  @Test
  void testIsAMatchesJsonHasAncestor() throws Exception {
    assertThat(fetchSortedVclCodes(NCIT + "concept<<C3224"))
        .isEqualTo(fetchSortedJsonSearchCodes("HasAncestor", MELANOMA));
  }

  @Test
  void testGeneralizesMatchesJsonHasDescendant() throws Exception {
    assertThat(fetchSortedVclCodes(NCIT + "concept>>C3224"))
        .isEqualTo(fetchSortedJsonSearchCodes("HasDescendant", MELANOMA));
  }

  @Test
  void testChildOfMatchesRestChildren() throws Exception {
    assertThat(fetchSortedVclCodes(NCIT + "concept<!C3224"))
        .isEqualTo(fetchSortedRestCodes(MELANOMA, "children"));
  }

  @Test
  void testChildFilterMatchesRestParents() throws Exception {
    assertThat(fetchSortedVclCodes(NCIT + "child=C3224"))
        .isEqualTo(fetchSortedRestCodes(MELANOMA, "parents"));
  }

  @Test
  void testVclMatchesEquivalentCompose() {
    final ValueSet valueSet = new ValueSet();
    valueSet.setStatus(Enumerations.PublicationStatus.ACTIVE);
    valueSet
        .getCompose()
        .addInclude()
        .setSystem(NCIT_URI)
        .setVersion(NCIT_VERSION)
        .addFilter()
        .setProperty("concept")
        .setOp(Enumerations.FilterOperator.ISA)
        .setValue(MELANOMA);
    final Parameters parameters = new Parameters();
    parameters.addParameter().setName("valueSet").setResource(valueSet);
    parameters.addParameter("count", new IntegerType(PAGE_SIZE));
    final HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    final String body =
        restTemplate.postForObject(
            getBaseUrl() + "/fhir/r5/ValueSet/" + FhirOperations.OPERATION_EXPAND,
            new HttpEntity<>(parser.encodeResourceToString(parameters), headers),
            String.class);

    assertThat(fetchSortedVclCodes(NCIT + "concept<<C3224"))
        .isEqualTo(
            getCodes(parser.parseResource(ValueSet.class, body).getExpansion()).stream()
                .sorted()
                .toList());
  }

  @Test
  void testEachDisjunctionOperandUsesItsOwnSystem() {
    assertThat(
            fetchVclExpansion(NCIT + "C3224;(" + SEMANTIC_NETWORK_URI + ")T001")
                .getContains()
                .stream()
                .map(contains -> contains.getSystem() + "|" + contains.getCode())
                .sorted()
                .toList())
        .containsExactly(NCIT_URI + "|C3224", SEMANTIC_NETWORK_URI + "|T001");
  }

  @Test
  void testCodeFromAnotherSystemIsNotFound() {
    assertThat(fetchVclExpansion("(" + SEMANTIC_NETWORK_URI + ")C3224").getTotal()).isZero();
  }

  @Test
  void testDashedCodeIsOneCode() {
    assertThat(getCodes(fetchVclExpansion("(http://loinc.org)LA10533-0")))
        .containsExactly("LA10533-0");
  }

  @Test
  void testPagesAddUpToTheWholeExpansion() {
    final String expression = NCIT + "concept<<C3224";
    final List<String> pagedCodes = new ArrayList<>();
    IntStream.iterate(
            0, offset -> offset < MELANOMA_IS_A_TOTAL, offset -> offset + PAGING_PAGE_SIZE)
        .forEach(
            offset ->
                pagedCodes.addAll(
                    getCodes(fetchVclExpansion(expression, PAGING_PAGE_SIZE, offset))));

    assertThat(pagedCodes).isEqualTo(getCodes(fetchVclExpansion(expression)));
  }
}
