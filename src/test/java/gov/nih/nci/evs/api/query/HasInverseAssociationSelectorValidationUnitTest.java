package gov.nih.nci.evs.api.query;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** A selector from the wrong catalog must not become valid merely because its code exists. */
class HasInverseAssociationSelectorValidationUnitTest {
  private static Stream<Arguments> getKnownSelectors() {
    return cross(List.of("A32", "Is_Value_For_GDC_Property"));
  }

  @ParameterizedTest
  @MethodSource("getKnownSelectors")
  void testKnownSelectorPassesUsingItsOwnCatalog(final String selector) throws Exception {
    final SelectorMetadata metadata = mock(SelectorMetadata.class);
    when(metadata.fetchAssociations()).thenReturn(Map.of("A32", "Is_Value_For_GDC_Property"));

    new HasInverseAssociation(selector).checkSelectors(metadata);

    verify(metadata).fetchAssociations();
    verify(metadata, never()).fetchRoles();
  }

  @Test
  void testSelectorFromOtherCatalogThrowsUnknownAssociationException() throws Exception {
    final SelectorMetadata metadata = mock(SelectorMetadata.class);
    when(metadata.getTerminologyLabel()).thenReturn("ncit 25.12e");
    when(metadata.fetchAssociations()).thenReturn(Map.of("A32", "Is_Value_For_GDC_Property"));
    when(metadata.fetchRoles()).thenReturn(Map.of("R105", "Disease_Has_Abnormal_Cell"));

    assertThatThrownBy(() -> new HasInverseAssociation("R105").checkSelectors(metadata))
        .isInstanceOf(UnknownAssociationException.class)
        .hasMessageContaining("R105")
        .hasMessageContaining("ncit 25.12e");
    verify(metadata).fetchAssociations();
    verify(metadata, never()).fetchRoles();
  }
}
