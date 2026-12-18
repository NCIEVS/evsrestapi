package gov.nih.nci.evs.api.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.elasticsearch.core.convert.MappingElasticsearchConverter;
import org.springframework.data.elasticsearch.core.index.MappingBuilder;
import org.springframework.data.elasticsearch.core.mapping.SimpleElasticsearchMappingContext;

/** Catch lost nested or exact-name fields before queries fail against newly created indexes. */
class RelationshipMappingUnitTest {

  // {roles, inverseRoles, associations, inverseAssociations} × {text name + exact keyword
  // name/code}.
  @ParameterizedTest
  @ValueSource(strings = {"roles", "inverseRoles", "associations", "inverseAssociations"})
  void testRelationshipMappingPreservesTextAndProvidesExactNameAndCode(
      final String relationshipList) throws Exception {
    final var converter =
        new MappingElasticsearchConverter(new SimpleElasticsearchMappingContext());
    converter.afterPropertiesSet();
    final var mapping =
        ThreadLocalMapper.get()
            .readTree(new MappingBuilder(converter).buildPropertyMapping(Concept.class));
    final var relationship = mapping.path("properties").path(relationshipList);
    final var fields = relationship.path("properties");

    assertEquals("nested", relationship.path("type").asText());
    assertEquals("text", fields.path("relatedName").path("type").asText());
    assertEquals(
        "keyword", fields.path("relatedName").path("fields").path("keyword").path("type").asText());
    assertEquals("keyword", fields.path("relatedCode").path("type").asText());
    assertEquals("keyword", fields.path("type").path("type").asText());
    assertEquals("keyword", fields.path("code").path("type").asText());
  }
}
