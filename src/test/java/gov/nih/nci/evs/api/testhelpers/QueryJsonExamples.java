package gov.nih.nci.evs.api.testhelpers;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Keep the controller and codec tests on the same explicit query examples. */
public final class QueryJsonExamples {

  private static final Map<String, String> BODY_BY_NODE_TYPE = getExampleBodies();

  private QueryJsonExamples() {}

  public static Map<String, String> getBodyByNodeType() {
    return BODY_BY_NODE_TYPE;
  }

  private static Map<String, String> getExampleBodies() {
    final Map<String, String> bodies = new LinkedHashMap<>();
    bodies.put("And", "{\"type\":\"And\",\"children\":[{\"type\":\"Exact\",\"term\":\"C12971\"}]}");
    bodies.put("Or", "{\"type\":\"Or\",\"children\":[{\"type\":\"Exact\",\"term\":\"C12971\"}]}");
    bodies.put("Not", "{\"type\":\"Not\",\"child\":{\"type\":\"Exact\",\"term\":\"C12971\"}}");
    bodies.put("Exact", "{\"type\":\"Exact\",\"term\":\"breast\"}");
    bodies.put("StartsWith", "{\"type\":\"StartsWith\",\"term\":\"breast\"}");
    bodies.put("Contains", "{\"type\":\"Contains\",\"term\":\"breast\"}");
    bodies.put("Fuzzy", "{\"type\":\"Fuzzy\",\"term\":\"breast\"}");
    bodies.put("HasAncestor", "{\"type\":\"HasAncestor\",\"target\":\"C12971\",\"maxLevel\":1}");
    bodies.put(
        "HasDescendant", "{\"type\":\"HasDescendant\",\"target\":\"C12971\",\"maxLevel\":1}");
    bodies.put("HasRole", "{\"type\":\"HasRole\",\"role\":\"R101\",\"target\":\"C12971\"}");
    bodies.put(
        "HasInverseRole", "{\"type\":\"HasInverseRole\",\"role\":\"R101\",\"target\":\"C12971\"}");
    bodies.put(
        "HasAssociation",
        "{\"type\":\"HasAssociation\",\"association\":\"A8\",\"target\":\"C12971\"}");
    bodies.put(
        "HasInverseAssociation",
        "{\"type\":\"HasInverseAssociation\",\"association\":\"A8\",\"target\":\"C12971\"}");
    bodies.put(
        "HasSynonym",
        "{\"type\":\"HasSynonym\",\"target\":\"breast\",\"source\":\"NCI\",\"termType\":\"PT\",\"subSource\":\"NCI\"}");
    bodies.put("InSubset", "{\"type\":\"InSubset\",\"target\":\"C12971\"}");
    bodies.put(
        "HasProperty",
        "{\"type\":\"HasProperty\",\"property\":\"P211\",\"target\":\"DNA repair\","
            + "\"qualifiers\":{\"type\":\"AllQualifiers\",\"conditions\":[{\"type\":\"PropertyQualifier\","
            + "\"qualifier\":\"P387\",\"target\":\"GO:0006281\"},{\"type\":\"NoQualifiers\","
            + "\"condition\":{\"type\":\"AnyQualifiers\",\"conditions\":[{\"type\":\"PropertyQualifier\","
            + "\"qualifier\":\"P389\",\"target\":\"NR\"}]}}]}}");

    return Collections.unmodifiableMap(bodies);
  }
}
