package gov.nih.nci.evs.api.query;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.IncludeParam;
import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.service.OpensearchQueryService;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** A selector from the wrong catalog must not become valid merely because its code exists. */
class HasRoleSelectorValidationUnitTest {
  private final Terminology terminology =
      QueryTestTerminologies.getTerminology("ncit", "25.12e", "concept_ncit_2512e");
  private final OpensearchQueryService osQueryService = mock(OpensearchQueryService.class);

  private static Stream<Arguments> getKnownSelectors() {
    return cross(List.of("R105", "Disease_Has_Abnormal_Cell"));
  }

  @ParameterizedTest
  @MethodSource("getKnownSelectors")
  void testKnownSelectorPassesUsingItsOwnCatalog(final String selector) throws Exception {
    when(osQueryService.getRoles(eq(terminology), any(IncludeParam.class)))
        .thenReturn(List.of(getMetadataConcept("R105", "Disease_Has_Abnormal_Cell")));

    new HasRole(selector).validate(terminology, osQueryService);

    verify(osQueryService).getRoles(eq(terminology), any(IncludeParam.class));
    verify(osQueryService, never()).getAssociations(any(), any());
  }

  @Test
  void testSelectorFromOtherCatalogThrowsUnknownRoleException() throws Exception {
    when(osQueryService.getRoles(eq(terminology), any(IncludeParam.class)))
        .thenReturn(List.of(getMetadataConcept("R105", "Disease_Has_Abnormal_Cell")));
    when(osQueryService.getAssociations(eq(terminology), any(IncludeParam.class)))
        .thenReturn(List.of(getMetadataConcept("A32", "Is_Value_For_GDC_Property")));

    assertThatThrownBy(() -> new HasRole("A32").validate(terminology, osQueryService))
        .isInstanceOf(UnknownRoleException.class)
        .hasMessageContaining("A32")
        .hasMessageContaining("ncit 25.12e");
    verify(osQueryService).getRoles(eq(terminology), any(IncludeParam.class));
    verify(osQueryService, never()).getAssociations(any(), any());
  }

  @Test
  void testNodeWithoutSelectorsDoesNotFetchCatalogs() throws Exception {
    new Exact("C3224").validate(terminology, osQueryService);

    verifyNoInteractions(osQueryService);
  }

  private static Concept getMetadataConcept(final String code, final String name) {
    final Concept concept = new Concept();
    concept.setCode(code);
    concept.setName(name);

    return concept;
  }
}
