package gov.nih.nci.evs.api.controller;

import static gov.nih.nci.evs.api.controller.QueryNodeIncludeData.*;

import gov.nih.nci.evs.api.controller.QueryNodeTestData.ExpectedPage;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import java.util.Map;

/**
 * Fixed reviewed terminology facts; provenance and limitations are in query-expectations/README.md.
 */
final class NcitQueryIncludeExpectations {
  private static final QueryNodeIncludeData EXPECTATIONS =
      new QueryNodeIncludeData(
          new ExpectedPage(0, 1, 1, List.of("C3224")),
          getIncludeEvidence(),
          getNodeExamples(),
          Map.ofEntries(
              Map.entry(
                  "history",
                  "No nonempty reviewed witness in the available 25.12e data; inclusion evidence is"
                      + " not claimed."),
              Map.entry(
                  "logicalDefinition",
                  "No nonempty reviewed witness in the available 25.12e data; inclusion evidence is"
                      + " not claimed."),
              Map.entry(
                  "disjointWith",
                  "No nonempty reviewed witness in the available 25.12e data; inclusion evidence is"
                      + " not claimed."),
              Map.entry(
                  "subsetLink",
                  "No nonempty reviewed witness in the available 25.12e data; inclusion evidence is"
                      + " not claimed."),
              Map.entry(
                  "mapsetLink",
                  "No nonempty reviewed witness in the available 25.12e data; inclusion evidence is"
                      + " not claimed.")));

  private NcitQueryIncludeExpectations() {}

  static QueryNodeIncludeData getExpectedData() {
    return EXPECTATIONS;
  }

  private static IncludeEvidence getSynonymsEvidence() {
    return new IncludeEvidence(
        "synonyms",
        "",
        getJson(
            Map.ofEntries(
                Map.entry("name", "Melanoma"),
                Map.entry("source", "NCI"),
                Map.entry("termType", "PT"))));
  }

  private static IncludeEvidence getDefinitionsEvidence() {
    return new IncludeEvidence(
        "definitions",
        "",
        getJson(
            Map.ofEntries(
                Map.entry("source", "NCI-GLOSS"),
                Map.entry(
                    "definition",
                    "A form of cancer that begins in melanocytes (cells that make the pigment"
                        + " melanin). It may begin in a mole (skin melanoma), but can also begin in"
                        + " other pigmented tissues, such as in the eye or in the intestines."))));
  }

  private static IncludeEvidence getPropertiesEvidence() {
    return new IncludeEvidence(
        "properties",
        "",
        getJson(
            Map.ofEntries(
                Map.entry("code", "P363"),
                Map.entry("type", "Neoplastic_Status"),
                Map.entry("value", "Malignant"))));
  }

  private static IncludeEvidence getChildrenEvidence() {
    return new IncludeEvidence(
        "children",
        "",
        getJson(
            Map.ofEntries(Map.entry("code", "C3802"), Map.entry("name", "Amelanotic Melanoma"))));
  }

  private static IncludeEvidence getParentsEvidence() {
    return new IncludeEvidence(
        "parents",
        "",
        getJson(
            Map.ofEntries(Map.entry("code", "C9305"), Map.entry("name", "Malignant Neoplasm"))));
  }

  private static IncludeEvidence getAssociationsEvidence() {
    return new IncludeEvidence(
        "associations",
        "",
        getJson(
            Map.ofEntries(
                Map.entry("code", "A14"),
                Map.entry("relatedCode", "C9292"),
                Map.entry("relatedName", "Solid Neoplasm"))));
  }

  private static IncludeEvidence getInverseAssociationsEvidence() {
    return new IncludeEvidence(
        "inverseAssociations",
        "",
        getJson(Map.ofEntries(Map.entry("code", "A31"), Map.entry("relatedCode", "C178243"))));
  }

  private static IncludeEvidence getRolesEvidence() {
    return new IncludeEvidence(
        "roles",
        "",
        getJson(Map.ofEntries(Map.entry("code", "R142"), Map.entry("relatedCode", "C36122"))));
  }

  private static IncludeEvidence getInverseRolesEvidence() {
    return new IncludeEvidence(
        "inverseRoles",
        "",
        getJson(Map.ofEntries(Map.entry("code", "R48"), Map.entry("relatedCode", "C21390"))));
  }

  private static IncludeEvidence getMapsEvidence() {
    return new IncludeEvidence(
        "maps",
        "",
        getJson(
            Map.ofEntries(
                Map.entry("targetName", "8720/3"), Map.entry("targetTerminology", "GDC"))));
  }

  private static IncludeEvidence getAncestorsEvidence() {
    return new IncludeEvidence(
        "ancestors",
        "",
        getJson(
            Map.ofEntries(Map.entry("code", "C2991"), Map.entry("name", "Disease or Disorder"))));
  }

  private static IncludeEvidence getDescendantsEvidence() {
    return new IncludeEvidence(
        "descendants",
        "",
        getJson(
            Map.ofEntries(
                Map.entry("code", "C4022"), Map.entry("name", "Acral Lentiginous Melanoma"))));
  }

  private static IncludeEvidence getPathsEvidence() {
    return new IncludeEvidence(
        "paths",
        "/paths/0/concepts/0",
        getJson(Map.ofEntries(Map.entry("code", "C3224"), Map.entry("name", "Melanoma"))));
  }

  private static IncludeEvidence getExtensionsEvidence() {
    return new IncludeEvidence(
        "extensions",
        "",
        getJson(Map.ofEntries(Map.entry("isDisease", true), Map.entry("isMainType", true))));
  }

  private static List<IncludeEvidence> getIncludeEvidence() {
    return List.of(
        getSynonymsEvidence(),
        getDefinitionsEvidence(),
        getPropertiesEvidence(),
        getChildrenEvidence(),
        getParentsEvidence(),
        getAssociationsEvidence(),
        getInverseAssociationsEvidence(),
        getRolesEvidence(),
        getInverseRolesEvidence(),
        getMapsEvidence(),
        getAncestorsEvidence(),
        getDescendantsEvidence(),
        getPathsEvidence(),
        getExtensionsEvidence());
  }

  private static NodeExample getAndExample() {
    return new NodeExample(
        "And",
        getJson(
            Map.ofEntries(
                Map.entry("type", "And"),
                Map.entry(
                    "children",
                    List.of(
                        Map.ofEntries(Map.entry("type", "Exact"), Map.entry("term", "C3224")),
                        Map.ofEntries(
                            Map.entry("type", "HasAssociation"),
                            Map.entry("association", "A14")))))),
        "<em>C3224</em>");
  }

  private static NodeExample getOrExample() {
    return new NodeExample(
        "Or",
        getJson(
            Map.ofEntries(
                Map.entry("type", "Or"),
                Map.entry(
                    "children",
                    List.of(
                        Map.ofEntries(Map.entry("type", "Exact"), Map.entry("term", "C3224")),
                        Map.ofEntries(Map.entry("type", "Exact"), Map.entry("term", "C9292")))))),
        "<em>C3224</em>");
  }

  private static NodeExample getNotExample() {
    return new NodeExample(
        "Not",
        getJson(
            Map.ofEntries(
                Map.entry("type", "Not"),
                Map.entry(
                    "child",
                    Map.ofEntries(Map.entry("type", "Exact"), Map.entry("term", "C9292"))))),
        "<em>C3224</em>");
  }

  private static NodeExample getHasPropertyExample() {
    return new NodeExample(
        "HasProperty",
        getJson(
            Map.ofEntries(
                Map.entry("type", "HasProperty"),
                Map.entry("property", "P363"),
                Map.entry("target", "Malignant"))),
        "<em>C3224</em>");
  }

  private static NodeExample getHasSynonymExample() {
    return new NodeExample(
        "HasSynonym",
        getJson(
            Map.ofEntries(
                Map.entry("type", "HasSynonym"),
                Map.entry("target", "Melanoma"),
                Map.entry("source", "NCI"),
                Map.entry("termType", "PT"))),
        "<em>C3224</em>");
  }

  private static NodeExample getInSubsetExample() {
    return new NodeExample(
        "InSubset",
        getJson(Map.ofEntries(Map.entry("type", "InSubset"), Map.entry("target", "C77526"))),
        "<em>C3224</em>");
  }

  private static NodeExample getExactExample() {
    return new NodeExample(
        "Exact",
        getJson(Map.ofEntries(Map.entry("type", "Exact"), Map.entry("term", "C3224"))),
        "<em>C3224</em>");
  }

  private static NodeExample getStartsWithExample() {
    return new NodeExample(
        "StartsWith",
        getJson(Map.ofEntries(Map.entry("type", "StartsWith"), Map.entry("term", "C322"))),
        "<em>C3224</em>");
  }

  private static NodeExample getContainsExample() {
    return new NodeExample(
        "Contains",
        getJson(Map.ofEntries(Map.entry("type", "Contains"), Map.entry("term", "melanoma"))),
        "<em>Melanoma</em>");
  }

  private static NodeExample getFuzzyExample() {
    return new NodeExample(
        "Fuzzy",
        getJson(Map.ofEntries(Map.entry("type", "Fuzzy"), Map.entry("term", "melanoma"))),
        "<em>Melanoma</em>");
  }

  private static NodeExample getHasAncestorExample() {
    return new NodeExample(
        "HasAncestor",
        getJson(Map.ofEntries(Map.entry("type", "HasAncestor"), Map.entry("target", "C9305"))),
        "<em>C3224</em>");
  }

  private static NodeExample getHasDescendantExample() {
    return new NodeExample(
        "HasDescendant",
        getJson(Map.ofEntries(Map.entry("type", "HasDescendant"), Map.entry("target", "C3802"))),
        "<em>C3224</em>");
  }

  private static NodeExample getHasRoleExample() {
    return new NodeExample(
        "HasRole",
        getJson(
            Map.ofEntries(
                Map.entry("type", "HasRole"),
                Map.entry("role", "R142"),
                Map.entry("target", "C36122"))),
        "<em>C3224</em>");
  }

  private static NodeExample getHasInverseRoleExample() {
    return new NodeExample(
        "HasInverseRole",
        getJson(
            Map.ofEntries(
                Map.entry("type", "HasInverseRole"),
                Map.entry("role", "R48"),
                Map.entry("target", "C21390"))),
        "<em>C3224</em>");
  }

  private static NodeExample getHasAssociationExample() {
    return new NodeExample(
        "HasAssociation",
        getJson(
            Map.ofEntries(Map.entry("type", "HasAssociation"), Map.entry("association", "A14"))),
        "<em>C3224</em>");
  }

  private static NodeExample getHasInverseAssociationExample() {
    return new NodeExample(
        "HasInverseAssociation",
        getJson(
            Map.ofEntries(
                Map.entry("type", "HasInverseAssociation"),
                Map.entry("association", "A31"),
                Map.entry("target", "C178243"))),
        "<em>C3224</em>");
  }

  private static List<NodeExample> getNodeExamples() {
    return List.of(
        getAndExample(),
        getOrExample(),
        getNotExample(),
        getHasPropertyExample(),
        getHasSynonymExample(),
        getInSubsetExample(),
        getExactExample(),
        getStartsWithExample(),
        getContainsExample(),
        getFuzzyExample(),
        getHasAncestorExample(),
        getHasDescendantExample(),
        getHasRoleExample(),
        getHasInverseRoleExample(),
        getHasAssociationExample(),
        getHasInverseAssociationExample());
  }

  private static ObjectNode getJson(final Map<String, ?> fields) {
    return new ObjectMapper().valueToTree(fields);
  }
}
