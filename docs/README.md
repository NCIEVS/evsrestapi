# Search input-validation diagrams

Keep the shared parameter map alongside the node-specific maps. A narrower node map does not replace the endpoint map.

| Map | Scope |
| --- | --- |
| [Shared POST query parameters](search-controller-query-parameters-input-validation-coverage.mmd) | Terminology, fromRecord, pageSize, result window, licensing, include, media types, required body, and application query depth |
| [Hierarchy and OpenSearch limits](hierarchy-and-opensearch-limits-input-validation-coverage.mmd) | Standalone HasAncestor/HasDescendant field validation and OpenSearch terms-limit rejection translation (#528) |
| [HasAssociation](has-association-input-validation-coverage.mmd) | Standalone association validation (#530; separate PR) |
| [HasRole](has-role-input-validation-coverage.mmd) | Standalone role validation (#531; separate PR) |

Green means expected acceptance and red means expected rejection. Coverage is stated separately in each leaf: explicit, implicit, or planned/no test. Planned names are proposals, not implemented tests. Source-derived media-type outcomes are marked expected until tested. Status claims assume other inputs are valid.

The shared map describes the POST `/api/v1/concept/{terminology}/search` query endpoint. It does not claim coverage of the separate GET basic-search endpoint and all its additional parameters. Node maps cover node-specific fields. Shared depth and binding examples demonstrate infrastructure validation, not node behavior inside logical/set operators.

## Evidence and maintenance

The shared map was rebuilt from PR #528 source snapshot `c18521b5`: `SearchController.search` and `getQuerySearchCriteria`, `SearchCriteriaWithoutTerminology`, `IncludeParam`, `TerminologyUtils`, and `EvsQuery`. Its test evidence is in `SearchControllerQueryPagingTests`, `SearchControllerQueryParameterTests`, and `SearchControllerQueryLimitsTests`. Test leaves distinguish status assertions from source-only planned cases. Parameter binding outside the Integer range and error-detail assertions have not been exhaustively mapped; the smaller application paging/window limits are shown. Invalid license-key variants and all malformed-body forms are also not an exhaustive inventory.

No incidental library string-length or JSON-nesting defaults are adopted as field contracts. Configured server-limit translation belongs in the server-limits map.

Earlier diagrams remain available in Git history.

To render a `.mmd` file, POST its contents to `https://kroki.io/mermaid/svg`; avoid long encoded GET URLs, which may exceed Kroki's URI limit. Commit current source maps and update their evidence when tests or rules change. Earlier versions remain in Git history.

Each draft PR targets `develop-mcp` independently: #528 owns server-limit handling and these shared/hierarchy maps, #530 owns HasAssociation validation and its map, and #531 owns HasRole tests and its map. Ryan’s fallback removal remains in #526.
