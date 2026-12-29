package gov.nih.nci.evs.api.query;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.model.TerminologyMetadata;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.opensearch.data.core.OpenSearchOperations;

/**
 * Missing configuration on one supplied terminology must not hide membership available on another.
 */
class InSubsetBehaviorUnitTest {

  @Test
  void testConfiguredMembershipAcceptsTerminologyWithMissingMetadata() {
    final Terminology withoutMetadata =
        QueryTestTerminologies.getTerminology("test", "1", "concept_test_1");
    final TerminologyMetadata metadata = new TerminologyMetadata();
    metadata.setSubsetMember(Set.of("A8"));
    final Terminology withMembership =
        QueryTestTerminologies.getTerminology("test", "1", "concept_test_1");
    withMembership.setMetadata(metadata);
    final OpenSearchOperations operations = mock(OpenSearchOperations.class);

    assertThatCode(
            () ->
                new InSubset("C81224")
                    .fetchOpenSearchQuery(operations, List.of(withoutMetadata, withMembership)))
        .doesNotThrowAnyException();
    verifyNoInteractions(operations);
  }
}
