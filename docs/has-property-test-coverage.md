# HasProperty validation and behavior coverage

Baseline: `develop-mcp` at `bd2317c8b11b80b487e366d66ff66b67cf015241`.
GitHub skills checked at `elijahsimkin/claude-skills` main
`c1a76c336048c576deb22de4c7c8dcb663956f15`: domain-restriction-discovery,
contract-coverage-map and behavior-matrix/interaction-analysis. Existing source discovery was reused;
the user explicitly approved terminology-scoped property and qualifier catalogs and the 120-case plan.

## Enforced domains

```text
HasProperty(t) = {
  type:       ∈ {"HasProperty"}
  property:   ∈ NonblankStrings ∩ (PropertyNames(t) ∪ PropertyCodes(t))
  target:     ∈ Strings ∪ {null, omitted}
  qualifiers: ∈ Q(t) ∪ {null, omitted}
}

Q(t) = PropertyQualifier(t) ∪ AllQualifiers(t) ∪ AnyQualifiers(t) ∪ NoQualifiers(t)

PropertyQualifier(t) = {
  type:      ∈ {"PropertyQualifier"}
  qualifier: ∈ NonblankStrings ∩ (QualifierNames(t) ∪ QualifierCodes(t))
  target:    ∈ Strings ∪ {null, omitted}
}

AllQualifiers(t) = { type: ∈ {"AllQualifiers"}, conditions: ∈ List(Q(t)) }
AnyQualifiers(t) = { type: ∈ {"AnyQualifiers"}, conditions: ∈ List(Q(t)) }
NoQualifiers(t)  = { type: ∈ {"NoQualifiers"}, condition: ∈ Q(t) }
```

All fields are required unless `omitted` is present in the domain. Lists can be empty but not null,
and cannot contain null elements. Unknown fields and malformed JSON shapes are rejected. Strings
are preserved exactly; Jackson scalar coercion defaults are not changed by this PR.
Property/qualifier selectors are checked against their separate terminology catalogs. Nonblank unknown
selectors return 400 with terminology and available code/name pairs. Blank, omitted and null selectors
return 400 with `must not be blank`. Qualifier recursion validates all leaves, including alternatives
and negations. Concept-level And/Or/Not are outside this change: the existing controller validates the
root EvsQuery and this PR adds no forwarding there.

Targets remain literal values rather than concept identifiers. Empty/blank/unmatched values are valid
and return empty results when no indexed value matches. Omitted/null target allows any value;
omitted/null outer qualifiers adds no restriction. All/Any/No operate inside one property entry.

## Counted plan

| Input validation | Cases |
|---|---:|
| Property blank/missing/null | 4 |
| Property unknown selectors | 8 |
| Property/target JSON shapes | 4 |
| Root unknown field | 1 |
| Qualifier outer shape/type/unknown field | 6 |
| Qualifier missing/null/blank selector | 4 |
| Qualifier unknown selectors | 8 |
| Qualifier selector/target JSON shapes | 4 |
| All/Any missing/null/object lists and null elements | 8 |
| No missing/null/array condition | 3 |
| Nested bean-validation failures | 3 |
| Nested catalog failures | 3 |
| **Rejected endpoint total** | **56** |

| Behavior union | Cases | Reviewed outcome |
|---|---:|---|
| Basic matching | 2 | total24 |
| Basic nonmatching strings | 18 | total0 |
| Omitted/null property target | 4 | total1320 |
| Explicit-null qualifiers | 2 | total24 |
| Property/qualifier integration | 12 | totals0,22,1178 |
| Additional leaf fields | 6 | totals0,22,24 |
| All/Any selected 2×2 combinations | 8 | totals0,22,24 |
| No and empty condition lists | 4 | totals0,2,24 |
| Mixed nested conditions | 2 | totals2,24 |
| Same-entry adversarial queries | 6 | total0; C49409 is a discriminating witness |
| **Behavior endpoint total** | **64** | |

**120 endpoint invocations**, plus **4 separate JSON field-wiring cases** and **6 metadata-unit checks**:
**130 HasProperty-specific checks**. The six shared string whitespace cases (including empty string)
are reused, not duplicated. Endpoint providers use the shared cross/union and request/page helpers,
explicit `List.of(NCIT)`, inline input choices, separate missing/null field objects and fixed page/include
settings. ExpectedPage is dependent oracle data, not an independent product dimension.

## Qualifier provider composition

Qualifier domains are composed with the shared cross/union helpers before being mapped to JSON.
Leaf selector/value choices, All/Any factories, condition pairs, optional fields, negations and mixed
nesting are inline in their providers. All/Any use the complete selected 2 × 2 × 2 product; empty
lists and No use their own products. Literal source-reviewed page tables are dependent oracle data,
not input domains or a reimplementation of boolean matching.

A temporary reflection snapshot compared every provider argument and ExpectedPage record before and
after the refactor, canonicalizing JSON object-key order while preserving array order and duplicate
multiplicities. All 56 rejected and 64 behavior cases, their error expectations and page oracles are
identical. The complete invocation tables below reflect the refactored ordering.

## Independent data evidence and assertion strength

[Reviewed original NCIt expectations](../src/test/resources/query-expectations/has-property-ncit.md)
records provenance, exact expected pages and entry-isolation witnesses. Source-reviewed literal totals
and ordered pages are asserted with the shared page verifier; each returned concept's version must be
25.12e. Runtime tests never derive expectations from endpoint results, seed data, inspect metadata
before a request, or change mappings/index contents. Release-specific counts need deliberate source
review when the NCIt release changes. This does not claim all-page completeness or every conceivable
mutation. Qualified selector-name acceptance is focused once; integration crosses both outer property
forms. Operator truth tables use one fixed outer property request, as explicitly approved in the reduced
plan, with the same-entry products retaining the important cross-field interactions.

The C49534/C50994 negation result specifically distinguishes property-entry negation from excluding a
whole concept because a different annotation has TAS. Empty All and Any are behavior, not rejections.

## Verification

- Java25 compilation and Spotless pass.
- All **130 HasProperty checks pass**, no failures or skips.
- Initial implementation regression verification: **252 passed, 0 failed, 0 skipped** in a Gradle run of **14 seconds**.
  Includes merged HasRole/HasAssociation node suites, shared JSON/cross-union helpers, and the existing
  all-node NCIt request-sample checks. No licensed terminology tests were selected.
- Latest provider-refactor verification: **134 passed, 0 failed, 0 skipped** in a **7-second** Gradle run: all 130 HasProperty checks plus four shared parameterization-helper checks. Spotless passes.
- All three diagrams render successfully through Kroki POST (HTTP200 and parsed SVG); domains and diagram sources are unchanged by this provider-only refactor.
- Full repository suite was not run. Shared include/paging, concept-level logical behavior and new
  qualifier resource limits are outside the approved node plan.

## Exact executed endpoint cases

These are JUnit's parameterized invocation inputs from the successful run, not captured API responses.
The committed providers contain the complete inline cross/union products.

### Rejected inputs

| Row | Test class | Invocation inputs |
|---:|---|---|
| 1 | `SearchControllerHasPropertyInputValidationTests` | `1: terminology="ncit_25.12e"; field="property"; query={"type":"HasProperty","property":{},"target":"DNA repair"}` |
| 2 | `SearchControllerHasPropertyInputValidationTests` | `2: terminology="ncit_25.12e"; field="property"; query={"type":"HasProperty","property":[],"target":"DNA repair"}` |
| 3 | `SearchControllerHasPropertyInputValidationTests` | `3: terminology="ncit_25.12e"; field="target"; query={"type":"HasProperty","property":"P211","target":{}}` |
| 4 | `SearchControllerHasPropertyInputValidationTests` | `4: terminology="ncit_25.12e"; field="target"; query={"type":"HasProperty","property":"P211","target":[]}` |
| 5 | `SearchControllerHasPropertyInputValidationTests` | `5: terminology="ncit_25.12e"; field="source"; query={"type":"HasProperty","property":"P211","target":"DNA repair","source":"NCI"}` |
| 6 | `SearchControllerHasPropertyInputValidationTests` | `6: terminology="ncit_25.12e"; field="qualifiers"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":[]}` |
| 7 | `SearchControllerHasPropertyInputValidationTests` | `7: terminology="ncit_25.12e"; field="qualifiers"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":"not-an-object"}` |
| 8 | `SearchControllerHasPropertyInputValidationTests` | `8: terminology="ncit_25.12e"; field="qualifiers"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{}}` |
| 9 | `SearchControllerHasPropertyInputValidationTests` | `9: terminology="ncit_25.12e"; field="qualifiers"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":null}}` |
| 10 | `SearchControllerHasPropertyInputValidationTests` | `10: terminology="ncit_25.12e"; field="qualifiers"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"propertyqualifier"}}` |
| 11 | `SearchControllerHasPropertyInputValidationTests` | `11: terminology="ncit_25.12e"; field="source"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"PropertyQualifier","qualifier":"P389","target":"TAS","source":"NCI"}}` |
| 12 | `SearchControllerHasPropertyInputValidationTests` | `12: terminology="ncit_25.12e"; field="qualifier"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"PropertyQualifier","qualifier":{},"target":"TAS"}}` |
| 13 | `SearchControllerHasPropertyInputValidationTests` | `13: terminology="ncit_25.12e"; field="qualifier"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"PropertyQualifier","qualifier":[],"target":"TAS"}}` |
| 14 | `SearchControllerHasPropertyInputValidationTests` | `14: terminology="ncit_25.12e"; field="target"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"PropertyQualifier","qualifier":"P389","target":{}}}` |
| 15 | `SearchControllerHasPropertyInputValidationTests` | `15: terminology="ncit_25.12e"; field="target"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"PropertyQualifier","qualifier":"P389","target":[]}}` |
| 16 | `SearchControllerHasPropertyInputValidationTests` | `16: terminology="ncit_25.12e"; field="conditions"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"AllQualifiers","conditions":{}}}` |
| 17 | `SearchControllerHasPropertyInputValidationTests` | `17: terminology="ncit_25.12e"; field="conditions"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"AnyQualifiers","conditions":{}}}` |
| 18 | `SearchControllerHasPropertyInputValidationTests` | `18: terminology="ncit_25.12e"; field="condition"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"NoQualifiers","condition":[]}}` |
| 19 | `SearchControllerHasPropertyInputValidationTests` | `1: terminology="ncit_25.12e"; selector="__EVS_UNKNOWN_QUALIFIER__"` |
| 20 | `SearchControllerHasPropertyInputValidationTests` | `2: terminology="ncit_25.12e"; selector="P211"` |
| 21 | `SearchControllerHasPropertyInputValidationTests` | `3: terminology="ncit_25.12e"; selector="GO-EVI"` |
| 22 | `SearchControllerHasPropertyInputValidationTests` | `4: terminology="ncit_25.12e"; selector="go-ev"` |
| 23 | `SearchControllerHasPropertyInputValidationTests` | `5: terminology="ncit_25.12e"; selector="o-evi"` |
| 24 | `SearchControllerHasPropertyInputValidationTests` | `6: terminology="ncit_25.12e"; selector="go-evix"` |
| 25 | `SearchControllerHasPropertyInputValidationTests` | `7: terminology="ncit_25.12e"; selector=" go-evi "` |
| 26 | `SearchControllerHasPropertyInputValidationTests` | `8: terminology="ncit_25.12e"; selector="go-evi*"` |
| 27 | `SearchControllerHasPropertyInputValidationTests` | `1: terminology="ncit_25.12e"; selector="__EVS_UNKNOWN_PROPERTY__"` |
| 28 | `SearchControllerHasPropertyInputValidationTests` | `2: terminology="ncit_25.12e"; selector="R105"` |
| 29 | `SearchControllerHasPropertyInputValidationTests` | `3: terminology="ncit_25.12e"; selector="go_annotation"` |
| 30 | `SearchControllerHasPropertyInputValidationTests` | `4: terminology="ncit_25.12e"; selector="GO_Annotatio"` |
| 31 | `SearchControllerHasPropertyInputValidationTests` | `5: terminology="ncit_25.12e"; selector="O_Annotation"` |
| 32 | `SearchControllerHasPropertyInputValidationTests` | `6: terminology="ncit_25.12e"; selector="GO_Annotationx"` |
| 33 | `SearchControllerHasPropertyInputValidationTests` | `7: terminology="ncit_25.12e"; selector=" GO_Annotation "` |
| 34 | `SearchControllerHasPropertyInputValidationTests` | `8: terminology="ncit_25.12e"; selector="GO_Annotation*"` |
| 35 | `SearchControllerHasPropertyInputValidationTests` | `1: terminology="ncit_25.12e"; field="property"; query={"type":"HasProperty","property":"","target":"DNA repair"}` |
| 36 | `SearchControllerHasPropertyInputValidationTests` | `2: terminology="ncit_25.12e"; field="property"; query={"type":"HasProperty","property":" ","target":"DNA repair"}` |
| 37 | `SearchControllerHasPropertyInputValidationTests` | `3: terminology="ncit_25.12e"; field="property"; query={"type":"HasProperty","target":"DNA repair"}` |
| 38 | `SearchControllerHasPropertyInputValidationTests` | `4: terminology="ncit_25.12e"; field="property"; query={"type":"HasProperty","property":null,"target":"DNA repair"}` |
| 39 | `SearchControllerHasPropertyInputValidationTests` | `5: terminology="ncit_25.12e"; field="qualifier"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"PropertyQualifier","target":"TAS"}}` |
| 40 | `SearchControllerHasPropertyInputValidationTests` | `6: terminology="ncit_25.12e"; field="qualifier"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"PropertyQualifier","qualifier":null,"target":"TAS"}}` |
| 41 | `SearchControllerHasPropertyInputValidationTests` | `7: terminology="ncit_25.12e"; field="qualifier"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"PropertyQualifier","qualifier":"","target":"TAS"}}` |
| 42 | `SearchControllerHasPropertyInputValidationTests` | `8: terminology="ncit_25.12e"; field="qualifier"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"PropertyQualifier","qualifier":" ","target":"TAS"}}` |
| 43 | `SearchControllerHasPropertyInputValidationTests` | `9: terminology="ncit_25.12e"; field="conditions"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"AllQualifiers"}}` |
| 44 | `SearchControllerHasPropertyInputValidationTests` | `10: terminology="ncit_25.12e"; field="conditions"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"AllQualifiers","conditions":null}}` |
| 45 | `SearchControllerHasPropertyInputValidationTests` | `11: terminology="ncit_25.12e"; field="conditions"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"AnyQualifiers"}}` |
| 46 | `SearchControllerHasPropertyInputValidationTests` | `12: terminology="ncit_25.12e"; field="conditions"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"AnyQualifiers","conditions":null}}` |
| 47 | `SearchControllerHasPropertyInputValidationTests` | `13: terminology="ncit_25.12e"; field="conditions"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"AllQualifiers","conditions":[null]}}` |
| 48 | `SearchControllerHasPropertyInputValidationTests` | `14: terminology="ncit_25.12e"; field="conditions"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"AnyQualifiers","conditions":[null]}}` |
| 49 | `SearchControllerHasPropertyInputValidationTests` | `15: terminology="ncit_25.12e"; field="condition"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"NoQualifiers"}}` |
| 50 | `SearchControllerHasPropertyInputValidationTests` | `16: terminology="ncit_25.12e"; field="condition"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"NoQualifiers","condition":null}}` |
| 51 | `SearchControllerHasPropertyInputValidationTests` | `17: terminology="ncit_25.12e"; field="qualifier"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"AllQualifiers","conditions":[{"type":"PropertyQualifier","qualifier":null,"target":"TAS"}]}}` |
| 52 | `SearchControllerHasPropertyInputValidationTests` | `18: terminology="ncit_25.12e"; field="qualifier"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"AnyQualifiers","conditions":[{"type":"PropertyQualifier","qualifier":null,"target":"TAS"}]}}` |
| 53 | `SearchControllerHasPropertyInputValidationTests` | `19: terminology="ncit_25.12e"; field="qualifier"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"NoQualifiers","condition":{"type":"PropertyQualifier","qualifier":null,"target":"TAS"}}}` |
| 54 | `SearchControllerHasPropertyInputValidationTests` | `1: terminology="ncit_25.12e"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"AllQualifiers","conditions":[{"type":"PropertyQualifier","qualifier":"P389","target":"TAS"},{"type":"PropertyQualifier","qualifier":"__EVS_UNKNOWN_QUALIFIER__","target":"TAS"}]}}` |
| 55 | `SearchControllerHasPropertyInputValidationTests` | `2: terminology="ncit_25.12e"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"AnyQualifiers","conditions":[{"type":"PropertyQualifier","qualifier":"P389","target":"TAS"},{"type":"PropertyQualifier","qualifier":"__EVS_UNKNOWN_QUALIFIER__","target":"TAS"}]}}` |
| 56 | `SearchControllerHasPropertyInputValidationTests` | `3: terminology="ncit_25.12e"; query={"type":"HasProperty","property":"P211","target":"DNA repair","qualifiers":{"type":"NoQualifiers","condition":{"type":"PropertyQualifier","qualifier":"__EVS_UNKNOWN_QUALIFIER__","target":"TAS"}}}` |

### Valid-input behavior

| Row | Test class | Invocation inputs |
|---:|---|---|
| 1 | `SearchControllerHasPropertyBehaviorTests` | `1: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=24, codes=[C49409, C49410, C49411, C49440, C49534, C50977, C50979, C50980, C50982, C50985]]` |
| 2 | `SearchControllerHasPropertyBehaviorTests` | `2: terminology="ncit_25.12e"; property="GO_Annotation"; target={"target":"DNA repair"}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=24, codes=[C49409, C49410, C49411, C49440, C49534, C50977, C50979, C50980, C50982, C50985]]` |
| 3 | `SearchControllerHasPropertyBehaviorTests` | `3: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA REPAIR"}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 4 | `SearchControllerHasPropertyBehaviorTests` | `4: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA"}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 5 | `SearchControllerHasPropertyBehaviorTests` | `5: terminology="ncit_25.12e"; property="P211"; target={"target":"repair"}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 6 | `SearchControllerHasPropertyBehaviorTests` | `6: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repairx"}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 7 | `SearchControllerHasPropertyBehaviorTests` | `7: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair*"}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 8 | `SearchControllerHasPropertyBehaviorTests` | `8: terminology="ncit_25.12e"; property="P211"; target={"target":" DNA repair "}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 9 | `SearchControllerHasPropertyBehaviorTests` | `9: terminology="ncit_25.12e"; property="P211"; target={"target":"__EVS_UNKNOWN_VALUE__"}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 10 | `SearchControllerHasPropertyBehaviorTests` | `10: terminology="ncit_25.12e"; property="P211"; target={"target":""}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 11 | `SearchControllerHasPropertyBehaviorTests` | `11: terminology="ncit_25.12e"; property="P211"; target={"target":" "}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 12 | `SearchControllerHasPropertyBehaviorTests` | `12: terminology="ncit_25.12e"; property="GO_Annotation"; target={"target":"DNA REPAIR"}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 13 | `SearchControllerHasPropertyBehaviorTests` | `13: terminology="ncit_25.12e"; property="GO_Annotation"; target={"target":"DNA"}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 14 | `SearchControllerHasPropertyBehaviorTests` | `14: terminology="ncit_25.12e"; property="GO_Annotation"; target={"target":"repair"}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 15 | `SearchControllerHasPropertyBehaviorTests` | `15: terminology="ncit_25.12e"; property="GO_Annotation"; target={"target":"DNA repairx"}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 16 | `SearchControllerHasPropertyBehaviorTests` | `16: terminology="ncit_25.12e"; property="GO_Annotation"; target={"target":"DNA repair*"}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 17 | `SearchControllerHasPropertyBehaviorTests` | `17: terminology="ncit_25.12e"; property="GO_Annotation"; target={"target":" DNA repair "}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 18 | `SearchControllerHasPropertyBehaviorTests` | `18: terminology="ncit_25.12e"; property="GO_Annotation"; target={"target":"__EVS_UNKNOWN_VALUE__"}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 19 | `SearchControllerHasPropertyBehaviorTests` | `19: terminology="ncit_25.12e"; property="GO_Annotation"; target={"target":""}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 20 | `SearchControllerHasPropertyBehaviorTests` | `20: terminology="ncit_25.12e"; property="GO_Annotation"; target={"target":" "}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 21 | `SearchControllerHasPropertyBehaviorTests` | `21: terminology="ncit_25.12e"; property="P211"; target={}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=1320, codes=[C19799, C19810, C20353, C20358, C20657, C24282, C24460, C24565, C28602, C45688]]` |
| 22 | `SearchControllerHasPropertyBehaviorTests` | `22: terminology="ncit_25.12e"; property="P211"; target={"target":null}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=1320, codes=[C19799, C19810, C20353, C20358, C20657, C24282, C24460, C24565, C28602, C45688]]` |
| 23 | `SearchControllerHasPropertyBehaviorTests` | `23: terminology="ncit_25.12e"; property="GO_Annotation"; target={}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=1320, codes=[C19799, C19810, C20353, C20358, C20657, C24282, C24460, C24565, C28602, C45688]]` |
| 24 | `SearchControllerHasPropertyBehaviorTests` | `24: terminology="ncit_25.12e"; property="GO_Annotation"; target={"target":null}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=1320, codes=[C19799, C19810, C20353, C20358, C20657, C24282, C24460, C24565, C28602, C45688]]` |
| 25 | `SearchControllerHasPropertyBehaviorTests` | `25: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":null}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=24, codes=[C49409, C49410, C49411, C49440, C49534, C50977, C50979, C50980, C50982, C50985]]` |
| 26 | `SearchControllerHasPropertyBehaviorTests` | `26: terminology="ncit_25.12e"; property="GO_Annotation"; target={"target":"DNA repair"}; qualifiers={"qualifiers":null}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=24, codes=[C49409, C49410, C49411, C49440, C49534, C50977, C50979, C50980, C50982, C50985]]` |
| 27 | `SearchControllerHasPropertyBehaviorTests` | `27: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"PropertyQualifier","qualifier":"P389","target":"TAS"}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=22, codes=[C49409, C49410, C49411, C49440, C50977, C50979, C50980, C50982, C50985, C50986]]` |
| 28 | `SearchControllerHasPropertyBehaviorTests` | `28: terminology="ncit_25.12e"; property="GO_Annotation"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"PropertyQualifier","qualifier":"P389","target":"TAS"}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=22, codes=[C49409, C49410, C49411, C49440, C50977, C50979, C50980, C50982, C50985, C50986]]` |
| 29 | `SearchControllerHasPropertyBehaviorTests` | `29: terminology="ncit_25.12e"; property="P211"; target={}; qualifiers={"qualifiers":{"type":"PropertyQualifier","qualifier":"P389","target":"TAS"}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=1178, codes=[C19799, C19810, C20358, C24460, C24565, C45688, C49348, C49350, C49351, C49352]]` |
| 30 | `SearchControllerHasPropertyBehaviorTests` | `30: terminology="ncit_25.12e"; property="P211"; target={"target":null}; qualifiers={"qualifiers":{"type":"PropertyQualifier","qualifier":"P389","target":"TAS"}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=1178, codes=[C19799, C19810, C20358, C24460, C24565, C45688, C49348, C49350, C49351, C49352]]` |
| 31 | `SearchControllerHasPropertyBehaviorTests` | `31: terminology="ncit_25.12e"; property="GO_Annotation"; target={}; qualifiers={"qualifiers":{"type":"PropertyQualifier","qualifier":"P389","target":"TAS"}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=1178, codes=[C19799, C19810, C20358, C24460, C24565, C45688, C49348, C49350, C49351, C49352]]` |
| 32 | `SearchControllerHasPropertyBehaviorTests` | `32: terminology="ncit_25.12e"; property="GO_Annotation"; target={"target":null}; qualifiers={"qualifiers":{"type":"PropertyQualifier","qualifier":"P389","target":"TAS"}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=1178, codes=[C19799, C19810, C20358, C24460, C24565, C45688, C49348, C49350, C49351, C49352]]` |
| 33 | `SearchControllerHasPropertyBehaviorTests` | `33: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"PropertyQualifier","qualifier":"P389","target":"__EVS_UNKNOWN_VALUE__"}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 34 | `SearchControllerHasPropertyBehaviorTests` | `34: terminology="ncit_25.12e"; property="P211"; target={}; qualifiers={"qualifiers":{"type":"PropertyQualifier","qualifier":"P389","target":"__EVS_UNKNOWN_VALUE__"}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 35 | `SearchControllerHasPropertyBehaviorTests` | `35: terminology="ncit_25.12e"; property="P211"; target={"target":null}; qualifiers={"qualifiers":{"type":"PropertyQualifier","qualifier":"P389","target":"__EVS_UNKNOWN_VALUE__"}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 36 | `SearchControllerHasPropertyBehaviorTests` | `36: terminology="ncit_25.12e"; property="GO_Annotation"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"PropertyQualifier","qualifier":"P389","target":"__EVS_UNKNOWN_VALUE__"}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 37 | `SearchControllerHasPropertyBehaviorTests` | `37: terminology="ncit_25.12e"; property="GO_Annotation"; target={}; qualifiers={"qualifiers":{"type":"PropertyQualifier","qualifier":"P389","target":"__EVS_UNKNOWN_VALUE__"}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 38 | `SearchControllerHasPropertyBehaviorTests` | `38: terminology="ncit_25.12e"; property="GO_Annotation"; target={"target":null}; qualifiers={"qualifiers":{"type":"PropertyQualifier","qualifier":"P389","target":"__EVS_UNKNOWN_VALUE__"}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 39 | `SearchControllerHasPropertyBehaviorTests` | `39: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"PropertyQualifier","qualifier":"go-evi","target":"TAS"}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=22, codes=[C49409, C49410, C49411, C49440, C50977, C50979, C50980, C50982, C50985, C50986]]` |
| 40 | `SearchControllerHasPropertyBehaviorTests` | `40: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"PropertyQualifier","qualifier":"P389","target":"tas"}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 41 | `SearchControllerHasPropertyBehaviorTests` | `41: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"PropertyQualifier","qualifier":"P389","target":""}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 42 | `SearchControllerHasPropertyBehaviorTests` | `42: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"PropertyQualifier","qualifier":"P389","target":" "}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 43 | `SearchControllerHasPropertyBehaviorTests` | `43: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"PropertyQualifier","qualifier":"P389"}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=24, codes=[C49409, C49410, C49411, C49440, C49534, C50977, C50979, C50980, C50982, C50985]]` |
| 44 | `SearchControllerHasPropertyBehaviorTests` | `44: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"PropertyQualifier","qualifier":"P389","target":null}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=24, codes=[C49409, C49410, C49411, C49440, C49534, C50977, C50979, C50980, C50982, C50985]]` |
| 45 | `SearchControllerHasPropertyBehaviorTests` | `45: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"AllQualifiers","conditions":[{"type":"PropertyQualifier","qualifier":"P387","target":"GO:0006281"},{"type":"PropertyQualifier","qualifier":"P389","target":"TAS"}]}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=22, codes=[C49409, C49410, C49411, C49440, C50977, C50979, C50980, C50982, C50985, C50986]]` |
| 46 | `SearchControllerHasPropertyBehaviorTests` | `46: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"AllQualifiers","conditions":[{"type":"PropertyQualifier","qualifier":"P387","target":"GO:0006281"},{"type":"PropertyQualifier","qualifier":"P389","target":"__EVS_UNKNOWN_VALUE__"}]}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 47 | `SearchControllerHasPropertyBehaviorTests` | `47: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"AllQualifiers","conditions":[{"type":"PropertyQualifier","qualifier":"P387","target":"__EVS_UNKNOWN_VALUE__"},{"type":"PropertyQualifier","qualifier":"P389","target":"TAS"}]}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 48 | `SearchControllerHasPropertyBehaviorTests` | `48: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"AllQualifiers","conditions":[{"type":"PropertyQualifier","qualifier":"P387","target":"__EVS_UNKNOWN_VALUE__"},{"type":"PropertyQualifier","qualifier":"P389","target":"__EVS_UNKNOWN_VALUE__"}]}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 49 | `SearchControllerHasPropertyBehaviorTests` | `49: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"AnyQualifiers","conditions":[{"type":"PropertyQualifier","qualifier":"P387","target":"GO:0006281"},{"type":"PropertyQualifier","qualifier":"P389","target":"TAS"}]}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=24, codes=[C49409, C49410, C49411, C49440, C49534, C50977, C50979, C50980, C50982, C50985]]` |
| 50 | `SearchControllerHasPropertyBehaviorTests` | `50: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"AnyQualifiers","conditions":[{"type":"PropertyQualifier","qualifier":"P387","target":"GO:0006281"},{"type":"PropertyQualifier","qualifier":"P389","target":"__EVS_UNKNOWN_VALUE__"}]}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=24, codes=[C49409, C49410, C49411, C49440, C49534, C50977, C50979, C50980, C50982, C50985]]` |
| 51 | `SearchControllerHasPropertyBehaviorTests` | `51: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"AnyQualifiers","conditions":[{"type":"PropertyQualifier","qualifier":"P387","target":"__EVS_UNKNOWN_VALUE__"},{"type":"PropertyQualifier","qualifier":"P389","target":"TAS"}]}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=22, codes=[C49409, C49410, C49411, C49440, C50977, C50979, C50980, C50982, C50985, C50986]]` |
| 52 | `SearchControllerHasPropertyBehaviorTests` | `52: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"AnyQualifiers","conditions":[{"type":"PropertyQualifier","qualifier":"P387","target":"__EVS_UNKNOWN_VALUE__"},{"type":"PropertyQualifier","qualifier":"P389","target":"__EVS_UNKNOWN_VALUE__"}]}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 53 | `SearchControllerHasPropertyBehaviorTests` | `53: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"NoQualifiers","condition":{"type":"PropertyQualifier","qualifier":"P389","target":"TAS"}}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=2, codes=[C49534, C50994]]` |
| 54 | `SearchControllerHasPropertyBehaviorTests` | `54: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"NoQualifiers","condition":{"type":"PropertyQualifier","qualifier":"P389","target":"__EVS_UNKNOWN_VALUE__"}}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=24, codes=[C49409, C49410, C49411, C49440, C49534, C50977, C50979, C50980, C50982, C50985]]` |
| 55 | `SearchControllerHasPropertyBehaviorTests` | `55: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"AllQualifiers","conditions":[]}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=24, codes=[C49409, C49410, C49411, C49440, C49534, C50977, C50979, C50980, C50982, C50985]]` |
| 56 | `SearchControllerHasPropertyBehaviorTests` | `56: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"AnyQualifiers","conditions":[]}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 57 | `SearchControllerHasPropertyBehaviorTests` | `57: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"AllQualifiers","conditions":[{"type":"PropertyQualifier","qualifier":"P387","target":"GO:0006281"},{"type":"NoQualifiers","condition":{"type":"AnyQualifiers","conditions":[{"type":"PropertyQualifier","qualifier":"P389","target":"TAS"},{"type":"PropertyQualifier","qualifier":"P387","target":"__EVS_UNKNOWN_VALUE__"}]}}]}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=2, codes=[C49534, C50994]]` |
| 58 | `SearchControllerHasPropertyBehaviorTests` | `58: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"AllQualifiers","conditions":[{"type":"PropertyQualifier","qualifier":"P387","target":"GO:0006281"},{"type":"NoQualifiers","condition":{"type":"AnyQualifiers","conditions":[{"type":"PropertyQualifier","qualifier":"P389","target":"__EVS_UNKNOWN_VALUE__"},{"type":"PropertyQualifier","qualifier":"P387","target":"__EVS_UNKNOWN_VALUE__"}]}}]}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=24, codes=[C49409, C49410, C49411, C49440, C49534, C50977, C50979, C50980, C50982, C50985]]` |
| 59 | `SearchControllerHasPropertyBehaviorTests` | `59: terminology="ncit_25.12e"; property="P211"; target={"target":"Gene or Genome"}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 60 | `SearchControllerHasPropertyBehaviorTests` | `60: terminology="ncit_25.12e"; property="GO_Annotation"; target={"target":"Gene or Genome"}; qualifiers={}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 61 | `SearchControllerHasPropertyBehaviorTests` | `61: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"PropertyQualifier","qualifier":"P387","target":"GO:0003678"}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 62 | `SearchControllerHasPropertyBehaviorTests` | `62: terminology="ncit_25.12e"; property="P211"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"PropertyQualifier","qualifier":"P389","target":"GO:0006281"}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 63 | `SearchControllerHasPropertyBehaviorTests` | `63: terminology="ncit_25.12e"; property="GO_Annotation"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"PropertyQualifier","qualifier":"P387","target":"GO:0003678"}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |
| 64 | `SearchControllerHasPropertyBehaviorTests` | `64: terminology="ncit_25.12e"; property="GO_Annotation"; target={"target":"DNA repair"}; qualifiers={"qualifiers":{"type":"PropertyQualifier","qualifier":"P389","target":"GO:0006281"}}; expected=ExpectedPage[fromRecord=0, pageSize=10, total=0, codes=[]]` |

## Test and implementation sources

- [HasProperty](../src/main/java/gov/nih/nci/evs/api/query/HasProperty.java)
- [PropertyQualifier](../src/main/java/gov/nih/nci/evs/api/query/PropertyQualifier.java)
- [QualifierCondition](../src/main/java/gov/nih/nci/evs/api/query/QualifierCondition.java)
- [Input validation](../src/test/java/gov/nih/nci/evs/api/controller/SearchControllerHasPropertyInputValidationTests.java)
- [Behavior](../src/test/java/gov/nih/nci/evs/api/controller/SearchControllerHasPropertyBehaviorTests.java)
- [JSON wiring](../src/test/java/gov/nih/nci/evs/api/query/HasPropertyJsonDeserializationTests.java)
- [Catalog unit checks](../src/test/java/gov/nih/nci/evs/api/query/HasPropertySelectorValidationUnitTest.java)
- [JSON input factories](../src/test/java/gov/nih/nci/evs/api/testhelpers/PropertyQueryInputs.java)

## Diagrams

### input-validation

[Mermaid source](has-property-input-validation-coverage.mmd)

```mermaid
%% Skills: elijahsimkin/claude-skills main c1a76c336048c576deb22de4c7c8dcb663956f15
%% Baseline: bd2317c8; approved HasProperty domains and 120-case endpoint plan.
%%{init: {'theme':'neutral','flowchart':{'htmlLabels':true,'nodeSpacing':24,'rankSpacing':40},'themeVariables':{'fontSize':'15px'}}}%%
flowchart LR
  E["SearchController.search<br/>POST /api/v1/concept/{terminology}/search<br/>HasProperty · NCIt 25.12e<br/>56 rejected requests; valid inputs stay in BehaviorTests"]
  P["body.property : String<br/>property ∈ NonblankStrings ∩ (PropertyNames(t) ∪ PropertyCodes(t))<br/>@NotBlank + HasProperty.validate"]
  E --> P
  V["body.target : String ∪ {null}<br/>Any literal string; omitted binds null; no target catalog guard"]
  E --> V
  Q["body.qualifiers : QualifierCondition ∪ {null}<br/>Optional; recursive tagged object; omitted binds null"]
  E --> Q
  S["qualifier leaf.qualifier : String<br/>qualifier ∈ NonblankStrings ∩ (QualifierNames(t) ∪ QualifierCodes(t))<br/>@NotBlank + PropertyQualifier.validate"]
  E --> S
  T["qualifier leaf.target : String ∪ {null}<br/>Any literal string; omitted binds null"]
  E --> T
  L["All/Any.conditions : List(QualifierCondition)<br/>Required non-null list of non-null conditions; [] allowed"]
  E --> L
  N["No.condition : QualifierCondition<br/>Required non-null condition"]
  E --> N
  F["Allowed object fields<br/>HasProperty: type,property,target,qualifiers<br/>Leaf: type,qualifier,target<br/>All/Any: type,conditions; No: type,condition"]
  E --> F
  B1["String, present, nonblank and exact member"]
  B1C["P211 / GO_Annotation"]
  B1T["SearchControllerHasPropertyBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit endpoint acceptance; explicit result oracle<br/>HasPropertySelectorValidationUnitTest<br/>testKnownPropertyUsesPropertyMetadata · ✓ explicit unit"]
  P --> B1
  B1 --> B1C
  B1C --> B1T
  B2["Selector omitted/null/blank"]
  B2C["omitted, null, &quot;&quot;, &quot; &quot; → 400; property: must not be blank"]
  B2T["SearchControllerHasPropertyInputValidationTests<br/>testInvalidRequiredFieldReturnsBadRequestWithConstraint<br/>✓ explicit endpoint · 4 cases"]
  P --> B2
  B2 --> B2C
  B2C --> B2T
  B3["Nonblank selector outside property catalog"]
  B3C["8 inline unknown/misspelled/case/padded/wildcard strings; R105 wrong catalog<br/>400 lists valid property codes(names)"]
  B3T["SearchControllerHasPropertyInputValidationTests<br/>testUnknownPropertyReturnsBadRequestWithAvailableChoices<br/>✓ explicit endpoint · 8 cases"]
  P --> B3
  B3 --> B3C
  B3C --> B3T
  B4["Object/array instead of string"]
  B4C["property ∈ {{}, []}"]
  B4T["SearchControllerHasPropertyInputValidationTests<br/>testMalformedFieldReturnsBadRequestWithBindingPath<br/>✓ explicit 400 + Jackson field path · 2 cases"]
  P --> B4
  B4 --> B4C
  B4C --> B4T
  B5["Valid literal/optional target"]
  B5C["&quot;DNA repair&quot;, &quot;&quot;, &quot; &quot;, unmatched strings, omitted, null"]
  B5T["SearchControllerHasPropertyBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit endpoint acceptance; explicit result oracle"]
  V --> B5
  B5 --> B5C
  B5C --> B5T
  B6["Object/array instead of string"]
  B6C["target ∈ {{}, []}"]
  B6T["SearchControllerHasPropertyInputValidationTests<br/>testMalformedFieldReturnsBadRequestWithBindingPath<br/>✓ explicit 400 + Jackson field path · 2 cases"]
  V --> B6
  B6 --> B6C
  B6C --> B6T
  B7["Valid literal/optional target"]
  B7C["&quot;TAS&quot;, &quot;tas&quot;, &quot;&quot;, &quot; &quot;, unknown value, omitted, null"]
  B7T["SearchControllerHasPropertyBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit endpoint acceptance; explicit result oracle"]
  T --> B7
  B7 --> B7C
  B7C --> B7T
  B8["Object/array instead of string"]
  B8C["target ∈ {{}, []}"]
  B8T["SearchControllerHasPropertyInputValidationTests<br/>testMalformedFieldReturnsBadRequestWithBindingPath<br/>✓ explicit 400 + Jackson field path · 2 cases"]
  T --> B8
  B8 --> B8C
  B8C --> B8T
  B9["Omitted/null or supported tagged condition"]
  B9C["omitted, null, PropertyQualifier, AllQualifiers, AnyQualifiers, NoQualifiers"]
  B9T["SearchControllerHasPropertyBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit endpoint acceptance; explicit result oracle"]
  Q --> B9
  B9 --> B9C
  B9C --> B9T
  B10["Invalid outer shape or discriminator"]
  B10C["[], &quot;not-an-object&quot;; type omitted/null/&quot;propertyqualifier&quot;"]
  B10T["SearchControllerHasPropertyInputValidationTests<br/>testMalformedFieldReturnsBadRequestWithBindingPath<br/>✓ explicit 400 + Jackson field path · 5 cases"]
  Q --> B10
  B10 --> B10C
  B10C --> B10T
  B11["String, present, nonblank and exact member"]
  B11C["P389 / go-evi<br/>Nested go-id P387 also accepted"]
  B11T["SearchControllerHasPropertyBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit endpoint acceptance; explicit result oracle<br/>HasPropertySelectorValidationUnitTest<br/>testKnownQualifierUsesQualifierMetadata · ✓ explicit unit"]
  S --> B11
  B11 --> B11C
  B11C --> B11T
  B12["Selector omitted/null/blank"]
  B12C["omitted, null, &quot;&quot;, &quot; &quot; → 400; qualifier: must not be blank"]
  B12T["SearchControllerHasPropertyInputValidationTests<br/>testInvalidRequiredFieldReturnsBadRequestWithConstraint<br/>✓ explicit endpoint · 4 cases"]
  S --> B12
  B12 --> B12C
  B12C --> B12T
  B13["Nonblank selector outside qualifier catalog"]
  B13C["8 inline unknown strings; P211 wrong catalog<br/>400 lists valid qualifier codes(names)"]
  B13T["SearchControllerHasPropertyInputValidationTests<br/>testUnknownQualifierReturnsBadRequestWithAvailableChoices<br/>✓ explicit endpoint · 8 cases"]
  S --> B13
  B13 --> B13C
  B13C --> B13T
  B14["Object/array instead of string"]
  B14C["qualifier ∈ {{}, []}"]
  B14T["SearchControllerHasPropertyInputValidationTests<br/>testMalformedFieldReturnsBadRequestWithBindingPath<br/>✓ explicit 400 + Jackson field path · 2 cases"]
  S --> B14
  B14 --> B14C
  B14C --> B14T
  B15["Non-null list with valid non-null children"]
  B15C["[], one leaf, two leaves, mixed nested conditions"]
  B15T["SearchControllerHasPropertyBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit endpoint acceptance; explicit result oracle"]
  L --> B15
  B15 --> B15C
  B15C --> B15T
  B16["Missing/null list or null element"]
  B16C["All/Any × {omitted,null}; All/Any × [null]"]
  B16T["SearchControllerHasPropertyInputValidationTests<br/>testInvalidRequiredFieldReturnsBadRequestWithConstraint<br/>✓ explicit endpoint · 6 cases"]
  L --> B16
  B16 --> B16C
  B16C --> B16T
  B17["Object instead of list"]
  B17C["All/Any × conditions={}"]
  B17T["SearchControllerHasPropertyInputValidationTests<br/>testMalformedFieldReturnsBadRequestWithBindingPath<br/>✓ explicit 400 + Jackson field path · 2 cases"]
  L --> B17
  B17 --> B17C
  B17C --> B17T
  B18["Valid condition object"]
  B18C["Leaf or recursively composed condition"]
  B18T["SearchControllerHasPropertyBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit endpoint acceptance; explicit result oracle"]
  N --> B18
  B18 --> B18C
  B18C --> B18T
  B19["Missing/null condition"]
  B19C["No × {omitted,null}"]
  B19T["SearchControllerHasPropertyInputValidationTests<br/>testInvalidRequiredFieldReturnsBadRequestWithConstraint<br/>✓ explicit endpoint · 2 cases"]
  N --> B19
  B19 --> B19C
  B19C --> B19T
  B20["Array instead of condition object"]
  B20C["No.condition=[]"]
  B20T["SearchControllerHasPropertyInputValidationTests<br/>testMalformedFieldReturnsBadRequestWithBindingPath<br/>✓ explicit 400 + Jackson field path · 1 case"]
  N --> B20
  B20 --> B20C
  B20C --> B20T
  B21["Invalid nested leaves are rejected before matching"]
  B21C["All([good,bad]), Any([good,bad]), No(bad)<br/>null selector: 3 bean cases; unknown selector: 3 catalog cases"]
  B21T["SearchControllerHasPropertyInputValidationTests<br/>testInvalidRequiredFieldReturnsBadRequestWithConstraint<br/>✓ explicit endpoint<br/>SearchControllerHasPropertyInputValidationTests<br/>testNestedUnknownQualifierReturnsBadRequestDespiteOtherBranches<br/>✓ explicit endpoint · 6 cases"]
  Q --> B21
  B21 --> B21C
  B21C --> B21T
  B22["Only supported fields"]
  B22C["All 64 valid request shapes"]
  B22T["SearchControllerHasPropertyBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit endpoint acceptance; explicit result oracle"]
  F --> B22
  B22 --> B22C
  B22C --> B22T
  B23["Unknown extra field"]
  B23C["source=NCI on root or qualifier leaf"]
  B23T["SearchControllerHasPropertyInputValidationTests<br/>testMalformedFieldReturnsBadRequestWithBindingPath<br/>✓ explicit 400 + Jackson field path · 2 cases"]
  F --> B23
  B23 --> B23C
  B23C --> B23T
  classDef happy fill:#E1F5EE,stroke:#0F6E56,color:#085041;
  classDef unhappy fill:#FAECE7,stroke:#993C1D,color:#712B13;
  class B1,B1C,B1T,B5,B5C,B5T,B7,B7C,B7T,B9,B9C,B9T,B11,B11C,B11T,B15,B15C,B15T,B18,B18C,B18T,B22,B22C,B22T happy;
  class B2,B2C,B2T,B3,B3C,B3T,B4,B4C,B4T,B6,B6C,B6T,B8,B8C,B8T,B10,B10C,B10T,B12,B12C,B12T,B13,B13C,B13T,B14,B14C,B14T,B16,B16C,B16T,B17,B17C,B17T,B19,B19C,B19T,B20,B20C,B20T,B21,B21C,B21T,B23,B23C,B23T unhappy;
```

### behavior

[Mermaid source](has-property-behavior-coverage.mmd)

```mermaid
%% Skills: elijahsimkin/claude-skills main c1a76c336048c576deb22de4c7c8dcb663956f15
%% Baseline: bd2317c8; approved HasProperty domains and 120-case endpoint plan.
%%{init: {'theme':'neutral','flowchart':{'htmlLabels':true,'nodeSpacing':24,'rankSpacing':40},'themeVariables':{'fontSize':'15px'}}}%%
flowchart LR
  E["SearchController.search<br/>HasProperty · NCIt 25.12e · 64 valid requests<br/>Literal targets, both property forms, explicit missing/null states"]
  B["Basic: terminology × property × target × qualifiers"]
  E --> B
  I["Property / qualifier integration"]
  E --> I
  J["Additional qualifier-leaf cases"]
  E --> J
  O["All/Any/No behavior"]
  E --> O
  X["Same-entry guarantees"]
  E --> X
  B1["Exact known literal value"]
  B1C["{ncit_25.12e} × {P211,GO_Annotation} × {DNA repair} × {omitted}<br/>2 cases; total 24"]
  B1T["SearchControllerHasPropertyBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit endpoint · exact total + ordered page + version"]
  B --> B1
  B1 --> B1C
  B1C --> B1T
  B2["Valid nonmatching values"]
  B2C["Both property forms × {DNA REPAIR,DNA,repair,DNA repairx,DNA repair*, padded,unknown,&quot;&quot;,&quot; &quot;}<br/>18 cases; total 0"]
  B2T["SearchControllerHasPropertyBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit endpoint · exact total + ordered page + version"]
  B --> B2
  B2 --> B2C
  B2C --> B2T
  B3["Optional target / qualifiers"]
  B3C["Both property forms × target {omitted,null}: 4 cases, total1320<br/>Explicit null qualifiers × matching value: 2 cases, total24"]
  B3T["SearchControllerHasPropertyBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit endpoint · exact total + ordered page + version"]
  B --> B3
  B3 --> B3C
  B3C --> B3T
  B4["Known qualifier, optional outer target"]
  B4C["Both property forms × target {DNA repair,omitted,null}<br/>TAS: 2 DNA cases total22; 4 unrestricted cases total1178<br/>Unknown qualifier value: 6 cases total0"]
  B4T["SearchControllerHasPropertyBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit endpoint · exact total + ordered page + version"]
  I --> B4
  B4 --> B4C
  B4C --> B4T
  B5["Known qualifier name and literal values"]
  B5C["go-evi/TAS: 1 case total22<br/>P389 × {tas,&quot;&quot;,&quot; &quot;}: 3 cases total0<br/>P389 target {omitted,null}: 2 cases total24"]
  B5T["SearchControllerHasPropertyBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit endpoint · exact total + ordered page + version"]
  J --> B5
  B5 --> B5C
  B5C --> B5T
  B6["All/Any complete selected 2×2 leaf combinations"]
  B6C["A={go-id GO:0006281,unknown value}<br/>B={go-evi TAS,unknown value}<br/>{All,Any} × A × B =8 cases; totals0,22,24"]
  B6T["SearchControllerHasPropertyBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit endpoint · exact total + ordered page + version"]
  O --> B6
  B6 --> B6C
  B6C --> B6T
  B7["Negation and empty lists"]
  B7C["No × B: 2 cases, totals2/24<br/>All([]): total24; Any([]): total0<br/>4 cases"]
  B7T["SearchControllerHasPropertyBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit endpoint · exact total + ordered page + version"]
  O --> B7
  B7 --> B7C
  B7C --> B7T
  B8["Mixed recursion"]
  B8C["All([a1,No(Any([b,a0]))]) × b∈B<br/>2 cases; totals2/24<br/>C49534 and C50994 retain DNA repair without TAS despite TAS on other annotations"]
  B8T["SearchControllerHasPropertyBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit endpoint · exact total + ordered page + version"]
  O --> B8
  B8 --> B8C
  B8C --> B8T
  B9["Type, value and qualifiers stay on their own entries"]
  B9C["Both property forms × 3 adversarial queries =6 cases, all total0<br/>Gene or Genome is P106, not P211<br/>GO:0003678 qualifies DNA helicase, not DNA repair<br/>GO:0006281 is go-id, not go-evi<br/>Original-OWL witness C49409"]
  B9T["SearchControllerHasPropertyBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit endpoint · exact total + ordered page + version"]
  X --> B9
  B9 --> B9C
  B9C --> B9T
  classDef happy fill:#E1F5EE,stroke:#0F6E56,color:#085041;
  classDef unhappy fill:#FAECE7,stroke:#993C1D,color:#712B13;
  class B1,B1C,B1T,B2,B2C,B2T,B3,B3C,B3T,B4,B4C,B4T,B5,B5C,B5T,B6,B6C,B6T,B7,B7C,B7T,B8,B8C,B8T,B9,B9C,B9T happy;
```

### json

[Mermaid source](has-property-json-coverage.mmd)

```mermaid
%% Skills: elijahsimkin/claude-skills main c1a76c336048c576deb22de4c7c8dcb663956f15
%% Baseline: bd2317c8; approved HasProperty domains and 120-case endpoint plan.
%%{init: {'theme':'neutral','flowchart':{'htmlLabels':true,'nodeSpacing':24,'rankSpacing':40},'themeVariables':{'fontSize':'15px'}}}%%
flowchart LR
  E["JacksonConfiguration.objectMapper<br/>HasProperty JSON field wiring · 4 cases<br/>No endpoint, metadata service or terminology required"]
  P["String field : String<br/>JSON escapes preserve exact code points"]
  E --> P
  B1["Em space remains U+2003"]
  B1C["HasProperty.property / target<br/>PropertyQualifier.qualifier / target"]
  B1T["HasPropertyJsonDeserializationTests<br/>testStringFieldPreservesEmSpace<br/>✓ explicit mapper · 4 cases"]
  P --> B1
  B1 --> B1C
  B1C --> B1T
  S["Shared JsonStringDeserializationTests<br/>Existing six whitespace strings, including empty string<br/>Reused; not duplicated or counted in this PR"]
  E --> S
  classDef happy fill:#E1F5EE,stroke:#0F6E56,color:#085041;
  classDef unhappy fill:#FAECE7,stroke:#993C1D,color:#712B13;
  class B1,B1C,B1T happy;
```
