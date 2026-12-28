# HasAssociation test coverage

PR #550; initial diagram code/test source revision `7c58d80f5913895c1dbf319d7f85d557593de712`. Skills were freshly checked at `elijahsimkin/claude-skills` main `c1a76c336048c576deb22de4c7c8dcb663956f15` (contract-coverage-map and behavior-matrix, including its interaction-analysis recipe). Same-revision domain discovery evidence was reused; no new tests, test domains, fixtures, implementation or dependencies are introduced by this documentation.

This PR owns **17 rejected endpoint + 30 valid behavior + 2 JSON cases = 49** of the four-node 172-case plan. The six shared whitespace cases are owned and counted by #531, rather than duplicated here. Selector validation unit checks are outside that plan.

## Scope and conventions

Requests use the explicit singleton `{"ncit_25.12e"}`. Both selector forms occur in every behavior product, including nonmatching and omitted/null-target groups. The application selector domain is the searched terminology's exact association names/codes; NotBlank applies before node metadata validation. Target strings are valid even if no concept matches; omission binds null and both states remain separate test choices. Valid inputs remain in BehaviorTests; rejected requests remain in InputValidationTests; JSON preservation remains at the mapper layer.

Green/red in the contract map mean expected acceptance/rejection. Coverage labels remain independent: `✓ explicit` is a direct assertion at the stated layer, `✓ implicit` denotes endpoint acceptance inferred from a behavior test. Explicit unit acceptance of selector code/name does not become a separate endpoint acceptance test. The diagram records that distinction without adding duplicate tests.

Include projections belong to independent draft #563. Paging/default behavior remains in existing shared endpoint suites. Their cross-products with node inputs are omitted under the user's explicitly approved scope; global independence of paging/backend resource effects is not claimed. ExpectedPage is dependent oracle data, not another independent product factor.

## Same-entry exclusion: corrected finding

Covered by the existing zero-result tuple A32 × C9292 for both selector forms. Bile Duct Carcinoma (C27814) has A32 → C178243 and A14 → C9292, but no A32 → C9292. There are 68 such split-entry candidates; the asserted total zero detects them.

These findings came from read-only enumeration of the original NCIt 25.12e inferred OWL, SHA-256 `3dd1276a319111f2585461ff0e3768d6ef09bc1bc1af91803e426e9eb4ae5120`. Incoming lists were interpreted as reversed forward relationships. No mutation tests were executed. They are fixture-backed discrimination findings, not a claim of completeness against every possible query defect.

## Unknown-association error details

This section and the validation diagram describe the current error-list change, superseding the initial snapshot for this message contract.

UnknownAssociationException now lists every available association as `code (name)`, in the same code order used by the role error. The node passes its already-fetched metadata map; no extra request is needed. The existing wrong-catalog unit case supplies A32 then A14 and asserts the exact message containing A14 then A32, verifying both entries and ordering. All eight unknown-selector endpoint cases now also assert the association-list suffix and a known code/name pair. Blank/null errors remain bean-validation failures. No test domains or invocation counts changed. Current verification: all 20 focused cases for this PR pass (17 rejected requests and three selector unit cases); compilation and Spotless pass. Both PRs together have 40 passing focused cases.

## Verification and limits

The preceding four-node run had 164 passed, 8 failed, 0 skipped across 172 cases. All 68 rejected requests and 14 JSON cases passed. Each node has two existing full-name behavior failures against the unchanged local index, which lacks the keyword fields assumed after the production remap. The latest exception-ownership update passed 47 focused checks. The include PR independently passed its four cases. This documentation update does not rerun application tests or modify data.

The result oracle checks the exact declared total and ordered page for NCIt 25.12e, not every page. Source/provenance and expected code lists are recorded in [relationship-ncit.md](../src/test/resources/query-expectations/relationship-ncit.md). Schema/parser defaults, licensed fixtures and composites are outside these node diagrams.

## Rejected requests: exact evidence

Source: [SearchControllerHasAssociationInputValidationTests.java](../src/test/java/gov/nih/nci/evs/api/controller/SearchControllerHasAssociationInputValidationTests.java). Terminology is the explicit singleton `{"ncit_25.12e"}`.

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

Unit-layer acceptance: `HasAssociationSelectorValidationUnitTest.testKnownSelectorPassesUsingItsOwnCatalog`, separately parameterized with `"A32"`, `"Is_Value_For_GDC_Property"`. Verifies the node retrieves its own catalog. `testSelectorFromOtherCatalogThrowsUnknownAssociationException` verifies wrong-catalog rejection. These are direct node/service-mock checks, not endpoint acceptance tests.

## Complete approved behavior product

Every row below uses `SearchControllerHasAssociationBehaviorTests.testValidInputsReturnReviewedExpectedPage`. Selector is outermost and target varies fastest in document order; these row numbers are not provider/JUnit display indices.

| Row | Terminology | Selector | Target state / value | Expected page | Existing test method |
|---:|---|---|---|---|---|
| 1 | `ncit_25.12e` | `A32` | `"C178243"` | `MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 2 | `ncit_25.12e` | `A32` | `"Family Cancer History Relative Primary Diagnosis Question"` | `MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 3 | `ncit_25.12e` | `A32` | `"family"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 4 | `ncit_25.12e` | `A32` | `"family cancer history relative primary diagnosis question"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 5 | `ncit_25.12e` | `A32` | `"Family Cancer History Relative Primary Diagnosis"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 6 | `ncit_25.12e` | `A32` | `"Cancer History Relative Primary Diagnosis Question"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 7 | `ncit_25.12e` | `A32` | `"Family Cancer History Relative Primary Diagnosis Questionx"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 8 | `ncit_25.12e` | `A32` | `" Family Cancer History Relative Primary Diagnosis Question "` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 9 | `ncit_25.12e` | `A32` | `"Family Cancer History Relative Primary Diagnosis Question*"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 10 | `ncit_25.12e` | `A32` | `"C9292"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 11 | `ncit_25.12e` | `A32` | `"__EVS_UNKNOWN_TARGET__"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 12 | `ncit_25.12e` | `A32` | `""` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 13 | `ncit_25.12e` | `A32` | `" "` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 14 | `ncit_25.12e` | `A32` | `omitted field` | `UNRESTRICTED_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 15 | `ncit_25.12e` | `A32` | `explicit null` | `UNRESTRICTED_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 16 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `"C178243"` | `MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 17 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `"Family Cancer History Relative Primary Diagnosis Question"` | `MATCHING_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 18 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `"family"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 19 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `"family cancer history relative primary diagnosis question"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 20 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `"Family Cancer History Relative Primary Diagnosis"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 21 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `"Cancer History Relative Primary Diagnosis Question"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 22 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `"Family Cancer History Relative Primary Diagnosis Questionx"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 23 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `" Family Cancer History Relative Primary Diagnosis Question "` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 24 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `"Family Cancer History Relative Primary Diagnosis Question*"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 25 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `"C9292"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 26 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `"__EVS_UNKNOWN_TARGET__"` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 27 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `""` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 28 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `" "` | `EMPTY_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 29 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `omitted field` | `UNRESTRICTED_PAGE` | `testValidInputsReturnReviewedExpectedPage` |
| 30 | `ncit_25.12e` | `Is_Value_For_GDC_Property` | `explicit null` | `UNRESTRICTED_PAGE` | `testValidInputsReturnReviewedExpectedPage` |

## Code and test sources

- [Node implementation](../src/main/java/gov/nih/nci/evs/api/query/HasAssociation.java)
- [Rejected-request tests](../src/test/java/gov/nih/nci/evs/api/controller/SearchControllerHasAssociationInputValidationTests.java)
- [Behavior tests](../src/test/java/gov/nih/nci/evs/api/controller/SearchControllerHasAssociationBehaviorTests.java)
- [JSON field-binding tests](../src/test/java/gov/nih/nci/evs/api/query/JsonStringDeserializationTests.java)
- [Selector validation units](../src/test/java/gov/nih/nci/evs/api/query/HasAssociationSelectorValidationUnitTest.java)

## Diagrams

### has-association-input-validation-coverage.mmd

[Mermaid source](has-association-input-validation-coverage.mmd)

```mermaid
%% Scoped to PR #550: HasAssociation; no tests or domains changed.
%% Skills: elijahsimkin/claude-skills main c1a76c336048c576deb22de4c7c8dcb663956f15
%% Original application snapshot: dea0d472ddd98548ebc9b039745fa1f40b8f98de.
%% Error-list contract and assertions refreshed in this PR; approved domains and counts unchanged.
%%{init: {'theme':'neutral','flowchart':{'htmlLabels':true,'nodeSpacing':24,'rankSpacing':40},'themeVariables':{'fontSize':'15px'}}}%%
flowchart LR
  classDef happy fill:#E1F5EE,stroke:#0F6E56,color:#085041;
  classDef unhappy fill:#FAECE7,stroke:#993C1D,color:#712B13;
  E["SearchController.search<br/>POST /api/v1/concept/{terminology}/search<br/>HasAssociation · PR #550<br/>17 rejected requests; NCIt 25.12e<br/>Shared endpoint limits and licensed terminology tests remain separate"]
  AP["body.association : String<br/>HasAssociation<br/>association ∈ AssociationNames(t) ∪ AssociationCodes(t)<br/>Required; omitted binds null; exact catalog membership<br/>Owners: getter constraints, node validate, Jackson converter"]
  AQY["association ≠ null"]
  AQYC["Present selector in {&quot;A32&quot;,<br/>&quot;Is_Value_For_GDC_Property&quot;}"]
  AQYT["SearchControllerHasAssociationBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance via behavior<br/>Dedicated endpoint acceptance test: no test<br/>Approved behavior/validation separation retained"]
  AQN["association = null after binding"]
  AQNC["Selector omitted; explicit null<br/>→ HTTP 400 naming association"]
  AQNT["SearchControllerHasAssociationInputValidationTests<br/>testMissingSelectorReturnsBadRequestNamingField<br/>✓ explicit · endpoint · 2 cases"]
  ASY["JSON shape is String"]
  ASYC["Selector strings {&quot;A32&quot;,<br/>&quot;Is_Value_For_GDC_Property&quot;}"]
  ASYT["SearchControllerHasAssociationBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance via behavior<br/>Dedicated endpoint acceptance test: no test<br/>Approved behavior/validation separation retained"]
  ASN["JSON shape is object or array"]
  ASNC["association = {}; association = []<br/>Other field valid → HTTP 400<br/>Jackson exception path names association"]
  ASNT["SearchControllerHasAssociationInputValidationTests<br/>testStructuredStringFieldReturnsBadRequestWithBindingError<br/>✓ explicit · endpoint · 2 selector cases per node"]
  ABY["association is nonblank"]
  ABYC["Nonblank selector {&quot;A32&quot;,<br/>&quot;Is_Value_For_GDC_Property&quot;}"]
  ABYT["SearchControllerHasAssociationBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance via behavior<br/>Dedicated endpoint acceptance test: no test<br/>Approved behavior/validation separation retained"]
  ABN["association is blank (nonnull)"]
  ABNC["association = &quot;&quot;; association = &quot; &quot;<br/>→ HTTP 400; must not be blank"]
  ABNT["SearchControllerHasAssociationInputValidationTests<br/>testBlankSelectorReturnsBadRequestWithFieldError<br/>✓ explicit · endpoint · 2 cases"]
  AMY["association ∈ AssociationNames(t) ∪ AssociationCodes(t)"]
  AMYC["Exact catalog selector forms<br/>{&quot;A32&quot;,<br/>&quot;Is_Value_For_GDC_Property&quot;}"]
  AMYTU["HasAssociationSelectorValidationUnitTest<br/>testKnownSelectorPassesUsingItsOwnCatalog<br/>✓ explicit · node unit · code and name per node"]
  AMYTH["SearchControllerHasAssociationBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance via behavior<br/>Dedicated endpoint acceptance test: no test<br/>Approved behavior/validation separation retained"]
  AMN["association ∉ AssociationNames(t) ∪ AssociationCodes(t)<br/>Guard after NotBlank"]
  AMNC["{&quot;__EVS_UNKNOWN_ASSOCIATION__&quot;,<br/>&quot;R105&quot;,<br/>&quot;is_value_for_gdc_property&quot;,<br/>&quot;Is_Value_For_GDC_Propert&quot;,<br/>&quot;s_Value_For_GDC_Property&quot;,<br/>&quot;Is_Value_For_GDC_Propertyx&quot;,<br/>&quot; Is_Value_For_GDC_Property &quot;,<br/>&quot;Is_Value_For_GDC_Property*&quot;}<br/>→ HTTP 400; names field, value, terminology<br/>Lists valid association codes and names in code order<br/>UnknownAssociationException translated by SearchController"]
  AMNT["SearchControllerHasAssociationInputValidationTests<br/>testUnknownSelectorReturnsBadRequestWithFieldError<br/>✓ explicit · endpoint · 8 per node"]
  TP["body.target : String ∪ {null}<br/>Owner: HasRelationship, inherited by all four nodes<br/>Optional; omitted binds null<br/>Any String is in the approved target domain"]
  TSY["JSON target is String"]
  TSYC["Code/full name; empty string; one space; unmatched text"]
  TSYT["SearchControllerHasAssociationBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance via behavior<br/>No new acceptance tests added"]
  TSN["JSON target is object or array"]
  TSNC["target = {}; target = []<br/>Selector stays valid → HTTP 400<br/>Jackson exception path names target"]
  TSNT["SearchControllerHasAssociationInputValidationTests<br/>testStructuredStringFieldReturnsBadRequestWithBindingError<br/>✓ explicit · endpoint · 2 cases"]
  TOY["target omitted or target = null"]
  TOYC["Both states are legal and remain separate<br/>→ accepted without target restriction"]
  TOYT["SearchControllerHasAssociationBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint acceptance<br/>4 cases: two selector forms × two states"]
  TON["Target-presence rule violated"]
  TONC["N/A: no required-target restriction<br/>No forbidden omitted/null state"]
  TONT["N/A: no rejection test required for a nonexistent rule"]
  TMY["target is any String; no target-catalog restriction"]
  TMYC["Approved nonmatching target strings<br/>∅ empty by design (user-approved domain)<br/>Values are valid inputs, not candidate 400 errors"]
  TMYT["SearchControllerHasAssociationBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit empty-page behavior; ✓ implicit acceptance<br/>Valid empty results stay in BehaviorTests"]
  TMN["Target membership predicate fails"]
  TMNC["N/A: no target-membership predicate exists"]
  TMNT["N/A: no rejection case is invented"]
  FP["body properties : Object<br/>Owner: Jackson converter + concrete node model<br/>Fields ⊆ {type, own selector, target}"]
  FY["fields ⊆ allowed fields"]
  FYC["Each reviewed body with its own selector<br/>Target may be present, omitted or null"]
  FYT["SearchControllerHasAssociationBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ implicit · endpoint · allowed body shapes"]
  FN["fields ⊄ allowed fields"]
  FNC["Extra source = &quot;NCI&quot;<br/>→ HTTP 400 naming source"]
  FNT["SearchControllerHasAssociationInputValidationTests<br/>testUnknownFieldReturnsBadRequestNamingField<br/>✓ explicit · endpoint · 1 case"]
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
  AMNUT["HasAssociationSelectorValidationUnitTest<br/>testSelectorFromOtherCatalogThrowsUnknownAssociationException<br/>✓ explicit · node unit · exact complete error message<br/>Verifies all choices and stable code ordering"]
  AMN --> AMNUC
  AMNUC --> AMNUT
  class AMNUC,AMNUT unhappy;
```

### has-association-behavior-coverage.mmd

[Mermaid source](has-association-behavior-coverage.mmd)

```mermaid
%% Scoped to PR #550: HasAssociation; no tests or domains changed.
%% Skills: elijahsimkin/claude-skills main c1a76c336048c576deb22de4c7c8dcb663956f15
%% Application: dea0d472ddd98548ebc9b039745fa1f40b8f98de; approved scope and cases unchanged.
%%{init: {'theme':'neutral','flowchart':{'htmlLabels':true,'nodeSpacing':24,'rankSpacing':40},'themeVariables':{'fontSize':'15px'}}}%%
flowchart LR
  classDef happy fill:#E1F5EE,stroke:#0F6E56,color:#085041;
  classDef unhappy fill:#FAECE7,stroke:#993C1D,color:#712B13;
  E["SearchController.search<br/>POST /api/v1/concept/{terminology}/search<br/>HasAssociation · PR #550 · 30 valid-query cases<br/>Complete approved selector × target product"]
  HA["HasAssociation · PR #550<br/>associations selector; forward relationship list<br/>Inputs: terminology, association, target<br/>Selected product: 1 × 2 × 15 = 30"]
  HAS["Selected association domain<br/>{&quot;A32&quot;,<br/>&quot;Is_Value_For_GDC_Property&quot;}<br/>Both forms cross every target choice"]
  HAM["Exact code/full-name targets<br/>{&quot;C178243&quot;,<br/>&quot;Family Cancer History Relative Primary Diagnosis Question&quot;}<br/>4 cases after crossing both selector forms"]
  HAMP["Expected MATCHING_PAGE<br/>Dependent oracle, not another independent input<br/>Exact total + ordered codes + version; fixed page tuple"]
  HAMT["SearchControllerHasAssociationBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit · endpoint · 4 parameterized cases"]
  HAZ["Valid nonmatching target strings<br/>{&quot;family&quot;,<br/>&quot;family cancer history relative primary diagnosis question&quot;,<br/>&quot;Family Cancer History Relative Primary Diagnosis&quot;,<br/>&quot;Cancer History Relative Primary Diagnosis Question&quot;,<br/>&quot;Family Cancer History Relative Primary Diagnosis Questionx&quot;,<br/>&quot; Family Cancer History Relative Primary Diagnosis Question &quot;,<br/>&quot;Family Cancer History Relative Primary Diagnosis Question*&quot;,<br/>&quot;C9292&quot;,<br/>&quot;__EVS_UNKNOWN_TARGET__&quot;,<br/>&quot;&quot;,<br/>&quot; &quot;}<br/>22 cases after crossing both selector forms"]
  HAZP["Expected EMPTY_PAGE<br/>Dependent oracle, not another independent input<br/>Exact total + ordered codes + version; fixed page tuple"]
  HAZT["SearchControllerHasAssociationBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit · endpoint · 22 parameterized cases"]
  HAO["Optional target states<br/>{omitted, explicit null}<br/>4 cases after crossing both selector forms"]
  HAOP["Expected UNRESTRICTED_PAGE<br/>Dependent oracle, not another independent input<br/>Exact total + ordered codes + version; fixed page tuple"]
  HAOT["SearchControllerHasAssociationBehaviorTests<br/>testValidInputsReturnReviewedExpectedPage<br/>✓ explicit · endpoint · 4 parameterized cases"]
  HAX["Same-entry exclusion: covered by existing empty-result cases<br/>A32 × C9292 asserts total zero<br/>C27814: A32 → C178243; A14 → C9292<br/>No A32 → C9292 anywhere in the reviewed source<br/>68 concepts would become false matches across entries"]
  L["All 30 selected combinations are present; no sampling.<br/>The matching/nonmatching/optional unions partition the target choices.<br/>Omitted and explicit null remain distinct.<br/>Include, paging/defaults and JSON stay separate.<br/>Prior execution: 28 passed; 2 full-name cases failed locally.<br/>Same-entry findings are source-backed; no mutation tests were executed."]
  E --> HA
  HA --> HAS
  HAS --> HAM
  HAM --> HAMP
  HAMP --> HAMT
  HAS --> HAZ
  HAZ --> HAZP
  HAZP --> HAZT
  HAS --> HAO
  HAO --> HAOP
  HAOP --> HAOT
  HAZT --> HAX
  class HAM,HAMP,HAMT,HAZ,HAZP,HAZT,HAO,HAOP,HAOT,HAX happy;
```

### has-association-json-coverage.mmd

Field-wiring cases now run as rows in the shared JsonStringDeserializationTests; values and counts are preserved.

[Mermaid source](has-association-json-coverage.mmd)

```mermaid
%% Scoped to PR #550: HasAssociation; case domains unchanged.
%% Skills: elijahsimkin/claude-skills main c1a76c336048c576deb22de4c7c8dcb663956f15
%% Application: dea0d472ddd98548ebc9b039745fa1f40b8f98de; approved scope and cases unchanged.
%%{init: {'theme':'neutral','flowchart':{'htmlLabels':true,'nodeSpacing':24,'rankSpacing':40},'themeVariables':{'fontSize':'15px'}}}%%
flowchart LR
  classDef happy fill:#E1F5EE,stroke:#0F6E56,color:#085041;
  classDef unhappy fill:#FAECE7,stroke:#993C1D,color:#712B13;
  E["JacksonConfiguration.objectMapper<br/>HasAssociation JSON deserialization · PR #550<br/>2 cases owned by this PR<br/>Plus 6 shared cases owned by #531, referenced as shared-layer evidence"]
  W["JSON string literal → Java String<br/>Six confirmed literal/value pairs<br/>empty; one space; three spaces; TAB; LF; U+2003"]
  WC["Exact expected value, length and Unicode code points<br/>No trimming or normalization"]
  WT["JsonStringDeserializationTests<br/>testWhitespaceStringPreservesExactValue<br/>✓ explicit · mapper unit · 6 cases<br/>Six shared cases owned by #531; counted once in the 172-case plan."]
  HA["HasAssociation binding through EvsQuery discriminator<br/>association = U+2003; target = U+2003<br/>One field varied in each case"]
  HAC["Concrete HasAssociation class + exact field value"]
  HAT["JsonStringDeserializationTests<br/>testQueryStringFieldPreservesEmSpace<br/>HasAssociation rows<br/>✓ explicit · mapper unit · 2 cases"]
  L["JSON preservation does not imply HTTP acceptance.<br/>Endpoint string products retain empty string and one space only.<br/>Null/omission remain distinct approved endpoint states.<br/>No library resource-default boundaries or new cases are introduced."]
  E --> W
  W --> WC
  WC --> WT
  E --> HA
  HA --> HAC
  HAC --> HAT
  class WC,WT,HAC,HAT happy;
```
