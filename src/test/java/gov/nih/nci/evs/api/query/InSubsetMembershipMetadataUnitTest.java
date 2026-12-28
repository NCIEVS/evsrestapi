package gov.nih.nci.evs.api.query;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.model.TerminologyMetadata;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.opensearch.data.core.OpenSearchOperations;

/** Membership configuration errors must be distinguishable from a valid subset with no members. */
class InSubsetMembershipMetadataUnitTest {

  @Test
  void testMissingTerminologyMetadataThrowsErrorBeforeSearch() {
    final Terminology terminology = getTerminology();

    assertMembershipMetadataMissing(List.of(terminology));
  }

  @Test
  void testOmittedMembershipTypesThrowErrorBeforeSearch() {
    final Terminology terminology = getTerminology();
    terminology.setMetadata(new TerminologyMetadata());

    assertMembershipMetadataMissing(List.of(terminology));
  }

  @Test
  void testEmptyMembershipTypesThrowErrorBeforeSearch() {
    final TerminologyMetadata metadata = new TerminologyMetadata();
    metadata.setSubsetMember(Set.of());
    final Terminology terminology = getTerminology();
    terminology.setMetadata(metadata);

    assertMembershipMetadataMissing(List.of(terminology));
  }

  @Test
  void testConfiguredMembershipAcceptsTerminologyWithMissingMetadata() {
    final Terminology withoutMetadata = getTerminology();
    final TerminologyMetadata metadata = new TerminologyMetadata();
    metadata.setSubsetMember(Set.of("A8"));
    final Terminology withMembership = getTerminology();
    withMembership.setMetadata(metadata);
    final OpenSearchOperations operations = mock(OpenSearchOperations.class);

    assertThatCode(
            () ->
                new InSubset("C81224")
                    .fetchOpenSearchQuery(operations, List.of(withoutMetadata, withMembership)))
        .doesNotThrowAnyException();
    verifyNoInteractions(operations);
  }

  private static Terminology getTerminology() {
    return QueryTestTerminologies.getTerminology("test", "1", "concept_test_1");
  }

  private static void assertMembershipMetadataMissing(final List<Terminology> terminologies) {
    final OpenSearchOperations operations = mock(OpenSearchOperations.class);

    assertThatThrownBy(() -> new InSubset("C81224").fetchOpenSearchQuery(operations, terminologies))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("No searched terminology has a subset membership association")
        .hasMessageContaining("subsetMember");
    verifyNoInteractions(operations);
  }
}
