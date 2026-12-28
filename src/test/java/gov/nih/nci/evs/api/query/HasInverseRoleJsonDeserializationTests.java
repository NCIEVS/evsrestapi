package gov.nih.nci.evs.api.query;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import gov.nih.nci.evs.api.configuration.JacksonConfiguration;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Verify concrete field wiring without repeating the shared whitespace preservation matrix. */
@Tag("relationship-plan")
class HasInverseRoleJsonDeserializationTests {
  private final ObjectMapper mapper = new JacksonConfiguration().objectMapper();

  @Test
  void testRolePreservesEmSpace() throws Exception {
    final EvsQuery query =
        mapper.readValue(
            "{\"type\":\"HasInverseRole\",\"role\":\"\\u2003\",\"target\":\"C3224\"}",
            EvsQuery.class);

    assertThat(query).isExactlyInstanceOf(HasInverseRole.class);
    assertThat(((HasInverseRole) query).getRole()).isEqualTo("\u2003");
  }

  @Test
  void testTargetPreservesEmSpace() throws Exception {
    final EvsQuery query =
        mapper.readValue(
            "{\"type\":\"HasInverseRole\",\"role\":\"R105\",\"target\":\"\\u2003\"}",
            EvsQuery.class);

    assertThat(query).isExactlyInstanceOf(HasInverseRole.class);
    assertThat(((HasInverseRole) query).getTarget()).isEqualTo("\u2003");
  }
}
