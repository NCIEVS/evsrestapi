# Search input-validation diagrams

Keep the shared parameter map alongside the node-specific maps. A narrower node map does not replace the endpoint map.

| Map | Scope |
| --- | --- |
| [Shared POST query parameters](search-controller-query-parameters-input-validation-coverage.mmd) | Terminology, fromRecord, pageSize, result window, licensing, include, media types, required body, and application query depth |
| [Hierarchy and OpenSearch limits](hierarchy-and-opensearch-limits-input-validation-coverage.mmd) | GET/POST hierarchy depth clamping, singleton cache behavior, and real backend terms-limit responses (#528) |
| [HasAssociation](has-association-input-validation-coverage.mmd) | Standalone association validation (#530; separate PR) |
| [HasRole](has-role-input-validation-coverage.mmd) | Standalone role validation (#531; merged) |

Green means expected acceptance and red means expected rejection. Coverage is stated separately in each leaf: explicit, implicit, or planned/no test. Planned names are proposals, not implemented tests. Source-derived media-type outcomes are marked expected until tested. Status claims assume other inputs are valid.

The shared map describes the POST `/api/v1/concept/{terminology}/search` query endpoint. It does not claim coverage of the separate GET basic-search endpoint and all its additional parameters. Node maps cover node-specific fields. Shared depth and binding examples demonstrate infrastructure validation, not node behavior inside logical/set operators.

## Shared JSON mapping and node matrix ownership

[QueryJsonCodecTests](../src/test/java/gov/nih/nci/evs/api/query/QueryJsonCodecTests.java)
records the expected mapping values once using the application mapper. It tests
current behavior; it does not add preprocessing or change coercion. Null/omission and scalar
coercion are tested on one plain String field, independently of node validation:

| JSON input | Decoded String value | Serialized JSON | Value after another read |
| --- | --- | --- | --- |
| `{}` | `null` | `{}` | `null` |
| `{"value":null}` | `null` | `{}` | `null` |
| `{"value":""}` | Empty string | `{}` | `null` |
| `{"value":0}` | `"0"` | `{"value":"0"}` | `"0"` |
| `{"value":1.5}` | `"1.5"` | `{"value":"1.5"}` | `"1.5"` |
| `{"value":true}` | `"true"` | `{"value":"true"}` | `"true"` |
| `{"value":false}` | `"false"` | `{"value":"false"}` | `"false"` |

The seven rows assert decoded values, exact serialized JSON trees, and values after another
read. Empty strings are omitted by `NON_EMPTY` during serialization; they are not converted to
null during the initial read. Numbers and booleans become strings, not null.

The same suite owns six shared string-preservation cases (empty string, one space, three spaces,
TAB, LF, and U+2003 em-space) and two String-field shape rejections (object and array). Whitespace
is preserved without trimming. Structured-value errors assert the String target type and field
path. These are separate domains, not factors to multiply by every node or field.

For node matrices, choose representatives based on the value actually observed after
deserialization. Omitted and explicit null share the decoded null class; whitespace remains
distinct from null, and coerced scalars belong to their resulting string's semantic class.
Do not cross the shared mapper cases with every node's selector/target/terminology product.
Use focused field-wiring checks to show that a node receives the shared mapping, then keep
node-specific defaults, constraints, matching behavior, and public HTTP error assertions at the
controller layer. Retain additional cases when field-specific mapping, JSON presence handling,
or node semantics make them observably different. Shared mapping coverage alone does not prove
that a decoded value is valid for a node or that its HTTP errors are helpful. This ownership rule
does not remove existing controller cases.

## Evidence and maintenance

The shared map was rebuilt from PR #528 source snapshot `c18521b5`: `SearchController.search` and `getQuerySearchCriteria`, `SearchCriteriaWithoutTerminology`, `IncludeParam`, `TerminologyUtils`, and `EvsQuery`. Its test evidence is in `SearchControllerQueryPagingTests`, `SearchControllerQueryParameterTests`, and `SearchControllerQueryLimitsTests`. Test leaves distinguish status assertions from source-only planned cases. Parameter binding outside the Integer range and error-detail assertions have not been exhaustively mapped; the smaller application paging/window limits are shown. Invalid license-key variants and all malformed-body forms are also not an exhaustive inventory.

No incidental library string-length or JSON-nesting defaults are adopted as field contracts. Configured server-limit translation belongs in the server-limits map.

Earlier diagrams remain available in Git history.

To render a `.mmd` file, POST its contents to `https://kroki.io/mermaid/svg`; avoid long encoded GET URLs, which may exceed Kroki's URI limit. Commit current source maps and update their evidence when tests or rules change. Earlier versions remain in Git history.

Each draft PR targets `develop-mcp` independently: #528 owns server-limit handling and these shared/hierarchy maps, #530 owns HasAssociation validation and its map, and #531 owns HasRole tests and its map. Ryan’s fallback removal remains in #526.
