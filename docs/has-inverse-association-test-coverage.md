# HasInverseAssociation test coverage

PR #562; initial diagram code/test source revision `07a47aa2b9544b53e7c0d04704520f9d7b9c46b2`. Skills were freshly checked at `elijahsimkin/claude-skills` main `c1a76c336048c576deb22de4c7c8dcb663956f15` (contract-coverage-map and behavior-matrix, including its interaction-analysis recipe). Behavior fixtures are extended to close gaps against merged #550; input validation, JSON cases, production code and dependencies are unchanged.

This PR owns **17 rejected endpoint + 34 valid behavior + 2 JSON cases = 53** plan cases (14 more than the original 39 cases for this node). The six shared whitespace cases are owned and counted by #531, rather than duplicated here. Selector validation unit checks are outside that plan.

## Scope and conventions

Requests use the explicit singleton `{"ncit_25.12e"}`. Both selector forms occur in every behavior product, including nonmatching and omitted/null-target groups. The application selector domain is the searched terminology's exact association names/codes; NotBlank applies before node metadata validation. Target strings are valid even if no concept matches; omission binds null and both states remain separate test choices. Valid inputs remain in BehaviorTests; rejected requests remain in InputValidationTests; JSON preservation remains at the mapper layer.

Green/red in the contract map mean expected acceptance/rejection. Coverage labels remain independent: `✓ explicit` is a direct assertion at the stated layer, `✓ implicit` denotes endpoint acceptance inferred from a behavior test. Explicit unit acceptance of selector code/name does not become a separate endpoint acceptance test. The diagram records that distinction without adding duplicate tests.

Include projections belong to independent draft #563. Paging/default behavior remains in existing shared endpoint suites. Their cross-products with node inputs are omitted under the user's explicitly approved scope; global independence of paging/backend resource effects is not claimed. ExpectedPage is dependent oracle data, not another independent product factor.

## Same-entry exclusion: corrected finding

The reviewed unrelated source C101857 (CDISC SDTM Diabetes Therapy Terminology) has A12 → C99532 (Diabetes Therapy), no A32 relationships. C139651 (Alpha-glucosidase Inhibitor) has A32 → C99532. The query A32 × C101857 must return total 0; joining different inverse entries incorrectly returns exactly C99532. Read-only local index probes confirmed both results (0 versus 1), without changing data. Both selector forms exercise this case.

Original NCIt 25.12e inferred OWL SHA-256 `3dd1276a319111f2585461ff0e3768d6ef09bc1bc1af91803e426e9eb4ae5120` was independently enumerated. Multiword source C101132 (mTOR1/2 Kinase Inhibitor ME-344) has exactly A32 → C1909. Its code/full name return total 1 and [C1909]. First/last-word fragments, an appended character and wildcard are zero-result inputs. These fixtures close the full-multiword and cross-entry gaps relative to #550.

## Unknown-association error details

This section and the validation diagram describe the current error-list change, superseding the initial snapshot for this message contract.

UnknownAssociationException now lists every available association as `code (name)`, in the same code order used by the role error. The node passes its already-fetched metadata map; no extra request is needed. The existing wrong-catalog unit case supplies A32 then A14 and asserts the exact message containing A14 then A32, verifying both entries and ordering. All eight unknown-selector endpoint cases now also assert the association-list suffix and a known code/name pair. Blank/null errors remain bean-validation failures. No test domains or invocation counts changed. Current verification: all 20 focused cases for this PR pass (17 rejected requests and three selector unit cases); compilation and Spotless pass. Both PRs together have 40 passing focused cases.

Fixture-extension provenance: [inverse-association-ncit.md](../src/test/resources/query-expectations/inverse-association-ncit.md). It is kept separate so the inverse drafts can merge independently without competing edits to the shared fixture inventory.

## Verification and limits

Current focused verification: **56 passed, 0 failed, 0 skipped** (34 behavior, 17 validation, 2 JSON field binding, 3 selector unit). Shared six whitespace cases including empty-string preservation remain in #531; concrete field wiring matches #550. No duplicated whitespace matrix was added.

The result oracle checks the exact declared total and ordered page for NCIt 25.12e, not every page. Source/provenance and expected code lists are recorded in [relationship-ncit.md](../src/test/resources/query-expectations/relationship-ncit.md). Schema/parser defaults, licensed fixtures and composites are outside these node diagrams.

## Rejected requests: exact evidence

Source: [SearchControllerHasInverseAssociationInputValidationTests.java](../src/test/java/gov/nih/nci/evs/api/controller/SearchControllerHasInverseAssociationInputValidationTests.java). Terminology is the explicit singleton `{"ncit_25.12e"}`.

| Input case | Expected rejection / assertions | Existing test method | Evidence |
|---|---|---|---|
| `association` = `""` | 400; association + must not be blank | `testBlankSelectorReturnsBadRequestWithFieldError` | ✓ endpoint; passed |
| `association` = `" "` | 400; association + must not be blank | `testBlankSelectorReturnsBadRequestWithFieldError` | ✓ endpoint; passed |
| `association` = `"__EVS_UNKNOWN_ASSOCIATION__"` | 400; error names association, supplied selector and terminology, and lists valid association codes/names | `testUnknownSelectorReturnsBadRequestWithFieldError` | ✓ endpoint; passed |
| `association` = `"R105"` | 400; error names association, supplied selector and terminology, and lists valid association codes/names | `testUnknownSelectorReturnsBadRequestWithFieldError` | ✓ endpoint; passed |
| `association` = `"is_value_for_gdc_property"` | 400; error names association, supplied selector and terminology, and lists valid association codes/names | `testUnknownSelectorReturnsBadRequestWithFieldError` | ✓ endpoint; passed |
| `association` = `"Is_Value_For_GDC_Propert"` | 400; error names association, supplied selector and terminology, and lists valid association codes/names | `testUnknownSelectorReturnsBadRequestWithFieldError` | ✓ endpoint; passed |
| `association` = `"s_Value_For_GDC_Property"` | 400; error names association, supplied selector and terminology, and lists valid association codes/names | `testUnknownSelectorReturnsBadRequestWithFieldError` | ✓ endpoint; passed |
| `association` = `"Is_Value_For_GDC_Propertyx"` | 400; error names association, supplied selector and terminology, and lists valid association codes/names | `testUnknownSelectorReturnsBadRequestWithFieldError` | ✓ endpoint; passed |
| `association` = `" Is_Value_For_GDC_Property "` | 400; error names association, supplied selector and terminology, and lists valid association codes/names | `testUnknownSelectorReturnsBadRequestWithFieldError` | ✓ endpoint; passed |
| `association` = `"Is_Value_For_GDC_Property*"` | 400; error names association, supplied selector and terminology, and lists valid association codes/names | `testUnknownSelectorReturnsBadRequestWithFieldError` | ✓ endpoint; passed |
| `association` omitted | 400; error names field | `testMissingSelectorReturnsBadRequestNamingField` | ✓ endpoint; passed |
| `association` null | 400; error names field | `testMissingSelectorReturnsBadRequestNamingField` | ✓ endpoint; passed |
| `association` = `{}`; other field valid | 400; HttpMessageNotReadableException; Jackson path names field | `testStructuredStringFieldReturnsBadRequestWithBindingError` | ✓ endpoint; passed |
| `association` = `[]`; other field valid | 400; HttpMessageNotReadableException; Jackson path names field | `testStructuredStringFieldReturnsBadRequestWithBindingError` | ✓ endpoint; passed |
| `target` = `{}`; other field valid | 400; HttpMessageNotReadableException; Jackson path names field | `testStructuredStringFieldReturnsBadRequestWithBindingError` | ✓ endpoint; passed |
| `target` = `[]`; other field valid | 400; HttpMessageNotReadableException; Jackson path names field | `testStructuredStringFieldReturnsBadRequestWithBindingError` | ✓ endpoint; passed |
| Extra field `source="NCI"` | 400; binding exception names source | `testUnknownFieldReturnsBadRequestNamingField` | ✓ endpoint; passed |

Unit-layer acceptance: `HasInverseAssociationSelectorValidationUnitTest.testKnownSelectorPassesUsingItsOwnCatalog`, separately parameterized with `"A32"`, `"Is_Value_For_GDC_Property"`. Verifies the node retrieves its own catalog. `testSelectorFromOtherCatalogThrowsUnknownAssociationException` verifies wrong-catalog rejection. These are direct node/service-mock checks, not endpoint acceptance tests.

## Complete approved behavior product

Every row below uses `SearchControllerHasInverseAssociationBehaviorTests.testValidInputsReturnReviewedExpectedPage`. Selector is outermost and target varies fastest in document order; these row numbers are not provider/JUnit display indices.

| Row | Terminology | Selector | Target state / value | Expected page | Existing test method |
|---:|---|---|---|---|---|
| 1 | `ncit_25.12e` | `A32` | `"C3224"` | `MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 2 | `ncit_25.12e` | `A32` | `"Melanoma"` | `MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 3 | `ncit_25.12e` | `A32` | `"C101132"` | `MULTIWORD_MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 4 | `ncit_25.12e` | `A32` | `"mTOR1/2 Kinase Inhibitor ME-344"` | `MULTIWORD_MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 5 | `ncit_25.12e` | `A32` | `"melanoma"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 6 | `ncit_25.12e` | `A32` | `"Melan"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 7 | `ncit_25.12e` | `A32` | `"mTOR1/2 Kinase Inhibitor"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 8 | `ncit_25.12e` | `A32` | `"Kinase Inhibitor ME-344"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 9 | `ncit_25.12e` | `A32` | `"mTOR1/2 Kinase Inhibitor ME-344x"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 10 | `ncit_25.12e` | `A32` | `"mTOR1/2 Kinase Inhibitor ME-344*"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 11 | `ncit_25.12e` | `A32` | `"C101857"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 12 | `ncit_25.12e` | `A32` | `" Melanoma "` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 13 | `ncit_25.12e` | `A32` | `"__EVS_UNKNOWN_TARGET__"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 14 | `ncit_25.12e` | `A32` | `""` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 15 | `ncit_25.12e` | `A32` | `" "` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 16 | `ncit_25.12e` | `A32` | `omitted field` | `UNRESTRICTED_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 17 | `ncit_25.12e` | `A32` | `explicit null` | `UNRESTRICTED_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 18 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `"C3224"` | `MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 19 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `"Melanoma"` | `MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 20 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `"C101132"` | `MULTIWORD_MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 21 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `"mTOR1/2 Kinase Inhibitor ME-344"` | `MULTIWORD_MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 22 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `"melanoma"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 23 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `"Melan"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 24 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `"mTOR1/2 Kinase Inhibitor"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 25 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `"Kinase Inhibitor ME-344"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 26 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `"mTOR1/2 Kinase Inhibitor ME-344x"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 27 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `"mTOR1/2 Kinase Inhibitor ME-344*"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 28 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `"C101857"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 29 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `" Melanoma "` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 30 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `"__EVS_UNKNOWN_TARGET__"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 31 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `""` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 32 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `" "` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 33 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `omitted field` | `UNRESTRICTED_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 34 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `explicit null` | `UNRESTRICTED_PAGE` | `testValidInputsReturnReviewedExpectedPage` |

## Code and test sources

- [Node implementation](../src/main/java/gov/nih/nci/evs/api/query/HasInverseAssociation.java)
- [Rejected-request tests](../src/test/java/gov/nih/nci/evs/api/controller/SearchControllerHasInverseAssociationInputValidationTests.java)
- [Behavior tests](../src/test/java/gov/nih/nci/evs/api/controller/SearchControllerHasInverseAssociationBehaviorTests.java)
- [JSON field-binding tests](../src/test/java/gov/nih/nci/evs/api/query/JsonStringDeserializationTests.java)
- [Selector validation units](../src/test/java/gov/nih/nci/evs/api/query/HasInverseAssociationSelectorValidationUnitTest.java)

## Diagrams

### has-inverse-association-input-validation-coverage.mmd

[Mermaid source](has-inverse-association-input-validation-coverage.mmd)

```mermaid
%% Scoped to PR #562: HasInverseAssociation; no tests or domains changed.
%% Skills: elijahsimkin/claude-skills main c1a76c336048c576deb22de4c7c8dcb663956f15
%% Original application snapshot: dea0d472ddd98548ebc9b039745fa1f40b8f98de.
%% Error-list contract and assertions refreshed in this PR; approved domains and counts unchanged.
%%{init: {'theme':'neutral','flowchart':{'htmlLabels':true,'nodeSpacing':24,'rankSpacing':40},'themeVariables':{'fontSize':'15px'}}}%%
flowchart LR
  classDef happy fill:#E1F5EE,stroke:#0F6E56,color:#085041;
  classDef unhappy fill:#FAECE7,stroke:#993C1D,color:#712B13;
  E["SearchController.search<br/>POST /api/v1/concept/{terminology}/search<br/>HasInverseAssociation · PR #562<br/>17 rejected requests; NCIt 25.12e<br/>Shared endpoint limits and licensed terminology tests remain separate"]
  AP["body.association : String<br/>HasInverseAssociation<br/>association ∈ AssociationNames(t) ∪ AssociationCodes(t)<br/>Required; omitted binds null; exact catalog membership<br/>Owners: getter constraints, node validate, Jackson converter"]
  AQY["association ≠ null"]
  AQYC["Present selector in {&quot;A32&quot;,<br/>&quot;Is_Value_For_GDC_Property&quot;}"]
  AQYT["SearchControllerHasInverseAssociationBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance via behavior<br/>Dedicated endpoint acceptance test: no test<br/>Approved behavior/validation separation retained"]
  AQN["association = null after binding"]
  AQNC["Selector omitted; explicit null<br/>→ HTTP 400 naming association"]
  AQNT["SearchControllerHasInverseAssociationInputValidationTests<br/>testMissingSelectorReturnsBadRequestNamingField<br/>✓ explicit · endpoint · 2 cases"]
  ASY["JSON shape is String"]
  ASYC["Selector strings {&quot;A32&quot;,<br/>&quot;Is_Value_For_GDC_Property&quot;}"]
  ASYT["SearchControllerHasInverseAssociationBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance via behavior<br/>Dedicated endpoint acceptance test: no test<br/>Approved behavior/validation separation retained"]
  ASN["JSON shape is object or array"]
  ASNC["association = {}; association = []<br/>Other field valid → HTTP 400<br/>Jackson exception path names association"]
  ASNT["SearchControllerHasInverseAssociationInputValidationTests<br/>testStructuredStringFieldReturnsBadRequestWithBindingError<br/>✓ explicit · endpoint · 2 selector cases per node"]
  ABY["association is nonblank"]
  ABYC["Nonblank selector {&quot;A32&quot;,<br/>&quot;Is_Value_For_GDC_Property&quot;}"]
  ABYT["SearchControllerHasInverseAssociationBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance via behavior<br/>Dedicated endpoint acceptance test: no test<br/>Approved behavior/validation separation retained"]
  ABN["association is blank (nonnull)"]
  ABNC["association = &quot;&quot;; association = &quot; &quot;<br/>→ HTTP 400; must not be blank"]
  ABNT["SearchControllerHasInverseAssociationInputValidationTests<br/>testBlankSelectorReturnsBadRequestWithFieldError<br/>✓ explicit · endpoint · 2 cases"]
  AMY["association ∈ AssociationNames(t) ∪ AssociationCodes(t)"]
  AMYC["Exact catalog selector forms<br/>{&quot;A32&quot;,<br/>&quot;Is_Value_For_GDC_Property&quot;}"]
  AMYTU["HasInverseAssociationSelectorValidationUnitTest<br/>testKnownSelectorPassesUsingItsOwnCatalog<br/>✓ explicit · node unit · code and name per node"]
  AMYTH["SearchControllerHasInverseAssociationBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance via behavior<br/>Dedicated endpoint acceptance test: no test<br/>Approved behavior/validation separation retained"]
  AMN["association ∉ AssociationNames(t) ∪ AssociationCodes(t)<br/>Guard after NotBlank"]
  AMNC["{&quot;__EVS_UNKNOWN_ASSOCIATION__&quot;,<br/>&quot;R105&quot;,<br/>&quot;is_value_for_gdc_property&quot;,<br/>&quot;Is_Value_For_GDC_Propert&quot;,<br/>&quot;s_Value_For_GDC_Property&quot;,<br/>&quot;Is_Value_For_GDC_Propertyx&quot;,<br/>&quot; Is_Value_For_GDC_Property &quot;,<br/>&quot;Is_Value_For_GDC_Property*&quot;}<br/>→ HTTP 400; names field, value, terminology<br/>Lists valid association codes and names in code order<br/>UnknownAssociationException translated by SearchController"]
  AMNT["SearchControllerHasInverseAssociationInputValidationTests<br/>testUnknownSelectorReturnsBadRequestWithFieldError<br/>✓ explicit · endpoint · 8 per node"]
  TP["body.target : String ∪ {null}<br/>Owner: HasRelationship, inherited by all four nodes<br/>Optional; omitted binds null<br/>Any String is in the approved target domain"]
  TSY["JSON target is String"]
  TSYC["Code/full name; empty string; one space; unmatched text"]
  TSYT["SearchControllerHasInverseAssociationBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance via behavior<br/>No new acceptance tests added"]
  TSN["JSON target is object or array"]
  TSNC["target = {}; target = []<br/>Selector stays valid → HTTP 400<br/>Jackson exception path names target"]
  TSNT["SearchControllerHasInverseAssociationInputValidationTests<br/>testStructuredStringFieldReturnsBadRequestWithBindingError<br/>✓ explicit · endpoint · 2 cases"]
  TOY["target omitted or target = null"]
  TOYC["Both states are legal and remain separate<br/>→ accepted without target restriction"]
  TOYT["SearchControllerHasInverseAssociationBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance<br/>4 cases: two selector forms × two states"]
  TON["Target-presence rule violated"]
  TONC["N/A: no required-target restriction<br/>No forbidden omitted/null state"]
  TONT["N/A: no rejection test required for a nonexistent rule"]
  TMY["target is any String; no target-catalog restriction"]
  TMYC["Approved nonmatching target strings<br/>∅ empty by design (user-approved domain)<br/>Values are valid inputs, not candidate 400 errors"]
  TMYT["SearchControllerHasInverseAssociationBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit empty-page behavior; ✓ implicit acceptance<br/>Valid empty results stay in BehaviorTests"]
  TMN["Target membership predicate fails"]
  TMNC["N/A: no target-membership predicate exists"]
  TMNT["N/A: no rejection case is invented"]
  FP["body properties : Object<br/>Owner: Jackson converter + concrete node model<br/>Fields ⊆ {type, own selector, target}"]
  FY["fields ⊆ allowed fields"]
  FYC["Each reviewed body with its own selector<br/>Target may be present, omitted or null"]
  FYT["SearchControllerHasInverseAssociationBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint · allowed body shapes"]
  FN["fields ⊄ allowed fields"]
  FNC["Extra source = &quot;NCI&quot;<br/>→ HTTP 400 naming source"]
  FNT["SearchControllerHasInverseAssociationInputValidationTests<br/>testUnknownFieldReturnsBadRequestNamingField<br/>✓ explicit · endpoint · 1 case"]
  L["Green = expected acceptance; red = expected rejection, not execution.<br/>✓ explicit = direct assertion at stated layer; ✓ implicit = behavior-derived acceptance.<br/>17 rejection invocations; acceptance evidence adds no invocations.<br/>No target-membership rejection is invented for the approved arbitrary strings.<br/>No tests are added by these diagrams."]
  E --> AP
  AP --> AQY
  AQY --> AQYC
  AQYC --> AQYT
  AP --> AQN
  AQN --> AQNC
  AQNC --> AQNT
  AP --> ASY
  ASY --> ASYC
  ASYC --> ASYT
  AP --> ASN
  ASN --> ASNC
  ASNC --> ASNT
  AP --> ABY
  ABY --> ABYC
  ABYC --> ABYT
  AP --> ABN
  ABN --> ABNC
  ABNC --> ABNT
  AP --> AMY
  AMY --> AMYC
  AMYC --> AMYTU
  AMYC --> AMYTH
  AP --> AMN
  AMN --> AMNC
  AMNC --> AMNT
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
  class AQY,AQYC,AQYT,ASY,ASYC,ASYT,ABY,ABYC,ABYT,AMY,AMYC,AMYTU,AMYTH,TSY,TSYC,TSYT,TOY,TOYC,TOYT,TMY,TMYC,TMYT,FY,FYC,FYT happy;
  class AQN,AQNC,AQNT,ASN,ASNC,ASNT,ABN,ABNC,ABNT,AMN,AMNC,AMNT,TSN,TSNC,TSNT,FN,FNC,FNT unhappy;
  AMNUC["R105 ∉ association catalog<br/>Unit metadata arrives A32 then A14<br/>UnknownAssociationException lists both pairs as A14 then A32"]
  AMNUT["HasInverseAssociationSelectorValidationUnitTest<br/>testSelectorFromOtherCatalogThrowsUnknownAssociationException<br/>✓ explicit · node unit · exact complete error message<br/>Verifies all choices and stable code ordering"]
  AMN --> AMNUC
  AMNUC --> AMNUT
  class AMNUC,AMNUT unhappy;
```

### has-inverse-association-behavior-coverage.mmd

[Mermaid source](has-inverse-association-behavior-coverage.mmd)

```mermaid
%% Scoped to PR #562: HasInverseAssociation; reviewed target coverage extension.
%% Skills: elijahsimkin/claude-skills main c1a76c336048c576deb22de4c7c8dcb663956f15
%% Application: dea0d472ddd98548ebc9b039745fa1f40b8f98de; target fixtures extended; validation and JSON unchanged.
%%{init: {'theme':'neutral','flowchart':{'htmlLabels':true,'nodeSpacing':24,'rankSpacing':40},'themeVariables':{'fontSize':'15px'}}}%%
flowchart LR
  classDef happy fill:#E1F5EE,stroke:#0F6E56,color:#085041;
  classDef unhappy fill:#FAECE7,stroke:#993C1D,color:#712B13;
  E["SearchController.search<br/>POST /api/v1/concept/{terminology}/search<br/>HasInverseAssociation · PR #562 · 34 valid-query cases<br/>Complete approved selector × target product"]
  IA["HasInverseAssociation · PR #562<br/>associations selector; inverse relationship list<br/>Inputs: terminology, association, target<br/>Selected product: 1 × 2 × 17 = 34"]
  IAS["Selected association domain<br/>{&quot;A32&quot;,<br/>&quot;Is_Value_For_GDC_Property&quot;}<br/>Both forms cross every target choice"]
  IAM["Exact code/full-name targets<br/>{&quot;C3224&quot;,<br/>&quot;Melanoma&quot;,<br/>&quot;C101132&quot;,<br/>&quot;mTOR1/2 Kinase Inhibitor ME-344&quot;}<br/>8 cases after crossing both selector forms"]
  IAMP["Expected MATCHING_PAGE or MULTIWORD_MATCHING_PAGE<br/>Dependent oracle, not another independent input<br/>Exact total + ordered codes + version; fixed page tuple"]
  IAMT["SearchControllerHasInverseAssociationBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit · endpoint · 8 parameterized cases"]
  IAZ["Valid nonmatching target strings<br/>{&quot;melanoma&quot;,<br/>&quot;Melan&quot;,<br/>&quot;mTOR1/2 Kinase Inhibitor&quot;,<br/>&quot;Kinase Inhibitor ME-344&quot;,<br/>&quot;mTOR1/2 Kinase Inhibitor ME-344x&quot;,<br/>&quot;mTOR1/2 Kinase Inhibitor ME-344*&quot;,<br/>&quot;C101857&quot;,<br/>&quot; Melanoma &quot;,<br/>&quot;__EVS_UNKNOWN_TARGET__&quot;,<br/>&quot;&quot;,<br/>&quot; &quot;}<br/>22 cases after crossing both selector forms"]
  IAZP["Expected EMPTY_PAGE<br/>Dependent oracle, not another independent input<br/>Exact total + ordered codes + version; fixed page tuple"]
  IAZT["SearchControllerHasInverseAssociationBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit · endpoint · 22 parameterized cases"]
  IAO["Optional target states<br/>{omitted, explicit null}<br/>4 cases after crossing both selector forms"]
  IAOP["Expected UNRESTRICTED_PAGE<br/>Dependent oracle, not another independent input<br/>Exact total + ordered codes + version; fixed page tuple"]
  IAOT["SearchControllerHasInverseAssociationBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit · endpoint · 4 parameterized cases"]
  IAX["Same-entry exclusion · target C101857<br/>C99532: A12 → C101857 and A32 → C139651<br/>Correct same-entry result: total 0<br/>Incorrect split-entry result: total 1, C99532<br/>✓ explicit · 2 of 22 nonmatching cases"]
  L["All 34 selected combinations are present; no sampling.<br/>The matching/nonmatching/optional unions partition the target choices.<br/>Omitted and explicit null remain distinct.<br/>Include, paging/defaults and JSON stay separate.<br/>Current verification: all 34 behavior cases pass.<br/>Original OWL reviewed; read-only split/same-entry comparison recorded."]
  E --> IA
  IA --> IAS
  IAS --> IAM
  IAM --> IAMP
  IAMP --> IAMT
  IAS --> IAZ
  IAZ --> IAZP
  IAZP --> IAZT
  IAS --> IAO
  IAO --> IAOP
  IAOP --> IAOT
  IAZT --> IAX
  IAMT --> IAX
  class IAM,IAMP,IAMT,IAZ,IAZP,IAZT,IAO,IAOP,IAOT happy;
```

### has-inverse-association-json-coverage.mmd

Field-wiring cases now run as rows in the shared JsonStringDeserializationTests; values and counts are preserved.

[Mermaid source](has-inverse-association-json-coverage.mmd)

```mermaid
%% Scoped to PR #562: HasInverseAssociation; case domains unchanged.
%% Skills: elijahsimkin/claude-skills main c1a76c336048c576deb22de4c7c8dcb663956f15
%% Application: dea0d472ddd98548ebc9b039745fa1f40b8f98de; approved scope and cases unchanged.
%%{init: {'theme':'neutral','flowchart':{'htmlLabels':true,'nodeSpacing':24,'rankSpacing':40},'themeVariables':{'fontSize':'15px'}}}%%
flowchart LR
  classDef happy fill:#E1F5EE,stroke:#0F6E56,color:#085041;
  classDef unhappy fill:#FAECE7,stroke:#993C1D,color:#712B13;
  E["JacksonConfiguration.objectMapper<br/>HasInverseAssociation JSON deserialization · PR #562<br/>2 cases owned by this PR<br/>Plus 6 shared cases owned by #531, referenced as shared-layer evidence"]
  W["JSON string literal → Java String<br/>Six confirmed literal/value pairs<br/>empty; one space; three spaces; TAB; LF; U+2003"]
  WC["Exact expected value, length and Unicode code points<br/>No trimming or normalization"]
  WT["JsonStringDeserializationTests<br/>testWhitespaceStringPreservesExactValue<br/>✓ explicit · mapper unit · 6 cases<br/>Six shared cases owned by #531; counted once in the 172-case plan."]
  IA["HasInverseAssociation binding through EvsQuery discriminator<br/>association = U+2003; target = U+2003<br/>One field varied in each case"]
  IAC["Concrete HasInverseAssociation class + exact field value"]
  IAT["JsonStringDeserializationTests<br/>testQueryStringFieldPreservesEmSpace<br/>HasInverseAssociation rows<br/>✓ explicit · mapper unit · 2 cases"]
  L["JSON preservation does not imply HTTP acceptance.<br/>Endpoint string products retain empty string and one space only.<br/>Null/omission remain distinct approved endpoint states.<br/>No library resource-default boundaries or new cases are introduced."]
  E --> W
  W --> WC
  WC --> WT
  E --> IA
  IA --> IAC
  IAC --> IAT
  class WC,WT,IAC,IAT happy;
```
