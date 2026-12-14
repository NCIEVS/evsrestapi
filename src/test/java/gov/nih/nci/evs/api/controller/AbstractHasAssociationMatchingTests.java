package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import gov.nih.nci.evs.api.configuration.JacksonConfiguration;
import gov.nih.nci.evs.api.configuration.OpensearchConfiguration;
import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.ConceptResultList;
import gov.nih.nci.evs.api.model.IncludeParam;
import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.model.TerminologyMetadata;
import gov.nih.nci.evs.api.properties.ApplicationProperties;
import gov.nih.nci.evs.api.service.OpenSearchServiceImpl;
import gov.nih.nci.evs.api.service.OpensearchQueryService;
import gov.nih.nci.evs.api.support.es.IndexMetadata;
import gov.nih.nci.evs.api.util.TerminologyUtils;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.provider.Arguments;
import org.opensearch.action.admin.indices.delete.DeleteIndexRequest;
import org.opensearch.action.admin.indices.refresh.RefreshRequest;
import org.opensearch.action.bulk.BulkRequest;
import org.opensearch.action.bulk.BulkResponse;
import org.opensearch.action.index.IndexRequest;
import org.opensearch.client.RequestOptions;
import org.opensearch.client.RestHighLevelClient;
import org.opensearch.data.client.orhlc.OpenSearchRestTemplate;
import org.opensearch.data.core.OpenSearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * Runs HasAssociation matching through MVC, real query construction and a disposable OpenSearch
 * index. Only terminology catalog/role discovery is stubbed; search results and licensing are not.
 * See the matching fixture README for the independent oracle and opt-in environment variables.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
abstract class AbstractHasAssociationMatchingTests {

  protected static final List<String> SOURCES_WITH_ASSOCIATION =
      List.of("I", "P01", "P02", "P03", "P04", "T_TEST");

  protected static final List<String> SOURCES_WITH_ASSOCIATION_TO_TARGET =
      List.of("P01", "P03", "T_TEST");

  private static final ObjectMapper MAPPER = new JacksonConfiguration().objectMapper();
  private static final String FIXTURE_VERSION = "matching-fixture";
  private final String index = "evs-hasassociation-matching-" + UUID.randomUUID();
  private RestHighLevelClient client;
  private boolean hasCreatedIndex;
  private MockMvc mvc;

  @BeforeAll
  @SuppressWarnings("removal")
  void setUpMatchingFixture() throws Exception {
    final Terminology terminology = getTerminology();
    final OpensearchConfiguration configuration = new OpensearchConfiguration();
    ReflectionTestUtils.setField(
        configuration,
        "env",
        new MockEnvironment()
            .withProperty("nci.evs.opensearch.server.host", "127.0.0.1")
            .withProperty(
                "nci.evs.opensearch.server.port", System.getenv("HAS_ASSOCIATION_TEST_PORT"))
            .withProperty("nci.evs.opensearch.server.scheme", "http")
            .withProperty("nci.evs.opensearch.timeout", "10000"));
    client = ReflectionTestUtils.invokeMethod(configuration, "client");
    final OpenSearchOperations operations = new OpenSearchRestTemplate(client);
    final IndexOperations indexOperations = operations.indexOps(IndexCoordinates.of(index));
    hasCreatedIndex = indexOperations.create();
    assertThat(hasCreatedIndex).as("create owned fixture index").isTrue();
    assertThat(indexOperations.putMapping(indexOperations.createMapping(Concept.class))).isTrue();
    indexFixture(terminology);

    final IndexMetadata metadata = new IndexMetadata();
    metadata.setTerminology(terminology);
    metadata.setCompleted(true);
    final OpensearchQueryService catalog = mock(OpensearchQueryService.class);
    when(catalog.getIndexMetadata(true)).thenReturn(List.of(metadata));
    when(catalog.getRoles(eq(terminology), any(IncludeParam.class))).thenReturn(List.of());

    final TerminologyUtils terminologyUtils = new TerminologyUtils();
    ReflectionTestUtils.setField(
        terminologyUtils, "applicationProperties", new ApplicationProperties());
    final OpenSearchServiceImpl search = new OpenSearchServiceImpl();
    ReflectionTestUtils.setField(search, "operations", operations);
    final SearchController controller = new SearchController();
    controller.termUtils = terminologyUtils;
    controller.osQueryService = catalog;
    controller.openSearchService = search;
    mvc =
        MockMvcBuilders.standaloneSetup(controller)
            .addPlaceholderValue("nci.evs.application.contextPath", "/api/v1")
            .setMessageConverters(new MappingJackson2HttpMessageConverter(MAPPER))
            .build();
  }

  @AfterAll
  void removeMatchingFixture() throws Exception {
    if (client == null) {
      return;
    }

    try {
      if (hasCreatedIndex) {
        client.indices().delete(new DeleteIndexRequest(index), RequestOptions.DEFAULT);
      }
    } finally {
      client.close();
    }
  }

  protected String getTerminologyName() {
    return "ncit";
  }

  protected TerminologyMetadata getMetadata() {
    return new TerminologyMetadata();
  }

  protected String getLicense() {
    return null;
  }

  private Terminology getTerminology() {
    final Terminology terminology = new Terminology();
    terminology.setTerminology(getTerminologyName());
    terminology.setVersion(FIXTURE_VERSION);
    terminology.setTerminologyVersion(getTerminologyName() + "_" + FIXTURE_VERSION);
    terminology.setIndexName(index);
    terminology.setLatest(true);
    terminology.setMetadata(getMetadata());

    return terminology;
  }

  private void indexFixture(final Terminology terminology) throws Exception {
    try (InputStream fixture =
        getClass().getResourceAsStream("/hasassociation/matching-concepts.json")) {
      assertThat(fixture).as("bundled independent matching fixture").isNotNull();
      final BulkRequest bulk = new BulkRequest();
      for (final JsonNode entry : MAPPER.readTree(fixture)) {
        final ObjectNode concept = (ObjectNode) entry;
        concept.put("terminology", terminology.getTerminology());
        concept.put("version", FIXTURE_VERSION);
        bulk.add(
            new IndexRequest(index)
                .id(concept.path("code").asText())
                .source(MAPPER.convertValue(concept, new TypeReference<Map<String, Object>>() {})));
      }

      final BulkResponse indexed = client.bulk(bulk, RequestOptions.DEFAULT);
      assertThat(indexed.hasFailures())
          .as("index fixture documents: %s", indexed.buildFailureMessage())
          .isFalse();
      client.indices().refresh(new RefreshRequest(index), RequestOptions.DEFAULT);
    }
  }

  protected void assertMatchingConcepts(
      final AssociationInput association,
      final TargetInput target,
      final List<String> expectedCodes)
      throws Exception {
    final MockHttpServletRequestBuilder request =
        post("/api/v1/concept/{terminology}/search", getTerminologyName())
            .contentType(MediaType.APPLICATION_JSON)
            .accept(MediaType.APPLICATION_JSON)
            .param("include", "minimal")
            .param("pageSize", "10")
            .param("fromRecord", "0")
            .content(target.getQuery(association.value()).toString());
    final String license = getLicense();
    if (license != null) {
      request.header("X-EVSRESTAPI-License-Key", license);
    }

    final String content =
        mvc.perform(request)
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    final ConceptResultList results = MAPPER.readValue(content, ConceptResultList.class);

    assertThat(results.getTotal()).isEqualTo(expectedCodes.size());
    assertThat(results.getConcepts().stream().map(Concept::getCode).toList())
        .containsExactlyElementsOf(expectedCodes);
  }

  protected static Stream<Arguments> getCases(
      final List<AssociationInput> associations, final List<TargetInput> targets) {
    return associations.stream()
        .flatMap(association -> targets.stream().map(target -> Arguments.of(association, target)));
  }

  protected static List<AssociationInput> getValidAssociations() {
    return List.of(
        new AssociationInput("code", "A_TEST"),
        new AssociationInput("name", "Example_Association"));
  }

  protected static List<AssociationInput> getNonmatchingAssociations() {
    return List.of(
        new AssociationInput("unknown", "ASSOCIATION_UNKNOWN"),
        new AssociationInput("case variant", "example_association"),
        new AssociationInput("prefix", "Example_"),
        new AssociationInput("substring", "ample_Assoc"),
        new AssociationInput("misspelling", "Example_Associaton"),
        new AssociationInput("padded name", " Example_Association "),
        new AssociationInput("empty string", ""),
        new AssociationInput("whitespace", " "),
        new AssociationInput("wildcard literal", "Example_*"));
  }

  protected static List<TargetInput> getAbsentTargets() {
    return List.of(new OmittedTarget(), new PresentTarget("explicit null", null));
  }

  protected static List<TargetInput> getValidTargets() {
    return List.of(
        new PresentTarget("code", "T_TEST"), new PresentTarget("indexed name word", "blue"));
  }

  protected static List<TargetInput> getNonmatchingTargets() {
    return List.of(
        new PresentTarget("whole multiword name", "Blue River Entity"),
        new PresentTarget("uppercase word", "BLUE"),
        new PresentTarget("unknown", "TARGET_UNKNOWN"),
        new PresentTarget("prefix", "blu"),
        new PresentTarget("substring", "lue"),
        new PresentTarget("misspelling", "bleu"),
        new PresentTarget("synonym only", "azure"),
        new PresentTarget("padded word", " blue "),
        new PresentTarget("empty string", ""),
        new PresentTarget("whitespace", " "),
        new PresentTarget("wildcard literal", "blu*"));
  }

  protected record AssociationInput(String description, String value) {
    @Override
    public String toString() {
      return description;
    }
  }

  protected interface TargetInput {
    ObjectNode getQuery(String association);
  }

  private record OmittedTarget() implements TargetInput {
    @Override
    public ObjectNode getQuery(final String association) {
      return getQueryWithoutTarget(association);
    }

    @Override
    public String toString() {
      return "omitted";
    }
  }

  private record PresentTarget(String description, String value) implements TargetInput {
    @Override
    public ObjectNode getQuery(final String association) {
      final ObjectNode query = getQueryWithoutTarget(association);
      query.put("target", value);

      return query;
    }

    @Override
    public String toString() {
      return description;
    }
  }

  private static ObjectNode getQueryWithoutTarget(final String association) {
    final ObjectNode query = MAPPER.createObjectNode();
    query.put("type", "HasAssociation");
    query.put("association", association);

    return query;
  }
}

/** Adds genuine MedDRA credential validation; it never supplies a UI bypass or mocks licensing. */
abstract class AbstractLicensedHasAssociationMatchingTests
    extends AbstractHasAssociationMatchingTests {

  @Override
  protected String getTerminologyName() {
    return "mdr";
  }

  @Override
  protected TerminologyMetadata getMetadata() {
    final String licenseCheck = System.getenv("MEDDRA_LICENSE_CHECK");
    assertThat(licenseCheck)
        .as("MEDDRA_LICENSE_CHECK must be the real operational MedDRA license-check template")
        .isNotBlank()
        .startsWith("POST;https://");
    final TerminologyMetadata metadata = new TerminologyMetadata();
    metadata.setUiLabel("MedDRA");
    metadata.setLicenseText("MedDRA license required");
    metadata.setLicenseCheck(licenseCheck);

    return metadata;
  }

  @Override
  protected String getLicense() {
    final String license = System.getenv("MEDDRA_LICENSE_KEY");
    assertThat(license).as("genuine MEDDRA_LICENSE_KEY").isNotBlank();

    return license;
  }
}
