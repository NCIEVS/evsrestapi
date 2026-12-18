package gov.nih.nci.evs.api.query;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** A selector from the wrong catalog must not become valid merely because its code exists. */
class HasRoleSelectorValidationUnitTest {
  private static Stream<Arguments> getKnownSelectors() {
    return cross(List.of("R105", "Disease_Has_Abnormal_Cell"));
  }

  @ParameterizedTest
  @MethodSource("getKnownSelectors")
  void testKnownSelectorPassesUsingItsOwnCatalog(final String selector) throws Exception {
    final SelectorMetadata metadata = mock(SelectorMetadata.class);
    when(metadata.fetchRoles()).thenReturn(Map.of("R105", "Disease_Has_Abnormal_Cell"));

    new HasRole(selector).checkSelectors(metadata);

    verify(metadata).fetchRoles();
    verify(metadata, never()).fetchAssociations();
  }

  @Test
  void testSelectorFromOtherCatalogThrowsUnknownRoleException() throws Exception {
    final SelectorMetadata metadata = mock(SelectorMetadata.class);
    when(metadata.getTerminologyLabel()).thenReturn("ncit 25.12e");
    when(metadata.fetchRoles()).thenReturn(Map.of("R105", "Disease_Has_Abnormal_Cell"));
    when(metadata.fetchAssociations()).thenReturn(Map.of("A32", "Is_Value_For_GDC_Property"));

    assertThatThrownBy(() -> new HasRole("A32").checkSelectors(metadata))
        .isInstanceOf(UnknownRoleException.class)
        .hasMessageContaining("A32")
        .hasMessageContaining("ncit 25.12e");
    verify(metadata).fetchRoles();
    verify(metadata, never()).fetchAssociations();
  }

  @Test
  void testNodeWithoutSelectorsDoesNotFetchCatalogs() throws Exception {
    final SelectorMetadata metadata = mock(SelectorMetadata.class);

    new Exact("C3224").checkSelectors(metadata);

    verifyNoInteractions(metadata);
  }
}
