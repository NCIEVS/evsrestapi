package gov.nih.nci.evs.api.query;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import gov.nih.nci.evs.api.configuration.JacksonConfiguration;
import org.junit.jupiter.api.Test;

/** Verify target wiring without repeating the shared whitespace preservation matrix. */
class InSubsetJsonDeserializationTests {
  private final ObjectMapper mapper = new JacksonConfiguration().objectMapper();

  @Test
  void testTargetPreservesEmSpace() throws Exception {
    final EvsQuery query =
        mapper.readValue("{\"type\":\"InSubset\",\"target\":\"\\u2003\"}", EvsQuery.class);

    assertThat(query)
        .isExactlyInstanceOf(InSubset.class)
        .isInstanceOfSatisfying(
            InSubset.class, subset -> assertThat(subset.getTarget()).isEqualTo("\u2003"));
  }
}
