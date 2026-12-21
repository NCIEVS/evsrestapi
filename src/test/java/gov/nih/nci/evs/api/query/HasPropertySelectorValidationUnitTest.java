package gov.nih.nci.evs.api.query;

import static gov.nih.nci.evs.api.testhelpers.ParameterizedCases.cross;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.IncludeParam;
import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.service.OpensearchQueryService;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** A code known to another catalog must not become valid for the wrong kind of selector. */
class HasPropertySelectorValidationUnitTest {
  private final Terminology terminology =
      QueryTestTerminologies.getTerminology("ncit", "25.12e", "concept_ncit_2512e");
  private final OpensearchQueryService service = mock(OpensearchQueryService.class);

  private static Stream<Arguments> getProperties() {
    return cross(List.of("P211", "GO_Annotation"));
  }

  @ParameterizedTest
  @MethodSource("getProperties")
  void testKnownPropertyUsesPropertyMetadata(final String selector) throws Exception {
    when(service.getProperties(eq(terminology), any(IncludeParam.class)))
        .thenReturn(List.of(getConcept("P211", "GO_Annotation")));

    new HasProperty(selector).validate(terminology, service);

    verify(service).getProperties(eq(terminology), any(IncludeParam.class));
    verify(service, never()).getQualifiers(any(), any());
    verify(service, never()).getRoles(any(), any());
    verify(service, never()).getAssociations(any(), any());
  }

  private static Stream<Arguments> getStoredPropertyNames() {
    return cross(List.of("Logical_Definition", "EVSRESTAPI_Subset_Format"));
  }

  @ParameterizedTest
  @MethodSource("getStoredPropertyNames")
  void testStoredPropertyMissingFromMetadataPassesValidation(final String selector)
      throws Exception {
    when(service.getProperties(eq(terminology), any(IncludeParam.class)))
        .thenReturn(List.of(getConcept("P211", "GO_Annotation")));
    when(service.getStoredPropertySelectors(terminology))
        .thenReturn(
            Set.of("P211", "GO_Annotation", "Logical_Definition", "EVSRESTAPI_Subset_Format"));

    new HasProperty(selector).validate(terminology, service);

    verify(service).getStoredPropertySelectors(terminology);
    verify(service, never()).getQualifiers(any(), any());
  }

  @Test
  void testUnknownPropertyListsMetadataAndStoredChoicesWithoutDuplicates() throws Exception {
    when(service.getProperties(eq(terminology), any(IncludeParam.class)))
        .thenReturn(List.of(getConcept("P211", "GO_Annotation")));
    when(service.getStoredPropertySelectors(terminology))
        .thenReturn(
            Set.of("P211", "GO_Annotation", "Logical_Definition", "EVSRESTAPI_Subset_Format"));

    assertThatThrownBy(() -> new HasProperty("Unknown_Property").validate(terminology, service))
        .isInstanceOf(UnknownPropertyException.class)
        .hasMessage(
            "property: 'Unknown_Property' isn't a property of ncit 25.12e; its properties are "
                + "EVSRESTAPI_Subset_Format, Logical_Definition, P211 (GO_Annotation)");
  }

  private static Stream<Arguments> getQualifiers() {
    return cross(List.of("P389", "go-evi"));
  }

  @ParameterizedTest
  @MethodSource("getQualifiers")
  void testKnownQualifierUsesQualifierMetadata(final String selector) throws Exception {
    when(service.getQualifiers(eq(terminology), any(IncludeParam.class)))
        .thenReturn(List.of(getConcept("P389", "go-evi")));

    new PropertyQualifier(selector).validate(terminology, service);

    verify(service).getQualifiers(eq(terminology), any(IncludeParam.class));
    verify(service, never()).getProperties(any(), any());
    verify(service, never()).getRoles(any(), any());
    verify(service, never()).getAssociations(any(), any());
  }

  @Test
  void testQualifierCodeDoesNotPassPropertyCatalogAndErrorListsSortedChoices() throws Exception {
    // Deliberately reverse input order so the message must establish its own stable order.
    when(service.getProperties(eq(terminology), any(IncludeParam.class)))
        .thenReturn(
            List.of(getConcept("P363", "Neoplastic_Status"), getConcept("P211", "GO_Annotation")));
    when(service.getQualifiers(eq(terminology), any(IncludeParam.class)))
        .thenReturn(List.of(getConcept("P389", "go-evi")));

    assertThatThrownBy(() -> new HasProperty("P389").validate(terminology, service))
        .isInstanceOf(UnknownPropertyException.class)
        .hasMessage(
            "property: 'P389' isn't a property of ncit 25.12e; its properties are P211"
                + " (GO_Annotation), P363 (Neoplastic_Status)");
  }

  @Test
  void testPropertyCodeDoesNotPassQualifierCatalogAndErrorListsSortedChoices() throws Exception {
    when(service.getQualifiers(eq(terminology), any(IncludeParam.class)))
        .thenReturn(List.of(getConcept("P389", "go-evi"), getConcept("P387", "go-id")));
    when(service.getProperties(eq(terminology), any(IncludeParam.class)))
        .thenReturn(List.of(getConcept("P211", "GO_Annotation")));

    assertThatThrownBy(() -> new PropertyQualifier("P211").validate(terminology, service))
        .isInstanceOf(UnknownQualifierException.class)
        .hasMessage(
            "qualifier: 'P211' isn't a qualifier of ncit 25.12e; its qualifiers are P387 (go-id),"
                + " P389 (go-evi)");
  }

  private static Concept getConcept(final String code, final String name) {
    final Concept concept = new Concept();
    concept.setCode(code);
    concept.setName(name);
    return concept;
  }
}
