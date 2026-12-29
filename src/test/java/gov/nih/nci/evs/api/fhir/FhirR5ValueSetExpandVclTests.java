package gov.nih.nci.evs.api.fhir;

import static org.assertj.core.api.Assertions.assertThat;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.IParser;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.hl7.fhir.r5.model.IntegerType;
import org.hl7.fhir.r5.model.Parameters;
import org.hl7.fhir.r5.model.UriType;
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
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.junit.jupiter.SpringExtension;

/**
 * Tests that R5 {@code ValueSet/$expand} expands a VCL implicit value set URL sent by GET or POST,
 * against frozen NCIt 25.12e. Expected totals match the JSON hierarchy search for Melanoma (C3224).
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@AutoConfigureTestRestTemplate
class FhirR5ValueSetExpandVclTests {

  private static final String NCIT_25_12E =
      "(http://ncicb.nci.nih.gov/xml/owl/EVS/Thesaurus.owl|25.12e)";

  /** Melanoma and everything below it. */
  private static final String MELANOMA_IS_A = NCIT_25_12E + "concept<<C3224";

  private static final int MELANOMA_IS_A_TOTAL = 308;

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

  private static String getVclUrl(final String expression) {
    return VCL_URL_PREFIX + getEncoded(expression);
  }

  private ValueSet fetchByGet(final String expression) {
    final URI uri = URI.create(getExpandEndpoint() + "?url=" + getEncoded(getVclUrl(expression)));
    final ResponseEntity<String> response = restTemplate.getForEntity(uri, String.class);
    return parser.parseResource(ValueSet.class, response.getBody());
  }

  private ValueSet fetchByPost(final String expression) {
    final Parameters parameters = new Parameters();
    parameters.addParameter("url", new UriType(getVclUrl(expression)));
    parameters.addParameter("count", new IntegerType(1));
    final HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    final ResponseEntity<String> response =
        restTemplate.postForEntity(
            getExpandEndpoint(),
            new HttpEntity<>(parser.encodeResourceToString(parameters), headers),
            String.class);
    return parser.parseResource(ValueSet.class, response.getBody());
  }

  @Test
  void testGetExpandsVclUrl() {
    assertThat(fetchByGet(MELANOMA_IS_A).getExpansion().getTotal()).isEqualTo(MELANOMA_IS_A_TOTAL);
  }

  @Test
  void testPostExpandsVclUrl() {
    assertThat(fetchByPost(MELANOMA_IS_A).getExpansion().getTotal()).isEqualTo(MELANOMA_IS_A_TOTAL);
  }

  @Test
  void testExpansionKeepsVclUrl() {
    assertThat(fetchByGet(MELANOMA_IS_A).getUrl()).isEqualTo(getVclUrl(MELANOMA_IS_A));
  }

  @Test
  void testExpressionWithSpacesExpands() {
    assertThat(
            fetchByGet(NCIT_25_12E + "(concept<<C3224 - concept<<C3224)").getExpansion().getTotal())
        .isZero();
  }
}
