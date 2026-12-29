package gov.nih.nci.evs.api.fhir;

import static org.assertj.core.api.Assertions.assertThat;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.IParser;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.hl7.fhir.r5.model.OperationOutcome;
import org.hl7.fhir.r5.model.Parameters;
import org.hl7.fhir.r5.model.UriType;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.junit.jupiter.SpringExtension;

/**
 * Tests that R5 {@code ValueSet/$expand} rejects bad VCL implicit value set URLs with HTTP 400 and
 * an OperationOutcome naming the problem, and that POST with a non-VCL url is still refused.
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@AutoConfigureTestRestTemplate
class FhirR5ValueSetExpandVclInputValidationTests {

  private static final String NCIT = "(http://ncicb.nci.nih.gov/xml/owl/EVS/Thesaurus.owl)";

  private static final String VCL_URL_PREFIX = "http://fhir.org/VCL?v1=";

  private static IParser parser;

  @LocalServerPort private int port;

  @Autowired private TestRestTemplate restTemplate;

  @BeforeAll
  static void setUpOnce() {
    parser = FhirContext.forR5().newJsonParser();
  }

  private String getExpandEndpoint() {
    return "http://localhost:" + port + "/fhir/r5/ValueSet/" + FhirOperations.OPERATION_EXPAND;
  }

  /** Percent-encodes a value, with a space as %20, because VCL reads + as a literal plus. */
  private static String getEncoded(final String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
  }

  private ResponseEntity<String> fetchByGet(final String valueSetUrl) {
    return restTemplate.getForEntity(
        URI.create(getExpandEndpoint() + "?url=" + getEncoded(valueSetUrl)), String.class);
  }

  private ResponseEntity<String> fetchByPost(final String valueSetUrl) {
    final Parameters parameters = new Parameters();
    parameters.addParameter("url", new UriType(valueSetUrl));
    final HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    return restTemplate.postForEntity(
        getExpandEndpoint(),
        new HttpEntity<>(parser.encodeResourceToString(parameters), headers),
        String.class);
  }

  private static OperationOutcome.OperationOutcomeIssueComponent getIssue(
      final ResponseEntity<String> response) {
    return parser.parseResource(OperationOutcome.class, response.getBody()).getIssueFirstRep();
  }

  @Test
  void testUnknownSystemReturnsBadRequest() {
    assertThat(
            fetchByGet(VCL_URL_PREFIX + getEncoded("(http://example.org/foo)concept<<C3224"))
                .getStatusCode())
        .isEqualTo(HttpStatus.BAD_REQUEST);
  }

  @Test
  void testUnknownSystemNamesTheSystemWithoutListingLoadedOnes() {
    assertThat(
            getIssue(
                    fetchByGet(
                        VCL_URL_PREFIX + getEncoded("(http://example.org/foo)concept<<C3224")))
                .getDiagnostics())
        .isEqualTo("system: 'http://example.org/foo' isn't a code system of this server");
  }

  @Test
  void testUnknownSystemByPostReturnsBadRequest() {
    assertThat(
            fetchByPost(VCL_URL_PREFIX + getEncoded("(http://example.org/foo)concept<<C3224"))
                .getStatusCode())
        .isEqualTo(HttpStatus.BAD_REQUEST);
  }

  @Test
  void testMissingSystemIsInvalid() {
    assertThat(getIssue(fetchByGet(VCL_URL_PREFIX + getEncoded("concept<<C3224"))).getCode())
        .isEqualTo(OperationOutcome.IssueType.INVALID);
  }

  @Test
  void testSyntaxErrorIsInvalid() {
    assertThat(getIssue(fetchByGet(VCL_URL_PREFIX + getEncoded(NCIT + "concept<<"))).getCode())
        .isEqualTo(OperationOutcome.IssueType.INVALID);
  }

  @Test
  void testUnknownUrlParameterIsInvalid() {
    assertThat(
            getIssue(fetchByGet("http://fhir.org/VCL?v2=" + getEncoded(NCIT + "concept<<C3224")))
                .getCode())
        .isEqualTo(OperationOutcome.IssueType.INVALID);
  }

  @Test
  void testUnsupportedFilterIsNotSupported() {
    assertThat(
            getIssue(fetchByGet(VCL_URL_PREFIX + getEncoded(NCIT + "concept!!<C3224"))).getCode())
        .isEqualTo(OperationOutcome.IssueType.NOTSUPPORTED);
  }

  @Test
  void testUnsupportedFilterReturnsBadRequest() {
    assertThat(fetchByGet(VCL_URL_PREFIX + getEncoded(NCIT + "concept!!<C3224")).getStatusCode())
        .isEqualTo(HttpStatus.BAD_REQUEST);
  }

  @Test
  void testPostWithNonVclUrlIsStillNotAllowed() {
    assertThat(
            fetchByPost("http://ncicb.nci.nih.gov/xml/owl/EVS/Thesaurus.owl?fhir_vs")
                .getStatusCode())
        .isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
  }
}
