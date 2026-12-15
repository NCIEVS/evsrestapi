package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import gov.nih.nci.evs.api.query.EvsQuery;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** Every registered query node needs a reviewed include example when it is introduced. */
class QueryNodeIncludeFixtureTest {

  @Test
  void testEveryRegisteredNodeHasOneReviewedIncludeExample() {
    final var declared =
        Arrays.stream(EvsQuery.class.getAnnotation(JsonSubTypes.class).value())
            .map(JsonSubTypes.Type::name)
            .toList();
    final var examples = NcitQueryIncludeExpectations.getExpectedData().nodes();

    assertThat(examples)
        .extracting(QueryNodeIncludeData.NodeExample::type)
        .doesNotHaveDuplicates()
        .containsExactlyInAnyOrderElementsOf(declared);
    assertThat(examples)
        .allSatisfy(
            example -> assertThat(example.query().path("type").asText()).isEqualTo(example.type()));
  }
}
