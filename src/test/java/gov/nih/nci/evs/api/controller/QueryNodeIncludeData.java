package gov.nih.nci.evs.api.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import gov.nih.nci.evs.api.controller.QueryNodeTestData.ExpectedPage;
import java.util.List;
import java.util.Map;

/** Reviewed include projections and node examples, separate from shared request infrastructure. */
record QueryNodeIncludeData(
    ExpectedPage includePage,
    List<IncludeEvidence> includes,
    List<NodeExample> nodes,
    Map<String, String> unavailableIncludes) {

  record IncludeEvidence(String field, String pointer, JsonNode expected) {
    @Override
    public String toString() {
      return field;
    }
  }

  record NodeExample(String type, ObjectNode query, String highlight) {
    @Override
    public String toString() {
      return type;
    }
  }
}
