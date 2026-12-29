# HasRole test coverage

PR #531; code/test source revision `fec0c2a65c4e5cd6b081592588b42edaec58ae24`. Skills were freshly checked at `elijahsimkin/claude-skills` main `c1a76c336048c576deb22de4c7c8dcb663956f15` (contract-coverage-map and behavior-matrix, including its interaction-analysis recipe). The approved test input choices and invocation counts are preserved; the current NotBlank message consistency change is documented below.

This PR owns **17 rejected endpoint + 20 valid behavior + 8 JSON cases = 45** of the four-node 172-case plan. The JSON count includes six shared whitespace cases and two HasRole field cases. Selector validation unit checks are outside that plan.

## Composite validation compatibility

The complete #531 diff removes the former `checkRoles` overrides from `And`, `Or`, and `Not`; it does not add recursive `validate` forwarding. This changes unknown-role handling inside composites from HTTP 400 to normal query execution. `And` can return an empty result, `Or` can retain its valid alternatives, and `Not` can broaden the match set. Direct HasRole metadata validation remains active. Composite selector validation is deferred to the logical-node work.

And/Or request bodies use `children`; Not uses `child`. For example, `{"type":"And","children":[{"type":"HasRole","role":"Not_A_Role","target":"C12971"}]}` exercises this deferred validation. `queries` is not a supported And property.

The old mixed coverage map is retired and no longer labels the deleted nested-role rejection tests as explicitly covered. These per-node diagrams cover direct HasRole requests only. The release notes separately require all four relationship keyword mappings and their backfill before deployment; the locally completed migration does not establish deployment readiness elsewhere.

Role and association selectors now use NotBlank consistently: blank, omitted and null roles return HTTP 400 with `role: must not be blank`. Nonblank unknown roles retain their metadata-membership error and available-role list. Existing bean-validation cascading also enforces NotBlank inside composites; no recursive metadata-validation hook is added.

## Blank-role error consistency

The role getter now uses NotBlank, matching association selectors. Empty string and one space are isolated in an inline `getBlankSelectorInputs` product and assert HTTP 400 plus `role` and `must not be blank`. The eight nonblank unknown-selector cases retain the metadata error and valid-role list. Omitted/null cases now also assert `must not be blank`. The validation inventory remains **2 blank + 8 unknown + 2 missing/null + 4 structural + 1 unknown-field = 17**; no domain choices or counts were added.

Existing bean-validation cascading applies this constraint within composite bodies too. Nonblank unknown-role catalog validation remains deferred there, and And/Or/Not are not modified.

## Scope and conventions

Requests use the explicit singleton `{"ncit_25.12e"}`. Both selector forms occur in every behavior product, including nonmatching and omitted/null-target groups. The application selector domain is the searched terminology's exact role names/codes; NotBlank applies before node metadata validation. Target strings are valid even if no concept matches; omission binds null and both states remain separate test choices. Valid inputs remain in BehaviorTests; rejected requests remain in InputValidationTests; JSON preservation remains at the mapper layer.

Green/red in the contract map mean expected acceptance/rejection. Coverage labels remain independent: `✓ explicit` is a direct assertion at the stated layer, `✓ implicit` denotes endpoint acceptance inferred from a behavior test. Explicit unit acceptance of selector code/name does not become a separate endpoint acceptance test. The diagram records that distinction without adding duplicate tests.

Include projections belong to independent draft #563. Paging/default behavior remains in existing shared endpoint suites. Their cross-products with node inputs are omitted under the user's explicitly approved scope; global independence of paging/backend resource effects is not claimed. ExpectedPage is dependent oracle data, not another independent product factor.

## Same-entry exclusion: corrected finding

Covered by the existing positive tuple R105 × C36873. Exact total 308 excludes 92 split-entry-only false candidates. For example, Vulvar Nevus (C128289) has R105 → C12922 and R139 → C36873, but no R105 → C36873. Its zero-result tuples do not independently expose that error.

These findings came from read-only enumeration of the original NCIt 25.12e inferred OWL, SHA-256 `3dd1276a319111f2585461ff0e3768d6ef09bc1bc1af91803e426e9eb4ae5120`. Incoming lists were interpreted as reversed forward relationships. No mutation tests were executed. They are fixture-backed discrimination findings, not a claim of completeness against every possible query defect.

## Verification and limits

Current #531 verification against the separately backfilled local NCIt index passes all **49 current checks**: 17 rejected requests, 20 valid behavior cases, two node JSON bindings, six shared JSON strings and four selector units. Compilation and Spotless pass. This includes the full-name cases that previously failed before the local mapping/backfill.

The three original develop-mcp nested-role rejection tests were also replayed from temporary sources/output outside the project tree. All three failed their expected-400 assertions with actual HTTP 200: `testHasRoleWithUnknownRoleInAndReturnsBadRequest`, `testHasRoleWithUnknownRoleInOrReturnsBadRequest`, and `testHasRoleWithUnknownRoleInNotReturnsBadRequest`. These are confirmed compatibility regressions under the explicitly deferred composite selector validation; they are not credited as passing coverage or silently included in the 49 current checks. No composite forwarding or production Java change is added by this documentation correction.

The earlier full four-node 172-case run had 164 passed and eight full-name failures on the then-unmigrated local index. That is historical evidence, not the current HasRole result. Tests never prepare or migrate the index; the separate operator migration does not establish readiness of other environments.

The result oracle checks the exact declared total and ordered page for NCIt 25.12e, not every page. Source/provenance and expected code lists are recorded in [relationship-ncit.md](../src/test/resources/query-expectations/relationship-ncit.md). Generic parser limits, licensed fixtures and composite behavior are outside the direct-node diagrams.

## Rejected requests: exact evidence

Source: [SearchControllerHasRoleInputValidationTests.java](../src/test/java/gov/nih/nci/evs/api/controller/SearchControllerHasRoleInputValidationTests.java). Terminology is the explicit singleton `{"ncit_25.12e"}`.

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

Unit-layer acceptance: `HasRoleSelectorValidationUnitTest.testKnownSelectorPassesUsingItsOwnCatalog`, separately parameterized with `"R105"`, `"Disease_Has_Abnormal_Cell"`. Verifies the node retrieves its own catalog. `testSelectorFromOtherCatalogThrowsUnknownRoleException` verifies wrong-catalog rejection. These are direct node/service-mock checks, not endpoint acceptance tests.

## Complete approved behavior product

Every row below uses `SearchControllerHasRoleBehaviorTests.testValidInputsReturnReviewedExpectedPage`. Selector is outermost and target varies fastest in document order; these row numbers are not provider/JUnit display indices.

| Row | Terminology | Selector | Target state / value | Expected page | Existing test method |
|---:|---|---|---|---|---|
| 1 | `ncit_25.12e` | `R105` | `"C36873"` | `MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 2 | `ncit_25.12e` | `R105` | `"Melanoma Cell"` | `MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 3 | `ncit_25.12e` | `R105` | `"melanoma cell"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 4 | `ncit_25.12e` | `R105` | `"melanoma"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 5 | `ncit_25.12e` | `R105` | `" Melanoma Cell "` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 6 | `ncit_25.12e` | `R105` | `"__EVS_UNKNOWN_TARGET__"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 7 | `ncit_25.12e` | `R105` | `""` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 8 | `ncit_25.12e` | `R105` | `" "` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 9 | `ncit_25.12e` | `R105` | `omitted field` | `UNRESTRICTED_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 10 | `ncit_25.12e` | `R105` | `explicit null` | `UNRESTRICTED_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 11 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `"C36873"` | `MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 12 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `"Melanoma Cell"` | `MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 13 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `"melanoma cell"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 14 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `"melanoma"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 15 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `" Melanoma Cell "` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 16 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `"__EVS_UNKNOWN_TARGET__"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 17 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `""` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 18 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `" "` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 19 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `omitted field` | `UNRESTRICTED_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 20 | `ncit_25.12e` | `Disease_Has_Abnormal_Cell` | `explicit null` | `UNRESTRICTED_PAGE` | `testValidInputsReturnReviewedExpectedPage` |

## Code and test sources

- [Node implementation](../src/main/java/gov/nih/nci/evs/api/query/HasRole.java)
- [Rejected-request tests](../src/test/java/gov/nih/nci/evs/api/controller/SearchControllerHasRoleInputValidationTests.java)
- [Behavior tests](../src/test/java/gov/nih/nci/evs/api/controller/SearchControllerHasRoleBehaviorTests.java)
- [JSON field-binding tests](../src/test/java/gov/nih/nci/evs/api/query/JsonStringDeserializationTests.java)
- [Selector validation units](../src/test/java/gov/nih/nci/evs/api/query/HasRoleSelectorValidationUnitTest.java)

## Diagrams

### has-role-input-validation-coverage.mmd

[Mermaid source](has-role-input-validation-coverage.mmd)

```mermaid
%% Scoped to PR #531: HasRole; approved input choices and case counts preserved.
%% Skills: elijahsimkin/claude-skills main c1a76c336048c576deb22de4c7c8dcb663956f15
%% Original snapshot: dea0d472ddd98548ebc9b039745fa1f40b8f98de.
%% NotBlank and the split blank/unknown error assertions describe the current PR.
%%{init: {'theme':'neutral','flowchart':{'htmlLabels':true,'nodeSpacing':24,'rankSpacing':40},'themeVariables':{'fontSize':'15px'}}}%%
flowchart LR
  classDef happy fill:#E1F5EE,stroke:#0F6E56,color:#085041;
  classDef unhappy fill:#FAECE7,stroke:#993C1D,color:#712B13;
  E["SearchController.search<br/>POST /api/v1/concept/{terminology}/search<br/>HasRole · PR #531<br/>17 rejected requests; NCIt 25.12e<br/>Shared endpoint limits and licensed terminology tests remain separate"]
  RP["body.role : String<br/>HasRole<br/>role ∈ nonblank ∩ (RoleNames(t) ∪ RoleCodes(t))<br/>Required; omitted binds null; exact catalog membership<br/>Owners: getter constraints, node validate, Jackson converter"]
  RQY["role ≠ null"]
  RQYC["Present selector in {&quot;R105&quot;,<br/>&quot;Disease_Has_Abnormal_Cell&quot;}"]
  RQYT["SearchControllerHasRoleBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance via behavior<br/>Dedicated endpoint acceptance test: no test<br/>Approved behavior/validation separation retained"]
  RQN["role = null after binding"]
  RQNC["Selector omitted; explicit null<br/>→ HTTP 400; role: must not be blank"]
  RQNT["SearchControllerHasRoleInputValidationTests<br/>testMissingSelectorReturnsBadRequestNamingField<br/>✓ explicit · endpoint · 2 cases"]
  RSY["JSON shape is String"]
  RSYC["Selector strings {&quot;R105&quot;,<br/>&quot;Disease_Has_Abnormal_Cell&quot;}"]
  RSYT["SearchControllerHasRoleBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance via behavior<br/>Dedicated endpoint acceptance test: no test<br/>Approved behavior/validation separation retained"]
  RSN["JSON shape is object or array"]
  RSNC["role = {}; role = []<br/>Other field valid → HTTP 400<br/>Jackson exception path names role"]
  RSNT["SearchControllerHasRoleInputValidationTests<br/>testStructuredStringFieldReturnsBadRequestWithBindingError<br/>✓ explicit · endpoint · 2 selector cases per node"]
  RMY["role ∈ RoleNames(t) ∪ RoleCodes(t)"]
  RMYC["Exact catalog selector forms<br/>{&quot;R105&quot;,<br/>&quot;Disease_Has_Abnormal_Cell&quot;}"]
  RMYTU["HasRoleSelectorValidationUnitTest<br/>testKnownSelectorPassesUsingItsOwnCatalog<br/>✓ explicit · node unit · code and name per node"]
  RMYTH["SearchControllerHasRoleBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance via behavior<br/>Dedicated endpoint acceptance test: no test<br/>Approved behavior/validation separation retained"]
  RMN["role ∉ RoleNames(t) ∪ RoleCodes(t)<br/>Guard after NotBlank"]
  RMNC["{&quot;__EVS_UNKNOWN_ROLE__&quot;,<br/>&quot;A32&quot;,<br/>&quot;disease_has_abnormal_cell&quot;,<br/>&quot;Disease_Has_Abnormal_Cel&quot;,<br/>&quot;isease_Has_Abnormal_Cell&quot;,<br/>&quot;Disease_Has_Abnormal_Cellx&quot;,<br/>&quot; Disease_Has_Abnormal_Cell &quot;,<br/>&quot;Disease_Has_Abnormal_Cell*&quot;}<br/>→ HTTP 400; names field, value, terminology; available roles listed<br/>UnknownRoleException translated by SearchController"]
  RMNT["SearchControllerHasRoleInputValidationTests<br/>testUnknownSelectorReturnsBadRequestWithFieldError<br/>✓ explicit · endpoint · 8 cases"]
  TP["body.target : String ∪ {null}<br/>Owner: HasRelationship, inherited by all four nodes<br/>Optional; omitted binds null<br/>Any String is in the approved target domain"]
  TSY["JSON target is String"]
  TSYC["Code/full name; empty string; one space; unmatched text"]
  TSYT["SearchControllerHasRoleBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance via behavior<br/>No new acceptance tests added"]
  TSN["JSON target is object or array"]
  TSNC["target = {}; target = []<br/>Selector stays valid → HTTP 400<br/>Jackson exception path names target"]
  TSNT["SearchControllerHasRoleInputValidationTests<br/>testStructuredStringFieldReturnsBadRequestWithBindingError<br/>✓ explicit · endpoint · 2 cases"]
  TOY["target omitted or target = null"]
  TOYC["Both states are legal and remain separate<br/>→ accepted without target restriction"]
  TOYT["SearchControllerHasRoleBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance<br/>4 cases: two selector forms × two states"]
  TON["Target-presence rule violated"]
  TONC["N/A: no required-target restriction<br/>No forbidden omitted/null state"]
  TONT["N/A: no rejection test required for a nonexistent rule"]
  TMY["target is any String; no target-catalog restriction"]
  TMYC["Approved nonmatching target strings<br/>∅ empty by design (user-approved domain)<br/>Values are valid inputs, not candidate 400 errors"]
  TMYT["SearchControllerHasRoleBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit empty-page behavior; ✓ implicit acceptance<br/>Valid empty results stay in BehaviorTests"]
  TMN["Target membership predicate fails"]
  TMNC["N/A: no target-membership predicate exists"]
  TMNT["N/A: no rejection case is invented"]
  FP["body properties : Object<br/>Owner: Jackson converter + concrete node model<br/>Fields ⊆ {type, own selector, target}"]
  FY["fields ⊆ allowed fields"]
  FYC["Each reviewed body with its own selector<br/>Target may be present, omitted or null"]
  FYT["SearchControllerHasRoleBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint · allowed body shapes"]
  FN["fields ⊄ allowed fields"]
  FNC["Extra source = &quot;NCI&quot;<br/>→ HTTP 400 naming source"]
  FNT["SearchControllerHasRoleInputValidationTests<br/>testUnknownFieldReturnsBadRequestNamingField<br/>✓ explicit · endpoint · 1 case"]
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
  RBYT["SearchControllerHasRoleBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance via behavior"]
  RBN["body.role is blank (nonnull)"]
  RBNC["role = &quot;&quot;; role = &quot; &quot;<br/>→ HTTP 400; role: must not be blank"]
  RBNT["SearchControllerHasRoleInputValidationTests<br/>testBlankSelectorReturnsBadRequestWithFieldError<br/>✓ explicit · endpoint · 2 cases"]
  RP --> RBY
  RBY --> RBYC
  RBYC --> RBYT
  RP --> RBN
  RBN --> RBNC
  RBNC --> RBNT
  class RBY,RBYC,RBYT happy;
  class RBN,RBNC,RBNT unhappy;
```

### has-role-behavior-coverage.mmd

[Mermaid source](has-role-behavior-coverage.mmd)

```mermaid
%% Scoped to PR #531: HasRole; no tests or domains changed.
%% Skills: elijahsimkin/claude-skills main c1a76c336048c576deb22de4c7c8dcb663956f15
%% Application: dea0d472ddd98548ebc9b039745fa1f40b8f98de; approved scope and cases unchanged.
%%{init: {'theme':'neutral','flowchart':{'htmlLabels':true,'nodeSpacing':24,'rankSpacing':40},'themeVariables':{'fontSize':'15px'}}}%%
flowchart LR
  classDef happy fill:#E1F5EE,stroke:#0F6E56,color:#085041;
  classDef unhappy fill:#FAECE7,stroke:#993C1D,color:#712B13;
  E["SearchController.search<br/>POST /api/v1/concept/{terminology}/search<br/>HasRole · PR #531 · 20 valid-query cases<br/>Complete approved selector × target product"]
  HR["HasRole · PR #531<br/>roles selector; forward relationship list<br/>Inputs: terminology, role, target<br/>Selected product: 1 × 2 × 10 = 20"]
  HRS["Selected role domain<br/>{&quot;R105&quot;,<br/>&quot;Disease_Has_Abnormal_Cell&quot;}<br/>Both forms cross every target choice"]
  HRM["Exact code/full-name targets<br/>{&quot;C36873&quot;,<br/>&quot;Melanoma Cell&quot;}<br/>4 cases after crossing both selector forms"]
  HRMP["Expected MATCHING_PAGE<br/>Dependent oracle, not another independent input<br/>Exact total + ordered codes + version; fixed page tuple"]
  HRMT["SearchControllerHasRoleBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit · endpoint · 4 parameterized cases"]
  HRZ["Valid nonmatching target strings<br/>{&quot;melanoma cell&quot;,<br/>&quot;melanoma&quot;,<br/>&quot; Melanoma Cell &quot;,<br/>&quot;__EVS_UNKNOWN_TARGET__&quot;,<br/>&quot;&quot;,<br/>&quot; &quot;}<br/>12 cases after crossing both selector forms"]
  HRZP["Expected EMPTY_PAGE<br/>Dependent oracle, not another independent input<br/>Exact total + ordered codes + version; fixed page tuple"]
  HRZT["SearchControllerHasRoleBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit · endpoint · 12 parameterized cases"]
  HRO["Optional target states<br/>{omitted, explicit null}<br/>4 cases after crossing both selector forms"]
  HROP["Expected UNRESTRICTED_PAGE<br/>Dependent oracle, not another independent input<br/>Exact total + ordered codes + version; fixed page tuple"]
  HROT["SearchControllerHasRoleBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit · endpoint · 4 parameterized cases"]
  HRX["Same-entry exclusion: covered by existing matching cases<br/>R105 × C36873 asserts total 308<br/>C128289 (Vulvar Nevus): R105 → C12922; R139 → C36873<br/>No R105 → C36873 on that concept<br/>Separate-entry matching would add 92 false matches<br/>The zero-result cases alone do not expose this mistake"]
  L["All 20 selected combinations are present; no sampling.<br/>The matching/nonmatching/optional unions partition the target choices.<br/>Omitted and explicit null remain distinct.<br/>Include, paging/defaults and JSON stay separate.<br/>Current direct behavior execution: all 20 passed after the separate local backfill.<br/>Same-entry findings are source-backed; no mutation tests were executed."]
  E --> HR
  HR --> HRS
  HRS --> HRM
  HRM --> HRMP
  HRMP --> HRMT
  HRS --> HRZ
  HRZ --> HRZP
  HRZP --> HRZT
  HRS --> HRO
  HRO --> HROP
  HROP --> HROT
  HRMT --> HRX
  class HRM,HRMP,HRMT,HRZ,HRZP,HRZT,HRO,HROP,HROT,HRX happy;
```

### has-role-json-coverage.mmd

Field-wiring cases now run as rows in the shared JsonStringDeserializationTests; values and counts are preserved.

[Mermaid source](has-role-json-coverage.mmd)

```mermaid
%% Scoped to PR #531: HasRole; case domains unchanged.
%% Skills: elijahsimkin/claude-skills main c1a76c336048c576deb22de4c7c8dcb663956f15
%% Application: dea0d472ddd98548ebc9b039745fa1f40b8f98de; approved scope and cases unchanged.
%%{init: {'theme':'neutral','flowchart':{'htmlLabels':true,'nodeSpacing':24,'rankSpacing':40},'themeVariables':{'fontSize':'15px'}}}%%
flowchart LR
  classDef happy fill:#E1F5EE,stroke:#0F6E56,color:#085041;
  classDef unhappy fill:#FAECE7,stroke:#993C1D,color:#712B13;
  E["JacksonConfiguration.objectMapper<br/>HasRole JSON deserialization · PR #531<br/>8 cases owned by this PR (6 shared + 2 node fields)"]
  W["JSON string literal → Java String<br/>Six confirmed literal/value pairs<br/>empty; one space; three spaces; TAB; LF; U+2003"]
  WC["Exact expected value, length and Unicode code points<br/>No trimming or normalization"]
  WT["JsonStringDeserializationTests<br/>testWhitespaceStringPreservesExactValue<br/>✓ explicit · mapper unit · 6 cases<br/>Six shared cases owned by #531; counted once in the 172-case plan."]
  HR["HasRole binding through EvsQuery discriminator<br/>role = U+2003; target = U+2003<br/>One field varied in each case"]
  HRC["Concrete HasRole class + exact field value"]
  HRT["JsonStringDeserializationTests<br/>testQueryStringFieldPreservesEmSpace<br/>HasRole rows<br/>✓ explicit · mapper unit · 2 cases"]
  L["JSON preservation does not imply HTTP acceptance.<br/>Endpoint string products retain empty string and one space only.<br/>Null/omission remain distinct approved endpoint states.<br/>No library resource-default boundaries or new cases are introduced."]
  E --> W
  W --> WC
  WC --> WT
  E --> HR
  HR --> HRC
  HRC --> HRT
  class WC,WT,HRC,HRT happy;
```

Current blank-role verification: **49 passed, 0 failed, 0 skipped** (17 validation, 20 behavior, 2 field-binding, 6 shared JSON and 4 selector-unit checks). Java 25 compilation and Spotless pass; the updated validation diagram rendered successfully through Kroki POST.
