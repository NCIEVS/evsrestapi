package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import gov.nih.nci.evs.api.configuration.JacksonConfiguration;
import gov.nih.nci.evs.api.configuration.OpensearchConfiguration;
import gov.nih.nci.evs.api.model.Association;
import gov.nih.nci.evs.api.model.AssociationEntryResultList;
import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.ConceptResultList;
import gov.nih.nci.evs.api.model.IncludeParam;
import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.properties.ApplicationProperties;
import gov.nih.nci.evs.api.service.MetadataServiceImpl;
import gov.nih.nci.evs.api.service.OpenSearchServiceImpl;
import gov.nih.nci.evs.api.service.OpensearchQueryCacheService;
import gov.nih.nci.evs.api.service.OpensearchQueryServiceImpl;
import gov.nih.nci.evs.api.util.TerminologyUtils;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.provider.Arguments;
import org.opensearch.action.search.ClearScrollRequest;
import org.opensearch.action.search.SearchRequest;
import org.opensearch.action.search.SearchResponse;
import org.opensearch.action.search.SearchScrollRequest;
import org.opensearch.client.RequestOptions;
import org.opensearch.client.RestHighLevelClient;
import org.opensearch.client.indices.AnalyzeRequest;
import org.opensearch.client.indices.AnalyzeResponse;
import org.opensearch.common.unit.TimeValue;
import org.opensearch.data.client.orhlc.OpenSearchRestTemplate;
import org.opensearch.data.core.OpenSearchOperations;
import org.opensearch.index.query.QueryBuilders;
import org.opensearch.search.SearchHit;
import org.opensearch.search.builder.SearchSourceBuilder;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * Read-only matching tests against actual loaded terminology indexes. Metadata, licensing, source
 * records, and search all use real services; no synthetic records or mock catalogs are installed.
 * The independent oracle uses the loader's association-entry table, or a match-all source scroll.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
abstract class AbstractHasAssociationMatchingTests {

  private static final ObjectMapper MAPPER = new JacksonConfiguration().objectMapper();
  private static final int PAGE_SIZE = 10;
  private static final int SCROLL_PAGE_SIZE = 1000;
  private static final TimeValue SCROLL_LIFETIME = TimeValue.timeValueMinutes(2);
  private static final Map<String, List<ReferenceEntry>> REFERENCES = new ConcurrentHashMap<>();
  private RestHighLevelClient client;
  private OpensearchQueryServiceImpl catalog;
  private Terminology terminology;
  private Concept association;
  private Concept targetConcept;
  private List<Concept> associations;
  private List<ReferenceEntry> referenceEntries;
  private MockMvc mvc;

  @BeforeAll
  @SuppressWarnings("removal")
  void verifyRealTerminologyData() throws Exception {
    final OpensearchConfiguration configuration = new OpensearchConfiguration();
    ReflectionTestUtils.setField(
        configuration,
        "env",
        new MockEnvironment()
            .withProperty(
                "nci.evs.opensearch.server.host",
                getSetting("HAS_ASSOCIATION_TEST_HOST", "127.0.0.1"))
            .withProperty(
                "nci.evs.opensearch.server.port", getRequiredSetting("HAS_ASSOCIATION_TEST_PORT"))
            .withProperty(
                "nci.evs.opensearch.server.scheme",
                getSetting("HAS_ASSOCIATION_TEST_SCHEME", "http"))
            .withProperty("nci.evs.opensearch.timeout", "30000"));
    client = ReflectionTestUtils.invokeMethod(configuration, "client");
    final OpenSearchOperations operations = new OpenSearchRestTemplate(client);
    final TerminologyUtils terminologyUtils = new TerminologyUtils();
    ReflectionTestUtils.setField(
        terminologyUtils, "applicationProperties", new ApplicationProperties());
    final OpensearchQueryCacheService cache = new OpensearchQueryCacheService();
    ReflectionTestUtils.setField(cache, "operations", operations);
    catalog = new OpensearchQueryServiceImpl();
    ReflectionTestUtils.setField(catalog, "operations", operations);
    ReflectionTestUtils.setField(catalog, "termUtils", terminologyUtils);
    ReflectionTestUtils.setField(catalog, "cacheService", cache);

    terminology = terminologyUtils.getIndexedTerminology(getRequestedTerminology(), catalog, true);
    verifyLicenseConfiguration(terminology);
    verifyMapping(operations);
    terminologyUtils.checkLicense(terminology, getLicense());
    associations = catalog.getAssociations(terminology, new IncludeParam("minimal"));
    association =
        associations.stream()
            .filter(value -> getAssociationCode().equals(value.getCode()))
            .findFirst()
            .orElseThrow(
                () -> new AssertionError("Configured association is absent from real metadata"));
    targetConcept = getRealConcept(getTargetCode(), "synonyms");
    final Concept witness = getRealConcept(getWitnessCode(), "associations");
    assertThat(witness.getAssociations())
        .as("real source has selected association and target on one entry")
        .anyMatch(
            value ->
                getHasSelectedAssociation(value)
                    && getTargetCode().equals(value.getRelatedCode())
                    && targetConcept.getName().equals(value.getRelatedName()));
    assertThat(targetConcept.getVersion()).isEqualTo(terminology.getVersion());
    assertThat(witness.getVersion()).isEqualTo(terminology.getVersion());
    verifyNameAnalyzer();

    final String referenceKey =
        terminology.getIndexName() + ":" + terminology.getVersion() + ":" + association.getCode();
    referenceEntries = REFERENCES.get(referenceKey);
    if (referenceEntries == null) {
      referenceEntries = fetchReferenceEntries();
      REFERENCES.put(referenceKey, referenceEntries);
    }
    assertThat(referenceEntries).as("nonempty independently read association data").isNotEmpty();
    assertThat(referenceEntries)
        .anyMatch(
            value ->
                getWitnessCode().equals(value.sourceCode())
                    && getTargetCode().equals(value.targetCode()));

    final OpenSearchServiceImpl search = new OpenSearchServiceImpl();
    ReflectionTestUtils.setField(search, "operations", operations);
    final MetadataServiceImpl metadata = new MetadataServiceImpl();
    ReflectionTestUtils.setField(metadata, "osQueryService", catalog);
    ReflectionTestUtils.setField(metadata, "termUtils", terminologyUtils);
    final SearchController controller = new SearchController();
    controller.termUtils = terminologyUtils;
    controller.osQueryService = catalog;
    controller.metadataService = metadata;
    controller.openSearchService = search;
    mvc =
        MockMvcBuilders.standaloneSetup(controller)
            .addPlaceholderValue("nci.evs.application.contextPath", "/api/v1")
            .setMessageConverters(new MappingJackson2HttpMessageConverter(MAPPER))
            .build();
  }

  @AfterAll
  void closeReadOnlyClient() throws IOException {
    if (client != null) {
      client.close();
    }
  }

  protected String getRequestedTerminology() {
    return getSetting("NCIT_TERMINOLOGY", "ncit");
  }

  protected String getAssociationCode() {
    return "A14";
  }

  protected String getWitnessCode() {
    return "C3224";
  }

  protected String getTargetCode() {
    return "C9292";
  }

  protected String getTargetNameWord() {
    return "solid";
  }

  protected String getLicense() {
    return null;
  }

  protected void verifyLicenseConfiguration(final Terminology selectedTerminology) {
    assertThat(selectedTerminology.getMetadata().getLicenseText())
        .as("NCIt must use its actual unrestricted metadata")
        .isNull();
  }

  private Concept getRealConcept(final String code, final String include) {
    return catalog
        .getConcept(code, terminology, new IncludeParam(include))
        .orElseThrow(
            () ->
                new AssertionError(
                    "Configured witness/target is not a real concept in this release: " + code));
  }

  private boolean getHasSelectedAssociation(final Association value) {
    return Objects.equals(association.getCode(), value.getCode())
        || Objects.equals(association.getName(), value.getType());
  }

  private void verifyMapping(final OpenSearchOperations operations) {
    final JsonNode mapping =
        MAPPER.valueToTree(
            operations.indexOps(IndexCoordinates.of(terminology.getIndexName())).getMapping());
    final JsonNode field = mapping.path("properties").path("associations");
    assertThat(field.path("type").asText())
        .as(
            "real index must have current nested associations mapping; select a properly indexed"
                + " release")
        .isEqualTo("nested");
    assertThat(field.path("properties").path("relatedName").path("type").asText())
        .isEqualTo("text");
    assertThat(field.path("properties").path("relatedName").path("analyzer").asText("standard"))
        .as("independent word oracle requires the standard analyzer")
        .isEqualTo("standard");
  }

  private void verifyNameAnalyzer() throws IOException {
    final AnalyzeResponse analyzed =
        client
            .indices()
            .analyze(
                AnalyzeRequest.withField(
                    terminology.getIndexName(),
                    "associations.relatedName",
                    targetConcept.getName()),
                RequestOptions.DEFAULT);
    assertThat(
            analyzed.getTokens().stream()
                .map(AnalyzeResponse.AnalyzeToken::getTerm)
                .distinct()
                .toList())
        .containsExactlyInAnyOrderElementsOf(getNameTerms(targetConcept.getName()));
    assertThat(getNameTerms(targetConcept.getName())).contains(getTargetNameWord());
    assertThat(getTargetNameWord()).hasSizeGreaterThanOrEqualTo(3);
    assertThat(getNameTerms(targetConcept.getName()).size())
        .as("whole-name nonmatch needs a multiword real target")
        .isGreaterThan(1);
  }

  private List<ReferenceEntry> fetchReferenceEntries() throws Exception {
    final AssociationEntryResultList cached =
        catalog.getAssociationEntries(
            terminology.getTerminologyVersion(), association.getName(), 0, Integer.MAX_VALUE);
    if (!cached.getAssociationEntries().isEmpty()) {
      assertThat(cached.getTotal()).isEqualTo(cached.getAssociationEntries().size());
      return cached.getAssociationEntries().stream()
          .map(
              value -> {
                assertThat(value.getVersion()).isEqualTo(terminology.getVersion());
                assertThat(value.getAssociation()).isEqualTo(association.getName());
                return new ReferenceEntry(
                    value.getCode(),
                    association.getCode(),
                    value.getAssociation(),
                    value.getRelatedCode(),
                    getNameTerms(value.getRelatedName()));
              })
          .toList();
    }

    return fetchSourceReferenceEntries();
  }

  private List<ReferenceEntry> fetchSourceReferenceEntries() throws IOException {
    final SearchSourceBuilder source =
        new SearchSourceBuilder()
            .query(QueryBuilders.matchAllQuery())
            .trackTotalHits(true)
            .size(SCROLL_PAGE_SIZE)
            .sort("_doc")
            .fetchSource(new String[] {"code", "associations"}, null);
    SearchResponse response =
        client.search(
            new SearchRequest(terminology.getIndexName()).scroll(SCROLL_LIFETIME).source(source),
            RequestOptions.DEFAULT);
    final long expectedDocuments = response.getHits().getTotalHits().value();
    final List<ReferenceEntry> entries = new ArrayList<>();
    final Map<String, Set<String>> termsByName = new HashMap<>();
    String scrollId = response.getScrollId();
    long seenDocuments = 0;
    try {
      while (response.getHits().getHits().length > 0) {
        seenDocuments += response.getHits().getHits().length;
        addReferencePage(response.getHits().getHits(), entries, termsByName);
        response =
            client.scroll(
                new SearchScrollRequest(scrollId).scroll(SCROLL_LIFETIME), RequestOptions.DEFAULT);
        scrollId = response.getScrollId();
      }
      assertThat(seenDocuments)
          .as("complete independent source scroll")
          .isEqualTo(expectedDocuments);
    } finally {
      if (scrollId != null) {
        final ClearScrollRequest clear = new ClearScrollRequest();
        clear.addScrollId(scrollId);
        client.clearScroll(clear, RequestOptions.DEFAULT);
      }
    }

    return List.copyOf(entries);
  }

  private void addReferencePage(
      final SearchHit[] hits,
      final List<ReferenceEntry> entries,
      final Map<String, Set<String>> termsByName) {
    for (final SearchHit hit : hits) {
      final JsonNode concept = MAPPER.valueToTree(hit.getSourceAsMap());
      getReferenceAssociations(concept)
          .map(
              value ->
                  new ReferenceEntry(
                      concept.path("code").asText(),
                      value.path("code").asText(null),
                      value.path("type").asText(null),
                      value.path("relatedCode").asText(null),
                      termsByName.computeIfAbsent(
                          value.path("relatedName").asText(""),
                          AbstractHasAssociationMatchingTests::getNameTerms)))
          .forEach(entries::add);
    }
  }

  private Stream<JsonNode> getReferenceAssociations(final JsonNode concept) {
    final JsonNode values = concept.path("associations");
    if (!values.isArray()) {
      return Stream.empty();
    }

    return java.util.stream.StreamSupport.stream(values.spliterator(), false)
        .filter(
            value ->
                Objects.equals(association.getCode(), value.path("code").asText(null))
                    || Objects.equals(association.getName(), value.path("type").asText(null)));
  }

  private static Set<String> getNameTerms(final String name) {
    if (name == null) {
      return Set.of();
    }

    try (StandardAnalyzer analyzer = new StandardAnalyzer();
        TokenStream tokens = analyzer.tokenStream("name", name)) {
      final Set<String> terms = new HashSet<>();
      final CharTermAttribute term = tokens.addAttribute(CharTermAttribute.class);
      tokens.reset();
      while (tokens.incrementToken()) {
        terms.add(term.toString());
      }
      tokens.end();

      return Set.copyOf(terms);
    } catch (IOException exception) {
      throw new IllegalStateException(
          "Cannot analyze the independently read target name", exception);
    }
  }

  protected void assertMatchingConcepts(
      final AssociationInput associationInput, final TargetInput target) throws Exception {
    final List<String> expected = getExpectedCodes(associationInput.value(), target.getValue());
    final int witnessPosition = expected.indexOf(getWitnessCode());
    final int offset = Math.max(0, witnessPosition);
    final MockHttpServletRequestBuilder request =
        post("/api/v1/concept/{terminology}/search", terminology.getTerminologyVersion())
            .contentType(MediaType.APPLICATION_JSON)
            .accept(MediaType.APPLICATION_JSON)
            .param("include", "minimal")
            .param("pageSize", Integer.toString(PAGE_SIZE))
            .param("fromRecord", Integer.toString(offset))
            .content(target.getQuery(associationInput.value()).toString());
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
    final List<String> expectedPage =
        expected.subList(offset, Math.min(offset + PAGE_SIZE, expected.size()));

    assertThat(results.getTotal()).isEqualTo(expected.size());
    assertThat(results.getConcepts().stream().map(Concept::getCode).toList())
        .containsExactlyElementsOf(expectedPage);
    assertThat(results.getConcepts())
        .allSatisfy(value -> assertThat(value.getVersion()).isEqualTo(terminology.getVersion()));
    if (witnessPosition >= 0) {
      assertThat(results.getConcepts()).extracting(Concept::getCode).contains(getWitnessCode());
    }
  }

  private List<String> getExpectedCodes(final String associationValue, final String targetValue) {
    return referenceEntries.stream()
        .filter(
            value ->
                Objects.equals(associationValue, value.associationCode())
                    || Objects.equals(associationValue, value.associationName()))
        .filter(
            value ->
                targetValue == null
                    || Objects.equals(targetValue, value.targetCode())
                    || value.targetNameTerms().contains(targetValue))
        .map(ReferenceEntry::sourceCode)
        .distinct()
        .sorted()
        .toList();
  }

  protected static Stream<Arguments> getCases(
      final List<AssociationInput> associations, final List<TargetInput> targets) {
    return associations.stream()
        .flatMap(association -> targets.stream().map(target -> Arguments.of(association, target)));
  }

  protected List<AssociationInput> getValidAssociations() {
    if (association.getCode().equals(association.getName())) {
      return List.of(new AssociationInput("metadata code and name", association.getCode()));
    }

    return List.of(
        new AssociationInput("metadata code", association.getCode()),
        new AssociationInput("metadata name", association.getName()));
  }

  protected List<AssociationInput> getNonmatchingAssociations() {
    final String name = association.getName();
    final List<AssociationInput> values =
        List.of(
            new AssociationInput("absent from metadata", "__EVS_UNKNOWN_ASSOCIATION__"),
            new AssociationInput("case variant", name.toLowerCase(Locale.ROOT)),
            new AssociationInput("prefix", name.substring(0, name.length() - 1)),
            new AssociationInput("substring", name.substring(1)),
            new AssociationInput("misspelling", name + "x"),
            new AssociationInput("padded name", " " + name + " "),
            new AssociationInput("empty string", ""),
            new AssociationInput("whitespace", " "),
            new AssociationInput("wildcard literal", name + "*"));
    assertThat(values)
        .allSatisfy(
            value ->
                assertThat(associations)
                    .as("negative selector must not be any actual metadata code/name")
                    .noneMatch(
                        known ->
                            value.value().equals(known.getCode())
                                || value.value().equals(known.getName())));

    return values;
  }

  protected static List<TargetInput> getAbsentTargets() {
    return List.of(new OmittedTarget(), new PresentTarget("explicit null", null));
  }

  protected List<TargetInput> getValidTargets() {
    return List.of(
        new PresentTarget("real target code", getTargetCode()),
        new PresentTarget("real target name word", getTargetNameWord()));
  }

  protected List<TargetInput> getNonmatchingTargets() {
    final String word = getTargetNameWord();
    final String unknown = "__EVS_UNKNOWN_TARGET__";
    assertThat(catalog.checkConceptExists(unknown, terminology)).isFalse();
    final List<TargetInput> values =
        List.of(
            new PresentTarget("whole real multiword name", targetConcept.getName()),
            new PresentTarget("uppercase word", word.toUpperCase(Locale.ROOT)),
            new PresentTarget("unknown code", unknown),
            new PresentTarget("prefix", word.substring(0, word.length() - 1)),
            new PresentTarget("substring", word.substring(1)),
            new PresentTarget("misspelling", word + "x"),
            getAdditionalNonmatchingTarget(),
            new PresentTarget("padded word", " " + word + " "),
            new PresentTarget("empty string", ""),
            new PresentTarget("whitespace", " "),
            new PresentTarget("wildcard literal", word + "*"));
    assertThat(values)
        .allSatisfy(
            value ->
                assertThat(getExpectedCodes(association.getCode(), value.getValue()))
                    .as("negative target must independently match no actual entry: %s", value)
                    .isEmpty());

    return values;
  }

  protected TargetInput getAdditionalNonmatchingTarget() {
    final String synonymWord = "tumor";
    assertThat(targetConcept.getSynonyms())
        .anyMatch(value -> getNameTerms(value.getName()).contains(synonymWord));
    assertThat(getNameTerms(targetConcept.getName())).doesNotContain(synonymWord);

    return new PresentTarget("verified synonym-only word", synonymWord);
  }

  protected TargetInput getUnrelatedRealTarget(final String code) {
    getRealConcept(code, "minimal");

    return new PresentTarget("verified unrelated real target code", code);
  }

  protected static String getSetting(final String name, final String fallback) {
    final String configured = System.getenv(name);

    return configured == null || configured.isBlank() ? fallback : configured;
  }

  protected static String getRequiredSetting(final String name) {
    final String configured = System.getenv(name);
    assertThat(configured)
        .as("configure %s with real data/secret location; no synthetic fallback", name)
        .isNotBlank();

    return configured;
  }

  protected record AssociationInput(String description, String value) {
    @Override
    public String toString() {
      return description + "=" + value;
    }
  }

  protected interface TargetInput {
    ObjectNode getQuery(String association);

    String getValue();
  }

  private record OmittedTarget() implements TargetInput {
    @Override
    public ObjectNode getQuery(final String association) {
      return getQueryWithoutTarget(association);
    }

    @Override
    public String getValue() {
      return null;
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
    public String getValue() {
      return value;
    }

    @Override
    public String toString() {
      return description + "=" + value;
    }
  }

  private record ReferenceEntry(
      String sourceCode,
      String associationCode,
      String associationName,
      String targetCode,
      Set<String> targetNameTerms) {}

  private static ObjectNode getQueryWithoutTarget(final String association) {
    final ObjectNode query = MAPPER.createObjectNode();
    query.put("type", "HasAssociation");
    query.put("association", association);

    return query;
  }
}

/**
 * Uses actual MedDRA metadata, witnesses and genuine credentials; no synthetic or UI bypass path.
 */
abstract class AbstractLicensedHasAssociationMatchingTests
    extends AbstractHasAssociationMatchingTests {

  @Override
  protected String getRequestedTerminology() {
    return getSetting("MEDDRA_TERMINOLOGY", "mdr");
  }

  @Override
  protected String getAssociationCode() {
    return getSetting("MEDDRA_ASSOCIATION_CODE", "RQ");
  }

  @Override
  protected String getWitnessCode() {
    return getSetting("MEDDRA_WITNESS_CODE", "10000096");
  }

  @Override
  protected String getTargetCode() {
    return getSetting("MEDDRA_TARGET_CODE", "10000647");
  }

  @Override
  protected String getTargetNameWord() {
    return getSetting("MEDDRA_TARGET_NAME_WORD", "acute");
  }

  @Override
  protected String getLicense() {
    return getRequiredSetting("MEDDRA_LICENSE_KEY");
  }

  @Override
  protected void verifyLicenseConfiguration(final Terminology selectedTerminology) {
    assertThat(selectedTerminology.getMetadata().getLicenseText()).isNotBlank();
    assertThat(selectedTerminology.getMetadata().getLicenseCheck())
        .as("actual MedDRA metadata must enable genuine validation")
        .isNotBlank()
        .isNotEqualTo("DISABLED");
  }

  @Override
  protected TargetInput getAdditionalNonmatchingTarget() {
    return getUnrelatedRealTarget(getSetting("MEDDRA_NONMATCHING_TARGET_CODE", "20000022"));
  }
}
