package gov.nih.nci.evs.api.testhelpers;

import com.fasterxml.jackson.databind.node.ObjectNode;
import gov.nih.nci.evs.api.util.ThreadLocalMapper;

/** Keep absent fields distinct from JSON null without sentinel string values. */
public final class PropertyQueryInputs {
  private PropertyQueryInputs() {}

  public static ObjectNode getFields(final String field, final Object value) {
    return ThreadLocalMapper.get()
        .createObjectNode()
        .set(field, ThreadLocalMapper.get().valueToTree(value));
  }

  public static ObjectNode getOmittedFields() {
    return ThreadLocalMapper.get().createObjectNode();
  }

  public static ObjectNode getPropertyQuery(
      final ObjectNode property, final ObjectNode target, final ObjectNode qualifiers) {
    final ObjectNode query = getNode("HasProperty", property);
    query.setAll(target);
    query.setAll(qualifiers);

    return query;
  }

  public static ObjectNode getLeaf(final String qualifier, final Object target) {
    return getLeaf(getFields("qualifier", qualifier), getFields("target", target));
  }

  public static ObjectNode getLeaf(final ObjectNode qualifier, final ObjectNode target) {
    return getNode("PropertyQualifier", qualifier).setAll(target);
  }

  public static ObjectNode getAll(final ObjectNode conditions) {
    return getNode("AllQualifiers", conditions);
  }

  public static ObjectNode getAny(final ObjectNode conditions) {
    return getNode("AnyQualifiers", conditions);
  }

  public static ObjectNode getNone(final ObjectNode condition) {
    return getNode("NoQualifiers", condition);
  }

  private static ObjectNode getNode(final String type, final ObjectNode fields) {
    return ThreadLocalMapper.get().createObjectNode().put("type", type).setAll(fields);
  }
}
