package gov.nih.nci.evs.api.query;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import gov.nih.nci.evs.api.configuration.JacksonConfiguration;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Verify concrete field wiring without repeating the shared whitespace preservation matrix. */
@Tag("relationship-plan")
class HasAssociationJsonDeserializationTests {
  private final ObjectMapper mapper = new JacksonConfiguration().objectMapper();

  @Test
  void testAssociationPreservesEmSpace() throws Exception {
    final EvsQuery query =
        mapper.readValue(
            "{\"type\":\"HasAssociation\",\"association\":\"\\u2003\",\"target\":\"C178243\"}",
            EvsQuery.class);

    assertThat(query).isExactlyInstanceOf(HasAssociation.class);
    assertThat(((HasAssociation) query).getAssociation()).isEqualTo("\u2003");
  }

  @Test
  void testTargetPreservesEmSpace() throws Exception {
    final EvsQuery query =
        mapper.readValue(
            "{\"type\":\"HasAssociation\",\"association\":\"A32\",\"target\":\"\\u2003\"}",
            EvsQuery.class);

    assertThat(query).isExactlyInstanceOf(HasAssociation.class);
    assertThat(((HasAssociation) query).getTarget()).isEqualTo("\u2003");
  }
}
