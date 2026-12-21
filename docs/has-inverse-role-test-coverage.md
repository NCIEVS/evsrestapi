# HasInverseRole test coverage

PR #561; extension baseline `4b530d688ac460a5d8091392ee0734e64a6ebf2c`. Skills were freshly checked at `elijahsimkin/claude-skills` main `c1a76c336048c576deb22de4c7c8dcb663956f15` (contract-coverage-map and behavior-matrix, including its interaction-analysis recipe). The user-approved coverage repairs extend matching and nonmatching target choices, each crossed with both selector forms. Valid domains and validation/behavior/JSON separation are preserved.

This PR owns **17 rejected endpoint + 40 valid behavior + 2 JSON cases = 59** of the relationship plan, adding 20 to this node’s original 39-case share of the historical 172-case plan. The six shared whitespace cases are owned and counted by #531, rather than duplicated here. Selector validation unit checks are outside that plan.

## Blank-role error consistency

The role getter now uses NotBlank, matching association selectors. Empty string and one space are isolated in an inline `getBlankSelectorInputs` product and assert HTTP 400 plus `role` and `must not be blank`. The eight nonblank unknown-selector cases retain the metadata error and valid-role list. Omitted/null cases now also assert `must not be blank`. The validation inventory remains **2 blank + 8 unknown + 2 missing/null + 4 structural + 1 unknown-field = 17**; no domain choices or counts were added.

Existing bean-validation cascading applies this constraint within composite bodies too. Nonblank unknown-role catalog validation remains deferred there, and And/Or/Not are not modified.

## Scope and conventions

Requests use the explicit singleton `{"ncit_25.12e"}`. Both selector forms occur in every behavior product, including nonmatching and omitted/null-target groups. The application selector domain is the searched terminology's exact role names/codes; NotBlank applies before node metadata validation. Target strings are valid even if no concept matches; omission binds null and both states remain separate test choices. Valid inputs remain in BehaviorTests; rejected requests remain in InputValidationTests; JSON preservation remains at the mapper layer.

Green/red in the contract map mean expected acceptance/rejection. Coverage labels remain independent: `✓ explicit` is a direct assertion at the stated layer, `✓ implicit` denotes endpoint acceptance inferred from a behavior test. Explicit unit acceptance of selector code/name does not become a separate endpoint acceptance test. The diagram records that distinction without adding duplicate tests.

Include projections belong to independent draft #563. Paging/default behavior remains in existing shared endpoint suites. Their cross-products with node inputs are omitted under the user's explicitly approved scope; global independence of paging/backend resource effects is not claimed. ExpectedPage is dependent oracle data, not another independent product factor.

## Same-entry exclusion: reviewed fixture

Target `C2442` (Canarypox-hIL-12 Melanoma Vaccine) has an original R150 relationship to `C36873` (Melanoma Cell), but no original R105 relationships. Melanoma (`C3224`) has R105 → C36873. On C36873 these become separate inverse entries R150 → C2442 and R105 → C3224. Neither entry satisfies R105 → C2442. Both role selector forms crossed with C2442 therefore expect `EMPTY_PAGE` (total 0 and no codes).

The original NCIt 25.12e inferred OWL, SHA-256 `3dd1276a319111f2585461ff0e3768d6ef09bc1bc1af91803e426e9eb4ae5120`, was independently enumerated. The split-entry candidate set is exactly `{C36873}` and the correct same-entry set is empty. Read-only queries against the local index independently confirmed same-entry total 0 versus split-entry total 1 (C36873). This is fixture-backed discrimination, not a claim of completeness against every query defect or an executed Java mutation test.

Additional strings `Melanom`, `elanoma`, `Melanomax`, and `Melanoma*` are absent from the original preferred-name set. They cover a longer prefix, suffix fragment, appended character, and literal wildcard. Melanoma is a single-word name, so truncation removes characters rather than whole words. All five additions occur under both role code and role name, adding ten behavior invocations.

## Multiword target coverage audit

Compared with merged #550, the single-word Melanoma fixture could not demonstrate matching a complete multiword name while excluding individual words and word-boundary fragments. The independently reviewed original source C111020 (Uveal Class 1 Melanoma) has exactly the same four R105 targets as C3224: C12917, C12922, C36862, C36873. Its code and full preferred name reuse MATCHING_PAGE. `Uveal`, `Uveal Class 1`, and `Class 1 Melanoma` are absent from the original preferred-name set and each expects EMPTY_PAGE. Both selector forms cross each added target: four additional matching and six additional nonmatching cases. No shared JSON matrix is duplicated: it already explicitly verifies empty-string preservation, and concrete-node EM-space cases establish field wiring.

## Verification and limits

Current focused verification after the independent local keyword backfill: **62 passed, 0 failed, 0 skipped** (17 input validation, 40 behavior, 2 field-binding and 3 selector-unit checks). Java 25 compilation and Spotless pass. The earlier 164/172 four-node result predates the backfill; the full four-node suite was not rerun for this change. Tests do not modify mappings or data. The updated behavior diagram rendered successfully through Kroki POST.

The result oracle checks the exact declared total and ordered page for NCIt 25.12e, not every page. Source/provenance and expected code lists are recorded in [relationship-ncit.md](../src/test/resources/query-expectations/relationship-ncit.md). Schema/parser defaults, licensed fixtures and composites are outside these node diagrams.

## Rejected requests: exact evidence

Source: [SearchControllerHasInverseRoleInputValidationTests.java](../src/test/java/gov/nih/nci/evs/api/controller/SearchControllerHasInverseRoleInputValidationTests.java). Terminology is the explicit singleton `{"ncit_25.12e"}`.

| Input case | Expected rejection / assertions | Existing test method | Evidence |
|---|---|---|---|
| `role` = `""` | 400; role: must not be blank | `testBlankSelectorReturnsBadRequestWithFieldError` | ✓ endpoint; passed |
| `role` = `" "` | 400; role: must not be blank | `testBlankSelectorReturnsBadRequestWithFieldError` | ✓ endpoint; passed |
| `role` = `"__EVS_UNKNOWN_ROLE__"` | 400; error names role, supplied selector and terminology, and lists available roles | `testUnknownSelectorReturnsBadRequestWithFieldError` | ✓ endpoint; passed |
| `role` = `"A32"` | 400; error names role, supplied selector and terminology, and lists available roles | `testUnknownSelectorReturnsBadRequestWithFieldError` | ✓ endpoint; passed |
| `role` = `"disease_has_abnormal_cell"` | 400; error names role, supplied selector and terminology, and lists available roles | `testUnknownSelectorReturnsBadRequestWithFieldError` | ✓ endpoint; passed |
| `role` = `"Disease_Has_Abnormal_Cel"` | 400; error names role, supplied selector and terminology, and lists available roles | `testUnknownSelectorReturnsBadRequestWithFieldError` | ✓ endpoint; passed |
| `role` = `"isease_Has_Abnormal_Cell"` | 400; error names role, supplied selector and terminology, and lists available roles | `testUnknownSelectorReturnsBadRequestWithFieldError` | ✓ endpoint; passed |
| `role` = `"Disease_Has_Abnormal_Cellx"` | 400; error names role, supplied selector and terminology, and lists available roles | `testUnknownSelectorReturnsBadRequestWithFieldError` | ✓ endpoint; passed |
| `role` = `" Disease_Has_Abnormal_Cell "` | 400; error names role, supplied selector and terminology, and lists available roles | `testUnknownSelectorReturnsBadRequestWithFieldError` | ✓ endpoint; passed |
| `role` = `"Disease_Has_Abnormal_Cell*"` | 400; error names role, supplied selector and terminology, and lists available roles | `testUnknownSelectorReturnsBadRequestWithFieldError` | ✓ endpoint; passed |
| `role` omitted | 400; role: must not be blank | `testMissingSelectorReturnsBadRequestNamingField` | ✓ endpoint; passed |
| `role` null | 400; role: must not be blank | `testMissingSelectorReturnsBadRequestNamingField` | ✓ endpoint; passed |
| `role` = `{}`; other field valid | 400; HttpMessageNotReadableException; Jackson path names field | `testStructuredStringFieldReturnsBadRequestWithBindingError` | ✓ endpoint; passed |
| `role` = `[]`; other field valid | 400; HttpMessageNotReadableException; Jackson path names field | `testStructuredStringFieldReturnsBadRequestWithBindingError` | ✓ endpoint; passed |
| `target` = `{}`; other field valid | 400; HttpMessageNotReadableException; Jackson path names field | `testStructuredStringFieldReturnsBadRequestWithBindingError` | ✓ endpoint; passed |
| `target` = `[]`; other field valid | 400; HttpMessageNotReadableException; Jackson path names field | `testStructuredStringFieldReturnsBadRequestWithBindingError` | ✓ endpoint; passed |
| Extra field `source="NCI"` | 400; binding exception names source | `testUnknownFieldReturnsBadRequestNamingField` | ✓ endpoint; passed |

Unit-layer acceptance: `HasInverseRoleSelectorValidationUnitTest.testKnownSelectorPassesUsingItsOwnCatalog`, separately parameterized with `"R105"`, `"Disease_Has_Abnormal_Cell"`. Verifies the node retrieves its own catalog. `testSelectorFromOtherCatalogThrowsUnknownRoleException` verifies wrong-catalog rejection. These are direct node/service-mock checks, not endpoint acceptance tests.

## Complete approved behavior product

Every row below uses `SearchControllerHasInverseRoleBehaviorTests.testValidInputsReturnReviewedExpectedPage`. Selector is outermost and target varies fastest in document order; these row numbers are not provider/JUnit display indices.

| Row | Terminology | Selector | Target state / value | Expected page | Existing test method |
|---:|---|---|---|---|---|
| 1 | `ncit_25.12e` | `R105` | `"C3224"` | `MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 2 | `ncit_25.12e` | `R105` | `"Melanoma"` | `MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 3 | `ncit_25.12e` | `R105` | `"C111020"` | `MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 4 | `ncit_25.12e` | `R105` | `"Uveal Class 1 Melanoma"` | `MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 5 | `ncit_25.12e` | `R105` | `"melanoma"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 6 | `ncit_25.12e` | `R105` | `"Melan"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 7 | `ncit_25.12e` | `R105` | `"Melanom"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 8 | `ncit_25.12e` | `R105` | `"elanoma"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 9 | `ncit_25.12e` | `R105` | `"Melanomax"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 10 | `ncit_25.12e` | `R105` | `"Melanoma*"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 11 | `ncit_25.12e` | `R105` | `"Uveal"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 12 | `ncit_25.12e` | `R105` | `"Uveal Class 1"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 13 | `ncit_25.12e` | `R105` | `"Class 1 Melanoma"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 14 | `ncit_25.12e` | `R105` | `"C2442"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 15 | `ncit_25.12e` | `R105` | `" Melanoma "` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 16 | `ncit_25.12e` | `R105` | `"__EVS_UNKNOWN_TARGET__"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 17 | `ncit_25.12e` | `R105` | `""` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 18 | `ncit_25.12e` | `R105` | `" "` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 19 | `ncit_25.12e` | `R105` | `omitted field` | `UNRESTRICTED_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 20 | `ncit_25.12e` | `R105` | `explicit null` | `UNRESTRICTED_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 21 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `"C3224"` | `MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 22 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `"Melanoma"` | `MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 23 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `"C111020"` | `MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 24 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `"Uveal Class 1 Melanoma"` | `MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 25 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `"melanoma"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 26 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `"Melan"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 27 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `"Melanom"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 28 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `"elanoma"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 29 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `"Melanomax"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 30 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `"Melanoma*"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 31 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `"Uveal"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 32 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `"Uveal Class 1"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 33 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `"Class 1 Melanoma"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 34 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `"C2442"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 35 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `" Melanoma "` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 36 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `"__EVS_UNKNOWN_TARGET__"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 37 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `""` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 38 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `" "` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 39 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `omitted field` | `UNRESTRICTED_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 40 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `explicit null` | `UNRESTRICTED_PAGE` | `testValidInputsReturnReviewedExpectedPage` |

## Code and test sources

- [Node implementation](../src/main/java/gov/nih/nci/evs/api/query/HasInverseRole.java)
- [Rejected-request tests](../src/test/java/gov/nih/nci/evs/api/controller/SearchControllerHasInverseRoleInputValidationTests.java)
- [Behavior tests](../src/test/java/gov/nih/nci/evs/api/controller/SearchControllerHasInverseRoleBehaviorTests.java)
- [JSON field-binding tests](../src/test/java/gov/nih/nci/evs/api/query/HasInverseRoleJsonDeserializationTests.java)
- [Selector validation units](../src/test/java/gov/nih/nci/evs/api/query/HasInverseRoleSelectorValidationUnitTest.java)

## Diagrams

### has-inverse-role-input-validation-coverage.mmd

[Mermaid source](has-inverse-role-input-validation-coverage.mmd)

```mermaid
%% Scoped to PR #561: HasInverseRole; approved input choices and case counts preserved.
%% Skills: elijahsimkin/claude-skills main c1a76c336048c576deb22de4c7c8dcb663956f15
%% Original snapshot: dea0d472ddd98548ebc9b039745fa1f40b8f98de.
%% NotBlank and the split blank/unknown error assertions describe the current PR.
%%{init: {'theme':'neutral','flowchart':{'htmlLabels':true,'nodeSpacing':24,'rankSpacing':40},'themeVariables':{'fontSize':'15px'}}}%%
flowchart LR
  classDef happy fill:#E1F5EE,stroke:#0F6E56,color:#085041;
  classDef unhappy fill:#FAECE7,stroke:#993C1D,color:#712B13;
  E["SearchController.search<br/>POST /api/v1/concept/{terminology}/search<br/>HasInverseRole · PR #561<br/>17 rejected requests; NCIt 25.12e<br/>Shared endpoint limits and licensed terminology tests remain separate"]
  RP["body.role : String<br/>HasInverseRole<br/>role ∈ nonblank ∩ (RoleNames(t) ∪ RoleCodes(t))<br/>Required; omitted binds null; exact catalog membership<br/>Owners: getter constraints, node validate, Jackson converter"]
  RQY["role ≠ null"]
  RQYC["Present selector in {&quot;R105&quot;,<br/>&quot;Disease_Has_Abnormal_Cell&quot;}"]
  RQYT["SearchControllerHasInverseRoleBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance via behavior<br/>Dedicated endpoint acceptance test: no test<br/>Approved behavior/validation separation retained"]
  RQN["role = null after binding"]
  RQNC["Selector omitted; explicit null<br/>→ HTTP 400; role: must not be blank"]
  RQNT["SearchControllerHasInverseRoleInputValidationTests<br/>testMissingSelectorReturnsBadRequestNamingField<br/>✓ explicit · endpoint · 2 cases"]
  RSY["JSON shape is String"]
  RSYC["Selector strings {&quot;R105&quot;,<br/>&quot;Disease_Has_Abnormal_Cell&quot;}"]
  RSYT["SearchControllerHasInverseRoleBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance via behavior<br/>Dedicated endpoint acceptance test: no test<br/>Approved behavior/validation separation retained"]
  RSN["JSON shape is object or array"]
  RSNC["role = {}; role = []<br/>Other field valid → HTTP 400<br/>Jackson exception path names role"]
  RSNT["SearchControllerHasInverseRoleInputValidationTests<br/>testStructuredStringFieldReturnsBadRequestWithBindingError<br/>✓ explicit · endpoint · 2 selector cases per node"]
  RMY["role ∈ RoleNames(t) ∪ RoleCodes(t)"]
  RMYC["Exact catalog selector forms<br/>{&quot;R105&quot;,<br/>&quot;Disease_Has_Abnormal_Cell&quot;}"]
  RMYTU["HasInverseRoleSelectorValidationUnitTest<br/>testKnownSelectorPassesUsingItsOwnCatalog<br/>✓ explicit · node unit · code and name per node"]
  RMYTH["SearchControllerHasInverseRoleBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance via behavior<br/>Dedicated endpoint acceptance test: no test<br/>Approved behavior/validation separation retained"]
  RMN["role ∉ RoleNames(t) ∪ RoleCodes(t)<br/>Guard after NotBlank"]
  RMNC["{&quot;__EVS_UNKNOWN_ROLE__&quot;,<br/>&quot;A32&quot;,<br/>&quot;disease_has_abnormal_cell&quot;,<br/>&quot;Disease_Has_Abnormal_Cel&quot;,<br/>&quot;isease_Has_Abnormal_Cell&quot;,<br/>&quot;Disease_Has_Abnormal_Cellx&quot;,<br/>&quot; Disease_Has_Abnormal_Cell &quot;,<br/>&quot;Disease_Has_Abnormal_Cell*&quot;}<br/>→ HTTP 400; names field, value, terminology; available roles listed<br/>UnknownRoleException translated by SearchController"]
  RMNT["SearchControllerHasInverseRoleInputValidationTests<br/>testUnknownSelectorReturnsBadRequestWithFieldError<br/>✓ explicit · endpoint · 8 cases"]
  TP["body.target : String ∪ {null}<br/>Owner: HasRelationship, inherited by all four nodes<br/>Optional; omitted binds null<br/>Any String is in the approved target domain"]
  TSY["JSON target is String"]
  TSYC["Code/full name; empty string; one space; unmatched text"]
  TSYT["SearchControllerHasInverseRoleBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance via behavior<br/>No new acceptance tests added"]
  TSN["JSON target is object or array"]
  TSNC["target = {}; target = []<br/>Selector stays valid → HTTP 400<br/>Jackson exception path names target"]
  TSNT["SearchControllerHasInverseRoleInputValidationTests<br/>testStructuredStringFieldReturnsBadRequestWithBindingError<br/>✓ explicit · endpoint · 2 cases"]
  TOY["target omitted or target = null"]
  TOYC["Both states are legal and remain separate<br/>→ accepted without target restriction"]
  TOYT["SearchControllerHasInverseRoleBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance<br/>4 cases: two selector forms × two states"]
  TON["Target-presence rule violated"]
  TONC["N/A: no required-target restriction<br/>No forbidden omitted/null state"]
  TONT["N/A: no rejection test required for a nonexistent rule"]
  TMY["target is any String; no target-catalog restriction"]
  TMYC["Approved nonmatching target strings<br/>∅ empty by design (user-approved domain)<br/>Values are valid inputs, not candidate 400 errors"]
  TMYT["SearchControllerHasInverseRoleBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit empty-page behavior; ✓ implicit acceptance<br/>Valid empty results stay in BehaviorTests"]
  TMN["Target membership predicate fails"]
  TMNC["N/A: no target-membership predicate exists"]
  TMNT["N/A: no rejection case is invented"]
  FP["body properties : Object<br/>Owner: Jackson converter + concrete node model<br/>Fields ⊆ {type, own selector, target}"]
  FY["fields ⊆ allowed fields"]
  FYC["Each reviewed body with its own selector<br/>Target may be present, omitted or null"]
  FYT["SearchControllerHasInverseRoleBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint · allowed body shapes"]
  FN["fields ⊄ allowed fields"]
  FNC["Extra source = &quot;NCI&quot;<br/>→ HTTP 400 naming source"]
  FNT["SearchControllerHasInverseRoleInputValidationTests<br/>testUnknownFieldReturnsBadRequestNamingField<br/>✓ explicit · endpoint · 1 case"]
  L["Green = expected acceptance; red = expected rejection, not execution.<br/>✓ explicit = direct assertion at stated layer; ✓ implicit = behavior-derived acceptance.<br/>17 rejection invocations; acceptance evidence adds no invocations.<br/>No target-membership rejection is invented for the approved arbitrary strings.<br/>No tests are added by these diagrams."]
  E --> RP
  RP --> RQY
  RQY --> RQYC
  RQYC --> RQYT
  RP --> RQN
  RQN --> RQNC
  RQNC --> RQNT
  RP --> RSY
  RSY --> RSYC
  RSYC --> RSYT
  RP --> RSN
  RSN --> RSNC
  RSNC --> RSNT
  RP --> RMY
  RMY --> RMYC
  RMYC --> RMYTU
  RMYC --> RMYTH
  RP --> RMN
  RMN --> RMNC
  RMNC --> RMNT
  E --> TP
  TP --> TSY
  TSY --> TSYC
  TSYC --> TSYT
  TP --> TSN
  TSN --> TSNC
  TSNC --> TSNT
  TP --> TOY
  TOY --> TOYC
  TOYC --> TOYT
  TP --> TON
  TON --> TONC
  TONC --> TONT
  TP --> TMY
  TMY --> TMYC
  TMYC --> TMYT
  TP --> TMN
  TMN --> TMNC
  TMNC --> TMNT
  E --> FP
  FP --> FY
  FY --> FYC
  FYC --> FYT
  FP --> FN
  FN --> FNC
  FNC --> FNT
  class RQY,RQYC,RQYT,RSY,RSYC,RSYT,RMY,RMYC,RMYTU,RMYTH,TSY,TSYC,TSYT,TOY,TOYC,TOYT,TMY,TMYC,TMYT,FY,FYC,FYT happy;
  class RQN,RQNC,RQNT,RSN,RSNC,RSNT,RMN,RMNC,RMNT,TSN,TSNC,TSNT,FN,FNC,FNT unhappy;
  RBY["body.role is nonblank"]
  RBYC["role = &quot;R105&quot; or &quot;Disease_Has_Abnormal_Cell&quot;"]
  RBYT["SearchControllerHasInverseRoleBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance via behavior"]
  RBN["body.role is blank (nonnull)"]
  RBNC["role = &quot;&quot;; role = &quot; &quot;<br/>→ HTTP 400; role: must not be blank"]
  RBNT["SearchControllerHasInverseRoleInputValidationTests<br/>testBlankSelectorReturnsBadRequestWithFieldError<br/>✓ explicit · endpoint · 2 cases"]
  RP --> RBY
  RBY --> RBYC
  RBYC --> RBYT
  RP --> RBN
  RBN --> RBNC
  RBNC --> RBNT
  class RBY,RBYC,RBYT happy;
  class RBN,RBNC,RBNT unhappy;
```

### has-inverse-role-behavior-coverage.mmd

[Mermaid source](has-inverse-role-behavior-coverage.mmd)

```mermaid
%% Scoped to PR #561: HasInverseRole; reviewed multiword target coverage added.
%% Skills: elijahsimkin/claude-skills main c1a76c336048c576deb22de4c7c8dcb663956f15
%% Baseline: 4b530d688ac460a5d8091392ee0734e64a6ebf2c; expanded target choices below.
%%{init: {'theme':'neutral','flowchart':{'htmlLabels':true,'nodeSpacing':24,'rankSpacing':40},'themeVariables':{'fontSize':'15px'}}}%%
flowchart LR
  classDef happy fill:#E1F5EE,stroke:#0F6E56,color:#085041;
  classDef unhappy fill:#FAECE7,stroke:#993C1D,color:#712B13;
  E["SearchController.search<br/>POST /api/v1/concept/{terminology}/search<br/>HasInverseRole · PR #561 · 40 valid-query cases<br/>Complete approved selector × target product"]
  IR["HasInverseRole · PR #561<br/>roles selector; inverse relationship list<br/>Inputs: terminology, role, target<br/>Selected product: 1 × 2 × 20 = 40"]
  IRS["Selected role domain<br/>{&quot;R105&quot;,<br/>&quot;Disease_Has_Abnormal_Cell&quot;}<br/>Both forms cross every target choice"]
  IRM["Exact code/full-name targets<br/>{&quot;C3224&quot;,<br/>&quot;Melanoma&quot;,<br/>&quot;C111020&quot;,<br/>&quot;Uveal Class 1 Melanoma&quot;}<br/>8 cases after crossing both selector forms"]
  IRMP["Expected MATCHING_PAGE<br/>Dependent oracle, not another independent input<br/>Exact total + ordered codes + version; fixed page tuple"]
  IRMT["SearchControllerHasInverseRoleBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit · endpoint · 8 parameterized cases"]
  IRZ["Valid nonmatching target strings<br/>{&quot;melanoma&quot;,<br/>&quot;Melan&quot;,<br/>&quot;Melanom&quot;,<br/>&quot;elanoma&quot;,<br/>&quot;Melanomax&quot;,<br/>&quot;Melanoma*&quot;,<br/>&quot;Uveal&quot;,<br/>&quot;Uveal Class 1&quot;,<br/>&quot;Class 1 Melanoma&quot;,<br/>&quot;C2442&quot;,<br/>&quot; Melanoma &quot;,<br/>&quot;__EVS_UNKNOWN_TARGET__&quot;,<br/>&quot;&quot;,<br/>&quot; &quot;}<br/>28 cases after crossing both selector forms"]
  IRZP["Expected EMPTY_PAGE<br/>Dependent oracle, not another independent input<br/>Exact total + ordered codes + version; fixed page tuple"]
  IRZT["SearchControllerHasInverseRoleBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit · endpoint · 28 parameterized cases"]
  IRO["Optional target states<br/>{omitted, explicit null}<br/>4 cases after crossing both selector forms"]
  IROP["Expected UNRESTRICTED_PAGE<br/>Dependent oracle, not another independent input<br/>Exact total + ordered codes + version; fixed page tuple"]
  IROT["SearchControllerHasInverseRoleBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit · endpoint · 4 parameterized cases"]
  IRX["Same-entry exclusion · target C2442<br/>C36873: inverse R150 → C2442; inverse R105 → C3224<br/>No inverse R105 → C2442 entry anywhere<br/>Both selector forms expect total 0 and empty codes<br/>Incorrect split-entry query returns C36873 (total 1)<br/>✓ explicit · same behavior method · 2 of 28 nonmatching cases"]
  L["All 40 selected combinations are present; no sampling.<br/>The matching/nonmatching/optional unions partition the target choices.<br/>Omitted and explicit null remain distinct.<br/>Include, paging/defaults and JSON stay separate.<br/>Current focused execution: all 40 behavior cases passed.<br/>Original OWL reviewed; read-only same-entry vs split-entry queries discriminate the fixture."]
  E --> IR
  IR --> IRS
  IRS --> IRM
  IRM --> IRMP
  IRMP --> IRMT
  IRS --> IRZ
  IRZ --> IRZP
  IRZP --> IRZT
  IRS --> IRO
  IRO --> IROP
  IROP --> IROT
  IRZT --> IRX
  IRMT --> IRX
  class IRM,IRMP,IRMT,IRZ,IRZP,IRZT,IRO,IROP,IROT happy;
```

### has-inverse-role-json-coverage.mmd

[Mermaid source](has-inverse-role-json-coverage.mmd)

```mermaid
%% Scoped to PR #561: HasInverseRole; no tests or domains changed.
%% Skills: elijahsimkin/claude-skills main c1a76c336048c576deb22de4c7c8dcb663956f15
%% Application: dea0d472ddd98548ebc9b039745fa1f40b8f98de; approved scope and cases unchanged.
%%{init: {'theme':'neutral','flowchart':{'htmlLabels':true,'nodeSpacing':24,'rankSpacing':40},'themeVariables':{'fontSize':'15px'}}}%%
flowchart LR
  classDef happy fill:#E1F5EE,stroke:#0F6E56,color:#085041;
  classDef unhappy fill:#FAECE7,stroke:#993C1D,color:#712B13;
  E["JacksonConfiguration.objectMapper<br/>HasInverseRole JSON deserialization · PR #561<br/>2 cases owned by this PR<br/>Plus 6 shared cases owned by #531, referenced as shared-layer evidence"]
  W["JSON string literal → Java String<br/>Six confirmed literal/value pairs<br/>empty; one space; three spaces; TAB; LF; U+2003"]
  WC["Exact expected value, length and Unicode code points<br/>No trimming or normalization"]
  WT["JsonStringDeserializationTests<br/>testWhitespaceStringPreservesExactValue<br/>✓ explicit · mapper unit · 6 cases<br/>Six shared cases owned by #531; counted once in the 172-case plan."]
  IR["HasInverseRole binding through EvsQuery discriminator<br/>role = U+2003; target = U+2003<br/>One field varied in each case"]
  IRC["Concrete HasInverseRole class + exact field value"]
  IRT["HasInverseRoleJsonDeserializationTests<br/>testRolePreservesEmSpace<br/>testTargetPreservesEmSpace<br/>✓ explicit · mapper unit · 2 cases"]
  L["JSON preservation does not imply HTTP acceptance.<br/>Endpoint string products retain empty string and one space only.<br/>Null/omission remain distinct approved endpoint states.<br/>No library resource-default boundaries or new cases are introduced."]
  E --> W
  W --> WC
  WC --> WT
  E --> IR
  IR --> IRC
  IRC --> IRT
  class WC,WT,IRC,IRT happy;
```
