package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.core.type.TypeReference;
import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.Property;
import gov.nih.nci.evs.api.model.StatisticsEntry;
import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.model.TerminologyMetadata;
import gov.nih.nci.evs.api.model.TerminologyStats;
import gov.nih.nci.evs.api.properties.TestProperties;
import gov.nih.nci.evs.api.service.OpensearchQueryService;
import gov.nih.nci.evs.api.util.ConceptUtils;
import gov.nih.nci.evs.api.util.TerminologyUtils;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** Integration tests for MetadataController. */
@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
public class MetadataControllerTests {

  /** The logger. */
  private static final Logger log = LoggerFactory.getLogger(MetadataControllerTests.class);

  /** The mvc. */
  @Autowired private MockMvc mvc;

  /** The term utils. */
  @Autowired private TerminologyUtils termUtils;

  /** The os query service. */
  @Autowired private OpensearchQueryService osQueryService;

  /** The test properties. */
  @Autowired TestProperties testProperties;

  /** The base url. */
  private String baseUrl = "";

  /** Sets the up. */
  @BeforeEach
  public void setUp() {

    baseUrl = "/api/v1/metadata";
  }

  /**
   * Test get property links.
   *
   * @throws Exception the exception
   */
  @Test
  public void testGetPropertyLinks() throws Exception {
    MvcResult result =
        mvc.perform(get(baseUrl + "/propertyLinks")).andExpect(status().isOk()).andReturn();
    Map<String, String> links =
        ThreadLocalMapper.get()
            .readValue(
                result.getResponse().getContentAsString(),
                new TypeReference<>() {
                  // n/a
                });

    assertThat(links).containsKey("FDA_UNII_Code");
    assertThat(links.get("FDA_UNII_Code")).contains("${code}");
    assertThat(links.values()).allSatisfy(value -> assertThat(value).contains("${code}"));
  }

  @Test
  /**
   * test get trailing slash 404
   *
   * @throws Exception
   */
  public void testGetTrailingSlashMetadata() throws Exception {
    String url = baseUrl + "/terminologies/";
    log.info("Testing url - " + url);
    mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
  }

  /**
   * Returns the associations.
   *
   * @throws Exception the exception
   */
  @Test
  public void testGetTerminologies() throws Exception {

    String url = baseUrl + "/terminologies";
    log.info("Testing url - " + url);

    MvcResult result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    String content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    List<Terminology> list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(list).isNotEmpty();
    assertThat(list.stream().map(t -> t.getTerminology())).contains("ncit");
    assertThat(list.stream().map(t -> t.getTerminology())).contains("ncim");
    assertThat(list.stream().map(t -> t.getTerminology())).contains("mdr");

    url = baseUrl + "/terminologies?terminology=ncit&latest=true";
    log.info("Testing url - " + url);

    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    for (Terminology term : list) {
      assertThat(term.getLatest() == true);
      assertThat(term.getTerminology() == "ncit");
    }

    url = baseUrl + "/terminologies?terminology=ncit&tags=monthly";
    log.info("Testing url - " + url);

    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    for (Terminology term : list) {
      assertThat(term.getTags().get("monthly") == "true");
      assertThat(term.getTerminology() == "ncit");
    }

    url = baseUrl + "/terminologies?tags=monthly&latest=true";
    log.info("Testing url - " + url);

    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    for (Terminology term : list) {
      assertThat(term.getTags().get("monthly") == "true");
      assertThat(term.getLatest() == true);
    }

    url = baseUrl + "/terminologies?terminology=ncit&tags=monthly&latest=true";
    log.info("Testing url - " + url);

    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    for (Terminology term : list) {
      assertThat(term.getTags().get("monthly") == "true");
      assertThat(term.getLatest() == true);
      assertThat(term.getTerminology() == "ncit");
    }
  }

  /**
   * Test terminology list responses do not include terminology stats.
   *
   * @throws Exception the exception
   */
  @Test
  public void testGetTerminologyListDoesNotIncludeStats() throws Exception {

    final String url = baseUrl + "/terminologies";
    log.info("Testing url - " + url);

    final MvcResult result =
        mvc.perform(get(url).param("terminology", "ncit")).andExpect(status().isOk()).andReturn();
    final String content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    final List<Terminology> list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(list).isNotEmpty();
    assertThat(content).doesNotContain("\"stats\"");
    assertThat(list).allMatch(terminology -> terminology.getStats() == null);
  }

  /**
   * Test get metadata overview.
   *
   * @throws Exception the exception
   */
  @Test
  public void testGetOverviewMetadata() throws Exception {

    String url = baseUrl + "/ncit";
    log.info("Testing url - " + url);

    MvcResult result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    String content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    Map<String, List<Concept>> metadata =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<Map<String, List<Concept>>>() {
                  // n/a
                });
    assertThat(metadata).isNotEmpty();

    // check that all metadata groups are present for NCIt
    assertThat(metadata.get("associations")).isNotEmpty();
    assertThat(metadata.get("properties")).isNotEmpty();
    assertThat(metadata.get("qualifiers")).isNotEmpty();
    assertThat(metadata.get("roles")).isNotEmpty();
    assertThat(metadata.get("termTypes")).isNotEmpty();
    assertThat(metadata.get("sources")).isNotEmpty();
    assertThat(metadata.get("definitionTypes")).isNotEmpty();
    assertThat(metadata.get("synonymTypes")).isNotEmpty();
    // check that each entry is sorted by code
    for (List<Concept> concepts : metadata.values()) {
      assertThat(
          concepts.stream()
              .map(Concept::getCode)
              .collect(Collectors.toList())
              .equals(
                  concepts.stream().map(Concept::getCode).sorted().collect(Collectors.toList())));
    }
  }

  /**
   * Test get terminology metadata.
   *
   * @throws Exception the exception
   */
  @Test
  public void testGetTerminologyMetadata() throws Exception {

    // Test NCIt
    String url = baseUrl + "/terminologies?terminology=ncit&tag=monthly&latest=true";
    log.info("Testing url - " + url);

    MvcResult result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    String content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    List<Terminology> list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(list).isNotEmpty();
    Terminology term = list.get(0);
    assertThat(term.getMetadata()).isNotNull();
    // term types are no longer returned with the terminology metadata
    // these are retrievable from the /termTypes metdata endpoint
    // assertThat(term.getMetadata().getTermTypes().size()).isGreaterThan(10);

    // Test NCIm
    url = baseUrl + "/terminologies?terminology=ncim&latest=true";
    log.info("Testing url - " + url);

    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(list).isNotEmpty();
    term = list.get(0);
    assertThat(term.getMetadata()).isNotNull();
    // term types are no longer returned with the terminology metadata
    // these are retrievable from the /termTypes metdata endpoint
    // assertThat(term.getMetadata().getTermTypes().size()).isGreaterThan(10);

    // Test mdr
    url = baseUrl + "/terminologies?terminology=mdr&latest=true";
    log.info("Testing url - " + url);

    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(list).isNotEmpty();
    term = list.get(0);
    assertThat(term.getMetadata()).isNotNull();
    // term types are no longer returned with the terminology metadata
    // these are retrievable from the /termTypes metdata endpoint
    // assertThat(term.getMetadata().getTermTypes().size()).isGreaterThan(5);

  }

  /**
   * Test get hierarchy flag.
   *
   * @throws Exception the exception
   */
  @Test
  public void testGetHierarchy() throws Exception {

    String url = baseUrl + "/terminologies?terminology=ncit&tag=monthly&latest=true";
    log.info("Testing url - " + url);

    MvcResult result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    String content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    List<Terminology> list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });

    for (Terminology term : list) {
      assertThat(term.getMetadata().getHierarchy() == true);
    }

    url = baseUrl + "/terminologies?terminology=ncim";
    log.info("Testing url - " + url);

    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });

    for (Terminology term : list) {
      assertThat(term.getMetadata().getHierarchy() == null);
    }

    url = baseUrl + "/terminologies?terminology=mdr";
    log.info("Testing url - " + url);

    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });

    for (Terminology term : list) {
      assertThat(term.getMetadata().getHierarchy() == true);
    }
  }

  /**
   * Test get associations.
   *
   * @throws Exception the exception
   */
  @Test
  public void testGetAssociations() throws Exception {

    final String url = baseUrl + "/ncit/associations";
    log.info("Testing url - " + url);

    final MvcResult result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    final String content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    final List<Concept> list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                });
    assertThat(list).isNotEmpty();
    // Assert that no cases involve a concept with a name having a space
    assertThat(list.stream().filter(c -> c.getName().contains(" ")).count()).isEqualTo(0);
    // check that associations are sorted by code
    assertThat(
        list.stream()
            .map(Concept::getCode)
            .collect(Collectors.toList())
            .equals(list.stream().map(Concept::getCode).sorted().collect(Collectors.toList())));
  }

  /**
   * Test get associations with list.
   *
   * @throws Exception the exception
   */
  @Test
  public void testGetAssociationsWithList() throws Exception {

    // NOTE, this includes a middle association label that is bogus.
    final String url =
        baseUrl + "/ncit/associations?list=Concept_In_Subset,XYZ,A23&include=summary";
    log.info("Testing url - " + url);

    final MvcResult result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    final String content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    final List<Concept> list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                });
    assertThat(list).isNotEmpty();
    assertThat(list.size()).isEqualTo(2);
    assertThat(list.get(0).getSynonyms()).isNotEmpty();
    assertThat(list.get(0).getDefinitions()).isNotEmpty();
  }

  /**
   * Test get association.
   *
   * @throws Exception the exception
   */
  @Test
  public void testGetAssociation() throws Exception {
    String url = null;
    MvcResult result = null;
    String content = null;
    Concept concept = null;

    // Test with "by code"
    url = baseUrl + "/ncit/association/A8";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info(" content = " + content);
    concept = ThreadLocalMapper.get().readValue(content, Concept.class);
    assertThat(concept.getName()).isEqualTo("Concept_In_Subset");
    assertThat(concept.getCode()).isEqualTo("A8");
    assertThat(concept.getSynonyms()).isNotEmpty();

    // Test with "by code" with include=full
    url = baseUrl + "/ncit/association/A8?include=full";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info(" content = " + content);
    concept = ThreadLocalMapper.get().readValue(content, Concept.class);
    assertThat(concept.getCode()).isEqualTo("A8");
    // Even full doesn't include descendants and paths
    assertThat(concept.getDescendants()).isEmpty();
    assertThat(concept.getPaths()).isNull();
    // Hidden fields are not present
    assertThat(concept.getSynonyms().stream().filter(s -> s.getNormName() != null).count())
        .isEqualTo(0);
    assertThat(concept.getSynonyms().stream().filter(s -> s.getStemName() != null).count())
        .isEqualTo(0);
    // Test with "by label"
    url = baseUrl + "/ncit/association/Concept_In_Subset";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info(" content = " + content);
    concept = ThreadLocalMapper.get().readValue(content, Concept.class);
    assertThat(concept.getName()).isEqualTo("Concept_In_Subset");
    assertThat(concept.getCode()).isEqualTo("A8");
    assertThat(concept.getSynonyms()).isNotEmpty();

    // Test with comma separated list
    url = baseUrl + "/ncit/association/A15,A12";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);

    // Test with comma separated list
    url = baseUrl + "/ncit/association/A15,Concept_In_Subset";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
  }

  /**
   * Test bad get association.
   *
   * @throws Exception the exception
   */
  @Test
  public void testBadGetAssociation() throws Exception {
    String url = null;
    MvcResult result = null;
    String content = null;

    // Bad terminology
    url = baseUrl + "/ncitXXX/association/A8";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);

    // Bad lookup (code style)
    url = baseUrl + "/ncit/association/P123456";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);

    // Bad lookup (code style)
    url = baseUrl + "/ncit/association/A";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);

    // Bad lookup (label style)
    url = baseUrl + "/ncit/association/Concept_Out_Of_Subset";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);

    // Bad lookup (not an association)
    url = baseUrl + "/ncit/association/P90";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
  }

  /**
   * Test get roles.
   *
   * @throws Exception the exception
   */
  @Test
  public void testGetRoles() throws Exception {

    final String url = baseUrl + "/ncit/roles";
    log.info("Testing url - " + url);

    final MvcResult result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    final String content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    final List<Concept> list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                });
    assertThat(list).isNotEmpty();
    // Assert that no cases involve a concept with a name having a space
    assertThat(list.stream().filter(c -> c.getName().contains(" ")).count()).isEqualTo(0);
    // check that roles are sorted by code
    assertThat(
        list.stream()
            .map(Concept::getCode)
            .collect(Collectors.toList())
            .equals(list.stream().map(Concept::getCode).sorted().collect(Collectors.toList())));
  }

  /**
   * Test get roles with list.
   *
   * @throws Exception the exception
   */
  @Test
  public void testGetRolesWithList() throws Exception {

    // NOTE, this includes a middle role label that is bogus.
    final String url = baseUrl + "/ncit/roles?list=Conceptual_Part_Of,XYZ,R123&include=summary";
    log.info("Testing url - " + url);

    final MvcResult result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    final String content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    final List<Concept> list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                });
    assertThat(list).isNotEmpty();
    assertThat(list.size()).isEqualTo(2);
    assertThat(list.get(0).getSynonyms()).isNotEmpty();
    assertThat(list.get(0).getDefinitions()).isNotEmpty();
  }

  /**
   * Test get role.
   *
   * @throws Exception the exception
   */
  @Test
  public void testGetRole() throws Exception {
    String url = null;
    MvcResult result = null;
    String content = null;
    Concept concept = null;

    // Test with "by code"
    url = baseUrl + "/ncit/role/R27";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info(" content = " + content);
    concept = ThreadLocalMapper.get().readValue(content, Concept.class);
    assertThat(concept.getName()).isEqualTo("Conceptual_Part_Of");
    assertThat(concept.getCode()).isEqualTo("R27");
    assertThat(concept.getSynonyms()).isNotEmpty();

    // Test with "by code", include=full
    url = baseUrl + "/ncit/role/R27?include=full";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info(" content = " + content);
    concept = ThreadLocalMapper.get().readValue(content, Concept.class);
    assertThat(concept.getCode()).isEqualTo("R27");
    // Even full doesn't include descendants and paths
    assertThat(concept.getDescendants()).isEmpty();
    assertThat(concept.getPaths()).isNull();
    // Hidden fields are not present
    assertThat(concept.getSynonyms().stream().filter(s -> s.getNormName() != null).count())
        .isEqualTo(0);
    assertThat(concept.getSynonyms().stream().filter(s -> s.getStemName() != null).count())
        .isEqualTo(0);
    // Test with "by label"
    url = baseUrl + "/ncit/role/Conceptual_Part_Of";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info(" content = " + content);
    concept = ThreadLocalMapper.get().readValue(content, Concept.class);
    assertThat(concept.getName()).isEqualTo("Conceptual_Part_Of");
    assertThat(concept.getCode()).isEqualTo("R27");
    assertThat(concept.getSynonyms()).isNotEmpty();

    // Test with comma separated list
    url = baseUrl + "/ncit/role/R27,R100";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);

    // Test with comma separated list
    url = baseUrl + "/ncit/role/R100,Conceptual_Part_Of";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
  }

  /**
   * Test bad get role.
   *
   * @throws Exception the exception
   */
  @Test
  public void testBadGetRole() throws Exception {
    String url = null;
    MvcResult result = null;
    String content = null;

    // Bad terminology
    url = baseUrl + "/ncitXXX/role/R27";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);

    // Bad lookup (code style)
    url = baseUrl + "/ncit/role/A123456";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);

    // Bad lookup (code style)
    url = baseUrl + "/ncit/role/R";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);

    // Bad lookup (label style)
    url = baseUrl + "/ncit/role/Not_A_Role";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);

    // Bad lookup (not a role)
    url = baseUrl + "/ncit/role/P90";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
  }

  /**
   * Test get properties.
   *
   * @throws Exception the exception
   */
  @Test
  public void testGetProperties() throws Exception {

    String url = baseUrl + "/ncit/properties";
    log.info("Testing url - " + url);

    MvcResult result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    String content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    List<Concept> list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                });
    assertThat(list).isNotEmpty();

    // BAC: this is not true anymore because we've
    // Assert that no cases involve a concept with a name having a space
    // assertThat(list.stream().filter(c -> c.getName().contains("
    // ")).count()).isEqualTo(0);

    // In "minimal" mode (which is default), there shouldn't be any rdfs:labels
    assertThat(
            list.stream()
                .filter(
                    c ->
                        c.getSynonyms().stream()
                                .filter(s -> s.getType().equals("rdfs:label"))
                                .count()
                            > 0)
                .count())
        .isEqualTo(0);
    // check that properties are sorted by code
    assertThat(
        list.stream()
            .map(Concept::getCode)
            .collect(Collectors.toList())
            .equals(list.stream().map(Concept::getCode).sorted().collect(Collectors.toList())));
  }

  /**
   * Test get properties with list.
   *
   * @throws Exception the exception
   */
  @Test
  public void testGetPropertiesWithList() throws Exception {

    String url = null;
    MvcResult result = null;
    String content = null;
    List<Concept> list = null;

    // NOTE, this includes a middle property label that is bogus.
    url = baseUrl + "/ncit/properties?list=Chemical_Formula,XYZ,P216&include=summary";
    log.info("Testing url - " + url);

    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                });
    assertThat(list).isNotEmpty();
    assertThat(list.size()).isEqualTo(2);
    assertThat(list.get(0).getSynonyms()).isNotEmpty();
    assertThat(list.get(0).getDefinitions()).isNotEmpty();
  }

  /**
   * Test get property.
   *
   * @throws Exception the exception
   */
  @Test
  public void testGetProperty() throws Exception {
    String url = null;
    MvcResult result = null;
    String content = null;
    Concept concept = null;

    // Test with "by code"
    url = baseUrl + "/ncit/property/P350";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info(" content = " + content);
    concept = ThreadLocalMapper.get().readValue(content, Concept.class);
    assertThat(concept.getName()).isEqualTo("Chemical_Formula");
    assertThat(concept.getCode()).isEqualTo("P350");
    assertThat(concept.getSynonyms()).isNotEmpty();

    // Test with "by code", include=full
    url = baseUrl + "/ncit/property/P350?include=full";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info(" content = " + content);
    concept = ThreadLocalMapper.get().readValue(content, Concept.class);
    assertThat(concept.getCode()).isEqualTo("P350");
    // Even full doesn't include descendants and paths
    assertThat(concept.getDescendants()).isEmpty();
    assertThat(concept.getPaths()).isNull();
    // Hidden fields are not present
    assertThat(concept.getSynonyms().stream().filter(s -> s.getNormName() != null).count())
        .isEqualTo(0);
    assertThat(concept.getSynonyms().stream().filter(s -> s.getStemName() != null).count())
        .isEqualTo(0);

    // Test with "by label"
    url = baseUrl + "/ncit/property/Chemical_Formula";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info(" content = " + content);
    concept = ThreadLocalMapper.get().readValue(content, Concept.class);
    assertThat(concept.getName()).isEqualTo("Chemical_Formula");
    assertThat(concept.getCode()).isEqualTo("P350");
    assertThat(concept.getSynonyms()).isNotEmpty();

    // Test with comma separated list
    url = baseUrl + "/ncit/property/P350,P106";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);

    // Test with comma separated list
    url = baseUrl + "/ncit/property/P350,OMIM_Number";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
  }

  /**
   * Test bad get property.
   *
   * @throws Exception the exception
   */
  @Test
  public void testBadGetProperty() throws Exception {
    String url = null;
    MvcResult result = null;
    String content = null;

    // Bad terminology
    url = baseUrl + "/ncitXXX/property/P350";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);

    // Bad lookup (code style)
    url = baseUrl + "/ncit/property/R123456";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);

    // Bad lookup (code style)
    url = baseUrl + "/ncit/property/P";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);

    // Bad lookup (label style)
    url = baseUrl + "/ncit/property/Not_A_Property";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);

    // Lookup of an association instead of a property
    url = baseUrl + "/ncit/property/A8";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info(" content = " + content);
  }

  /**
   * Test get property values.
   *
   * @throws Exception the exception
   */
  @Test
  public void testGetPropertyValues() throws Exception {

    String url = null;
    MvcResult result = null;
    String content = null;
    List<String> list = null;

    // Get values for Semantic_Type property using code
    url = baseUrl + "/ncit/property/P204/values";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content length = " + content.length());
    list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<String>>() {
                  // n/a
                });
    assertThat(list).isNotNull();
    assertThat(list.size()).isGreaterThan(0);
    log.info("  Property P204 has " + list.size() + " values");

    // Get values for Semantic_Type property using name
    url = baseUrl + "/ncit/property/OLD_ROLE/values";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content length = " + content.length());
    list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<String>>() {
                  // n/a
                });
    assertThat(list).isNotNull();
    assertThat(list.size()).isGreaterThan(0);
    log.info("  Property OLD_ROLE has " + list.size() + " values");
  }

  /**
   * Test bad get property values.
   *
   * @throws Exception the exception
   */
  @Test
  public void testBadGetPropertyValues() throws Exception {
    String url = null;
    MvcResult result = null;
    String content = null;

    // Bad terminology
    url = baseUrl + "/ncitXXX/property/P204/values";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);

    // Bad property code
    url = baseUrl + "/ncit/property/P999999/values";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);

    // Remodeled property like P325 gives 404 error
    url = baseUrl + "/ncit/property/NHC0/values";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
  }

  /*
   * Test all that all properties can retrieve property values with code or name
   *
   * @throws Exception the exception
   */
  @Test
  public void testPropertyValuesWithCodeAndName() throws Exception {
    String url = null;
    MvcResult result = null;
    String content = null;
    List<Concept> properties = null;

    // Get all properties
    url = baseUrl + "/ncit/properties";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    properties =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                });

    // get ncit terminology
    Terminology term = termUtils.getIndexedTerminology("ncit", osQueryService, true);
    for (Concept property : properties) {
      // filter out remodeled properties because those should 404
      if (term.getMetadata().isRemodeledProperty(property.getCode())
          || term.getMetadata().isRemodeledProperty(property.getName())) {
        continue;
      }
      // Try to get property values by code
      url = baseUrl + "/ncit/property/" + property.getCode() + "/values";
      log.info("Testing url - " + url);
      result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
      content = result.getResponse().getContentAsString();
      log.info("  content length = " + content.length());

      // Try to get property values by name
      url = baseUrl + "/ncit/property/" + property.getName() + "/values";
      log.info("Testing url - " + url);
      result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
      content = result.getResponse().getContentAsString();
      log.info("  content length = " + content.length());
    }
  }

  /**
   * Test concept statuses.
   *
   * @throws Exception the exception
   */
  @Test
  public void testConceptStatuses() throws Exception {

    String url = null;
    MvcResult result = null;
    String content = null;

    // Bad terminology
    url = baseUrl + "/ncit/conceptStatuses";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    final List<String> list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<String>>() {
                  // n/a
                });
    assertThat(list).isNotEmpty();

    // Bad terminology
    url = baseUrl + "/ncitXXX/conceptStatuses";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
  }

  /**
   * Test synonym sources.
   *
   * @throws Exception the exception
   */
  @Test
  public void testSynonymSources() throws Exception {

    String url = null;
    MvcResult result = null;
    String content = null;

    // NCIt
    url = baseUrl + "/ncit/synonymSources";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    final List<Concept> list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                });
    assertThat(list).isNotEmpty();
    // NOTE: This may change in the future
    assertThat(list.size()).isGreaterThan(40);
    // check that synonym sources are sorted by code
    assertThat(
        list.stream()
            .map(Concept::getCode)
            .collect(Collectors.toList())
            .equals(list.stream().map(Concept::getCode).sorted().collect(Collectors.toList())));

    // Bad terminology
    url = baseUrl + "/ncitXXX/synonymSources";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
  }

  /**
   * Test definition sources.
   *
   * @throws Exception the exception
   */
  @Test
  public void testDefinitionSources() throws Exception {

    String url = null;
    MvcResult result = null;
    String content = null;

    // NCIt
    url = baseUrl + "/ncit/definitionSources";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    final List<Concept> list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                });
    assertThat(list).isNotEmpty();
    // This may change in the future, but it's a way of validating
    // "definition sources" as being different than "synonym sources"
    assertThat(list.size()).isLessThan(50);
    // check that definition sources are sorted by code
    assertThat(
        list.stream()
            .map(Concept::getCode)
            .collect(Collectors.toList())
            .equals(list.stream().map(Concept::getCode).sorted().collect(Collectors.toList())));

    // Bad terminology
    url = baseUrl + "/ncitXXX/definitionSources";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
  }

  /**
   * Test term types.
   *
   * @throws Exception the exception
   */
  @Test
  public void testTermTypes() throws Exception {

    String url = null;
    MvcResult result = null;
    String content = null;

    // NCIt
    url = baseUrl + "/ncit/termTypes";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    final List<Concept> list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                });
    assertThat(list).isNotEmpty();
    // check that term types are sorted by code
    assertThat(
        list.stream()
            .map(Concept::getCode)
            .collect(Collectors.toList())
            .equals(list.stream().map(Concept::getCode).sorted().collect(Collectors.toList())));

    // Bad terminology
    url = baseUrl + "/ncitXXX/termTypes";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
  }

  /**
   * Test property qualifiers.
   *
   * @throws Exception the exception
   */
  @Test
  public void testPropertyQualifiers() throws Exception {

    String url = null;
    MvcResult result = null;
    Concept concept = null;
    String content = null;

    // Test with "by code"
    url = baseUrl + "/ncit/qualifier/P381";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info(" content = " + content);
    concept = ThreadLocalMapper.get().readValue(content, Concept.class);
    assertThat(concept.getName()).isEqualTo("attribution");
    assertThat(concept.getCode()).isEqualTo("P381");
    assertThat(concept.getSynonyms()).isNotEmpty();

    // Test with "by code", full=include
    url = baseUrl + "/ncit/qualifier/P381?include=full";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info(" content = " + content);
    concept = ThreadLocalMapper.get().readValue(content, Concept.class);
    assertThat(concept.getCode()).isEqualTo("P381");
    // Even full doesn't include descendants and paths
    assertThat(concept.getDescendants()).isEmpty();
    assertThat(concept.getPaths()).isNull();
    // Hidden fields are not present
    assertThat(concept.getSynonyms().stream().filter(s -> s.getNormName() != null).count())
        .isEqualTo(0);
    assertThat(concept.getSynonyms().stream().filter(s -> s.getStemName() != null).count())
        .isEqualTo(0);
    // P381
    url = baseUrl + "/ncit/qualifier/P381/values";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    assertThat(content).isNotEmpty();

    // attribution
    url = baseUrl + "/ncit/qualifier/attribution/values";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);

    // Bad terminology
    url = baseUrl + "/ncitXXX/qualifier/P381/values";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();

    // Bad property
    url = baseUrl + "/ncit/qualifier/P381XXX/values";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
  }

  /**
   * Test synonym types.
   *
   * @throws Exception the exception
   */
  @Test
  public void testSynonymTypes() throws Exception {

    String url = null;
    MvcResult result = null;
    Concept concept = null;
    String content = null;

    // Test with "by code"
    url = baseUrl + "/ncit/synonymType/P90";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info(" content = " + content);
    concept = ThreadLocalMapper.get().readValue(content, Concept.class);
    assertThat(concept.getName()).isEqualTo("FULL_SYN");
    assertThat(concept.getCode()).isEqualTo("P90");
    assertThat(concept.getSynonyms()).isNotEmpty();

    // Test with "by code", full=include
    url = baseUrl + "/ncit/synonymType/P90?include=full";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info(" content = " + content);
    concept = ThreadLocalMapper.get().readValue(content, Concept.class);
    assertThat(concept.getCode()).isEqualTo("P90");
    // Even full doesn't include descendants and paths
    assertThat(concept.getDescendants()).isEmpty();
    assertThat(concept.getPaths()).isNull();
    // Hidden fields are not present
    assertThat(concept.getSynonyms().stream().filter(s -> s.getNormName() != null).count())
        .isEqualTo(0);
    assertThat(concept.getSynonyms().stream().filter(s -> s.getStemName() != null).count())
        .isEqualTo(0);
    // Bad terminology
    url = baseUrl + "/ncitXXX/synonymType/P90";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();

    // Bad property
    url = baseUrl + "/ncit/synonymType/P90XXX";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
  }

  /**
   * Test definition types.
   *
   * @throws Exception the exception
   */
  @Test
  public void testDefinitionTypes() throws Exception {

    String url = null;
    MvcResult result = null;
    Concept concept = null;
    String content = null;

    // Test with "by code"
    url = baseUrl + "/ncit/definitionType/P97";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info(" content = " + content);
    concept = ThreadLocalMapper.get().readValue(content, Concept.class);
    assertThat(concept.getName()).isEqualTo("DEFINITION");
    assertThat(concept.getCode()).isEqualTo("P97");
    assertThat(concept.getSynonyms()).isNotEmpty();

    // Test with "by code", full=include
    url = baseUrl + "/ncit/definitionType/P97?include=full";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info(" content = " + content);
    concept = ThreadLocalMapper.get().readValue(content, Concept.class);
    assertThat(concept.getCode()).isEqualTo("P97");
    // Even full doesn't include descendants and paths
    assertThat(concept.getDescendants()).isEmpty();
    assertThat(concept.getPaths()).isNull();
    // Hidden fields are not present
    assertThat(concept.getSynonyms().stream().filter(s -> s.getNormName() != null).count())
        .isEqualTo(0);
    assertThat(concept.getSynonyms().stream().filter(s -> s.getStemName() != null).count())
        .isEqualTo(0);
    // Bad terminology
    url = baseUrl + "/ncitXXX/definitionType/P97";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();

    // Bad property
    url = baseUrl + "/ncit/synonymType/P97XXX";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isNotFound()).andReturn();
  }

  /**
   * Test keep type: value out of qualifiers.
   *
   * @throws Exception the exception
   */
  @Test
  public void testQualifiersWithoutTypeValue() throws Exception {
    String url = null;
    MvcResult result = null;
    Concept concept = null;
    String content = null;

    // Test all
    url = baseUrl + "/ncit/qualifiers?include=minimal";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info(" content = " + content);
    List<Concept> list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                });

    // test unpublished isn't in the list
    assertThat(list).isNotEmpty();
    List<String> unpublished = Arrays.asList("P379", "P380");
    List<String> properties = list.stream().map(Concept::getCode).collect(Collectors.toList());
    assertThat(Collections.disjoint(properties, unpublished));
    // check that qualifiers are sorted by code
    assertThat(
        list.stream()
            .map(Concept::getCode)
            .collect(Collectors.toList())
            .equals(list.stream().map(Concept::getCode).sorted().collect(Collectors.toList())));

    // Test with P389
    url = baseUrl + "/ncit/qualifiers?include=summary&list=P389";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info(" content = " + content);
    list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                });
    assertThat(list).isNotEmpty();
    concept = list.get(0);
    for (Property prop : concept.getProperties()) {
      assertThat(!prop.getType().equals("value"));
    }
    // Hidden fields are not present
    assertThat(concept.getSynonyms().stream().filter(s -> s.getNormName() != null).count())
        .isEqualTo(0);
    assertThat(concept.getSynonyms().stream().filter(s -> s.getStemName() != null).count())
        .isEqualTo(0);

    // Test with P391
    url = baseUrl + "/ncit/qualifiers?include=summary&list=P391";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info(" content = " + content);
    list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                });
    assertThat(list).isNotEmpty();
    concept = list.get(0);
    for (Property prop : concept.getProperties()) {
      assertThat(!prop.getType().equals("value"));
    }
  }

  /**
   * Test mutually exclusive.
   *
   * @throws Exception the exception
   */
  @Test
  public void testMutuallyExclusive() throws Exception {

    String url = null;
    MvcResult result = null;
    String content = null;

    // Properties
    url = baseUrl + "/ncit/properties";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    Set<String> properties =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                })
            .stream()
            .map(c -> c.getCode())
            .collect(Collectors.toSet());

    // Qualifiers
    url = baseUrl + "/ncit/qualifiers";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    Set<String> qualifiers =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                })
            .stream()
            .map(c -> c.getCode())
            .collect(Collectors.toSet());

    // Synonym Types
    url = baseUrl + "/ncit/synonymTypes";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    Set<String> synonymTypes =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                })
            .stream()
            .map(c -> c.getCode())
            .collect(Collectors.toSet());

    // Definition Types
    url = baseUrl + "/ncit/definitionTypes";
    log.info("Testing url - " + url);
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("  content = " + content);
    Set<String> definitionTypes =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                })
            .stream()
            .map(c -> c.getCode())
            .collect(Collectors.toSet());

    url = baseUrl + "/terminologies";
    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    Terminology terminology =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                })
            .stream()
            .filter(t -> t.getTerminology().equals("ncit"))
            .findFirst()
            .get();
    properties =
        properties.stream()
            .filter(c -> !terminology.getMetadata().isRemodeledProperty(c))
            .collect(Collectors.toSet());
    qualifiers =
        qualifiers.stream()
            .filter(c -> !terminology.getMetadata().isRemodeledQualifier(c))
            .collect(Collectors.toSet());
    // All sets are mutually exclusive with respect to each other.
    assertThat(ConceptUtils.intersection(properties, qualifiers)).isEmpty();
    // Properties with "remodeled" flag are included now in "properties"
    assertThat(ConceptUtils.intersection(properties, synonymTypes).size()).isEqualTo(3);
    // Properties with "remodeled" flag are included now in "properties"
    assertThat(ConceptUtils.intersection(properties, definitionTypes).size()).isEqualTo(2);
    assertThat(ConceptUtils.intersection(qualifiers, synonymTypes)).isEmpty();
    assertThat(ConceptUtils.intersection(qualifiers, definitionTypes)).isEmpty();
    assertThat(ConceptUtils.intersection(synonymTypes, definitionTypes)).isEmpty();
  }

  /**
   * Test terminology metadata calls.
   *
   * @throws Exception the exception
   */
  @Test
  public void testTerminologyMetadata() throws Exception {
    String url = baseUrl + "/terminologies";
    MvcResult result = null;
    List<Terminology> terminologies = null;
    log.info("Testing url - " + url);
    result =
        mvc.perform(get(url).param("terminology", "ncit")).andExpect(status().isOk()).andReturn();
    String content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies != null && terminologies.size() == 3).isTrue();

    result =
        mvc.perform(get(url).param("terminology", "ncim")).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies != null && terminologies.size() == 1).isTrue();

    result = mvc.perform(get(url).param("latest", "true")).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isGreaterThan(10);

    // Keep an older version of CHEBI so we can have a false
    result =
        mvc.perform(get(url).param("terminology", "chebi").param("latest", "false"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualTo(1);
    assertThat(terminologies.get(0).getTerminology()).isEqualTo("chebi");

    result = mvc.perform(get(url).param("tag", "monthly")).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualTo(2);

    result = mvc.perform(get(url).param("tag", "weekly")).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualTo(2);

    result =
        mvc.perform(get(url).param("terminology", "ncit").param("latest", "true"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualTo(2);

    result =
        mvc.perform(get(url).param("terminology", "ncit").param("latest", "false"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualByComparingTo(1);

    result =
        mvc.perform(get(url).param("terminology", "ncit").param("tag", "monthly"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualTo(2);
    // Don't assume order, but check that both versions are present
    assertThat(terminologies.stream().map(Terminology::getVersion).collect(Collectors.toSet()))
        .containsExactlyInAnyOrder("25.12e", "25.11d");

    result =
        mvc.perform(get(url).param("terminology", "ncit").param("tag", "weekly"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualTo(2);

    result =
        mvc.perform(get(url).param("latest", "true").param("tag", "monthly"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualTo(1);
    assertThat(terminologies.get(0).getVersion()).isEqualTo("25.12e");

    result =
        mvc.perform(get(url).param("latest", "true").param("tag", "weekly"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualTo(1);
    assertThat(terminologies.get(0).getVersion()).isEqualTo("26.01a");

    result =
        mvc.perform(get(url).param("latest", "false").param("tag", "monthly"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualTo(1);
    assertThat(terminologies.get(0).getVersion()).isEqualTo("25.11d");

    result =
        mvc.perform(get(url).param("latest", "false").param("tag", "weekly"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualTo(1);

    result =
        mvc.perform(get(url).param("terminology", "ncim").param("latest", "true"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualTo(1);

    result =
        mvc.perform(get(url).param("terminology", "ncim").param("latest", "false"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualTo(0);

    result =
        mvc.perform(get(url).param("terminology", "ncim").param("tag", "monthly"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualTo(0);

    result =
        mvc.perform(get(url).param("terminology", "ncim").param("tag", "weekly"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualTo(0);

    result =
        mvc.perform(
                get(url)
                    .param("terminology", "ncit")
                    .param("latest", "true")
                    .param("tag", "monthly"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualTo(1);

    result =
        mvc.perform(
                get(url)
                    .param("terminology", "ncit")
                    .param("latest", "true")
                    .param("tag", "weekly"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualTo(1);

    result =
        mvc.perform(
                get(url)
                    .param("terminology", "ncit")
                    .param("latest", "false")
                    .param("tag", "monthly"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualTo(1);

    result =
        mvc.perform(
                get(url)
                    .param("terminology", "ncit")
                    .param("latest", "false")
                    .param("tag", "weekly"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualTo(1);

    result =
        mvc.perform(
                get(url)
                    .param("terminology", "ncim")
                    .param("latest", "true")
                    .param("tag", "monthly"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualTo(0);

    result =
        mvc.perform(
                get(url)
                    .param("terminology", "ncim")
                    .param("latest", "true")
                    .param("tag", "weekly"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualTo(0);

    result =
        mvc.perform(
                get(url)
                    .param("terminology", "ncim")
                    .param("latest", "false")
                    .param("tag", "monthly"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualTo(0);

    result =
        mvc.perform(
                get(url)
                    .param("terminology", "ncim")
                    .param("latest", "false")
                    .param("tag", "weekly"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isEqualTo(0);

    result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    terminologies =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });
    assertThat(terminologies).isNotNull();
    assertThat(terminologies.size()).isGreaterThan(23);
  }

  /**
   * Test terminology versions.
   *
   * @throws Exception the exception
   */
  @Test
  public void testTerminologyVersion() throws Exception {
    String url = null;
    MvcResult result = null;
    String content = null;
    url = "/api/v1/metadata/";
    result =
        mvc.perform(get(url + "terminologies").param("terminology", "ncit").param("tag", "weekly"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    Terminology terminology =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                })
            .get(0);
    String weeklyTerm = terminology.getTerminologyVersion();
    String baseWeeklyUrl = url + weeklyTerm;

    result =
        mvc.perform(get(baseWeeklyUrl + "/associations").param("include", "minimal"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    List<Concept> metadataResults =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                });
    assertThat(metadataResults.get(0).getVersion() == terminology.getVersion());

    result =
        mvc.perform(get(baseWeeklyUrl + "/definitionType/P325").param("include", "summary"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    Concept metadataConcept = ThreadLocalMapper.get().readValue(content, Concept.class);
    assertThat(metadataConcept.getVersion() == terminology.getVersion());

    result =
        mvc.perform(get(baseWeeklyUrl + "/definitionTypes").param("include", "minimal"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    metadataResults =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                });
    assertThat(metadataResults.get(0).getVersion() == terminology.getVersion());

    result =
        mvc.perform(get(baseWeeklyUrl + "/properties").param("include", "minimal"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    metadataResults =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                });
    assertThat(metadataResults.get(0).getVersion() == terminology.getVersion());

    result =
        mvc.perform(get(baseWeeklyUrl + "/property/P216").param("include", "minimal"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    metadataConcept = ThreadLocalMapper.get().readValue(content, Concept.class);
    assertThat(metadataConcept.getVersion() == terminology.getVersion());

    result =
        mvc.perform(get(baseWeeklyUrl + "/qualifier/P390").param("include", "minimal"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    metadataConcept = ThreadLocalMapper.get().readValue(content, Concept.class);
    assertThat(metadataConcept.getVersion() == terminology.getVersion());

    result =
        mvc.perform(get(baseWeeklyUrl + "/qualifiers").param("include", "minimal"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    metadataResults =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                });
    assertThat(metadataResults.get(0).getVersion() == terminology.getVersion());

    result =
        mvc.perform(get(baseWeeklyUrl + "/qualifier/P390").param("include", "minimal"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    metadataConcept = ThreadLocalMapper.get().readValue(content, Concept.class);
    assertThat(metadataConcept.getVersion() == terminology.getVersion());

    result =
        mvc.perform(get(baseWeeklyUrl + "/role/R123").param("include", "minimal"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    metadataConcept = ThreadLocalMapper.get().readValue(content, Concept.class);
    assertThat(metadataConcept.getVersion() == terminology.getVersion());

    result =
        mvc.perform(get(baseWeeklyUrl + "/roles").param("include", "minimal"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    metadataResults =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                });
    assertThat(metadataResults.get(0).getVersion() == terminology.getVersion());

    result =
        mvc.perform(get(baseWeeklyUrl + "/synonymType/P90").param("include", "minimal"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    metadataConcept = ThreadLocalMapper.get().readValue(content, Concept.class);
    assertThat(metadataConcept.getVersion() == terminology.getVersion());

    result =
        mvc.perform(get(baseWeeklyUrl + "/synonymTypes").param("include", "minimal"))
            .andExpect(status().isOk())
            .andReturn();
    content = result.getResponse().getContentAsString();
    metadataResults =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Concept>>() {
                  // n/a
                });
    assertThat(metadataResults.get(0).getVersion() == terminology.getVersion());
  }

  /**
   * Test terminology versions.
   *
   * @throws Exception the exception
   */
  @Test
  public void testSourceStats() throws Exception {
    String url = null;
    MvcResult result = null;
    String content = null;
    url = "/api/v1/metadata/";
    // valid source stats
    result = mvc.perform(get(url + "/ncim/stats/AOD")).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("content = " + content);
    Map<String, List<StatisticsEntry>> sourceStats =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<Map<String, List<StatisticsEntry>>>() {
                  // n/a
                });
    assertThat(new ArrayList<>(sourceStats.keySet()).get(0).equals("Source Overlap"));
    assertThat(sourceStats.get("Source Overlap")).isNotEmpty();

    // invalid source stats
    result = mvc.perform(get(url + "/ncim/stats/NO-STATS")).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    sourceStats =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<Map<String, List<StatisticsEntry>>>() {
                  // n/a
                });
    assertThat(sourceStats.isEmpty());
  }

  /**
   * Test terminology stats for ncit and ncim.
   *
   * @throws Exception the exception
   */
  @Test
  public void testTerminologyStats() throws Exception {
    String url = "/api/v1/metadata/";
    MvcResult result = null;
    String content = null;

    // Test ncit terminology stats
    result = mvc.perform(get(url + "ncit/stats")).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("ncit stats content = " + content);
    TerminologyStats ncitStats = ThreadLocalMapper.get().readValue(content, TerminologyStats.class);
    assertThat(ncitStats).isNotNull();
    assertThat(ncitStats.getTerminology()).isEqualTo("ncit");
    assertThat(ncitStats.getConceptCount()).isGreaterThan(0L);

    // Test ncim terminology stats
    result = mvc.perform(get(url + "ncim/stats")).andExpect(status().isOk()).andReturn();
    content = result.getResponse().getContentAsString();
    log.info("ncim stats content = " + content);
    TerminologyStats ncimStats = ThreadLocalMapper.get().readValue(content, TerminologyStats.class);
    assertThat(ncimStats).isNotNull();
    assertThat(ncimStats.getTerminology()).isEqualTo("ncim");
    assertThat(ncimStats.getConceptCount()).isGreaterThan(0L);
  }

  /**
   * Test that terminology metadata fields are cleaned for API responses
   *
   * @throws Exception the exception
   */
  @Test
  public void testTerminologyMetadataFieldsCleared() throws Exception {
    final String url = baseUrl + "/terminologies?terminology=ncit&tag=monthly&latest=true";
    log.info("Testing url - " + url);

    final MvcResult result = mvc.perform(get(url)).andExpect(status().isOk()).andReturn();
    final String content = result.getResponse().getContentAsString();
    log.info("  content = " + content);

    // Parse into objects and check metadata has been cleaned (fields either null or empty)
    final List<Terminology> list =
        ThreadLocalMapper.get()
            .readValue(
                content,
                new TypeReference<List<Terminology>>() {
                  // n/a
                });

    assertThat(list).isNotEmpty();

    for (final Terminology term : list) {
      final TerminologyMetadata md = term.getMetadata();
      assertThat(md).isNotNull();

      // String fields that are nulled by cleanForApi
      assertThat(md.getWelcomeText()).isNull();
      assertThat(md.getSparqlPrefix()).isNull();
      assertThat(md.getMonthlyDb()).isNull();
      assertThat(md.getLicenseCheck()).isNull();
      assertThat(md.getRelationshipToTarget()).isNull();
      assertThat(md.getCode()).isNull();
      assertThat(md.getConceptStatus()).isNull();
      assertThat(md.getPreferredName()).isNull();
      assertThat(md.getSynonymTermType()).isNull();
      assertThat(md.getSynonymSource()).isNull();
      assertThat(md.getSynonymCode()).isNull();
      assertThat(md.getSynonymSubSource()).isNull();
      assertThat(md.getDefinitionSource()).isNull();
      assertThat(md.getFhirPublisher()).isNull();
      assertThat(md.getFhirUri()).isNull();
      assertThat(md.getMapRelation()).isNull();
      assertThat(md.getMap()).isNull();
      assertThat(md.getMapTarget()).isNull();
      assertThat(md.getMapTargetTermType()).isNull();
      assertThat(md.getMapTargetTerminology()).isNull();
      assertThat(md.getMapTargetTerminologyVersion()).isNull();

      // Collections / maps are expected to be empty (getters return empty container when null)
      assertThat(md.getExtraSubsets()).isEmpty();
      assertThat(md.getSources()).isEmpty();
      assertThat(md.getDefinitionSourceSet()).isEmpty();
      assertThat(md.getSynonymSourceSet()).isEmpty();
      assertThat(md.getSubsetMember()).isEmpty();
      assertThat(md.getUnpublished()).isEmpty();
      assertThat(md.getSubset()).isEmpty();
      assertThat(md.getTermTypes()).isEmpty();
      assertThat(md.getPreferredTermTypes()).isEmpty();
      assertThat(md.getSynonym()).isEmpty();
      assertThat(md.getDefinition()).isEmpty();
    }
  }
}
