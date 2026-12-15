# Combined HasAssociation provider with fixed expected pages

SearchControllerHasAssociationBehaviorTests owns one parameterized method and a Java provider,
getAssociationCasesWithExpectedPages. Each cross product has four domains: terminology,
association selector, target JSON fields and a singleton fixed expected page. The shared
`testhelpers.ParameterizedCases` helper supplies union to concatenate the products and cross to
generate each combination. Expected answers are literal
Java constants; tests never recalculate them from an endpoint or source-data reader.

## Review stack and counts

- #533 introduces the common suite with 6 absent-target cases (4 NCIt + 2 MedDRA), based on shared infrastructure #547.
- #534 extends that same provider to 12 cases (8 NCIt + 4 MedDRA) by adding matching targets.
- #535 extends the provider to 45 cases (30 NCIt + 15 MedDRA) by adding nonmatching targets.

This branch currently has 45 cases (30 NCIt + 15 MedDRA), grouped by 5 fixed
expected pages. Descendant PRs modify the same provider; they do not add duplicate test classes.
Merge each parent before its child, then retarget to develop-mcp as the stack is merged.

## Final expected-result groups

| Inputs | Cross product | Page (offset, size, total) | Cases |
|---|---|---|---:|
| NCIt absent/matching | ncit × {A14, Neoplasm_Has_Special_Category} × {omitted, null, C9292, solid} | (17, 10, 105), NCIT_PAGE | 8 |
| MedDRA absent | mdr × RQ × {omitted, null} | (34, 10, 3672), MEDDRA_UNRESTRICTED_PAGE | 2 |
| MedDRA matching code | mdr × RQ × 10000647 | (1, 10, 4), MEDDRA_CODE_PAGE | 1 |
| MedDRA matching word | mdr × RQ × acute | (1, 10, 29), MEDDRA_WORD_PAGE | 1 |
| Both nonmatching products | (ncit × 2 selectors × 11 strings) union (mdr × RQ × 11 strings) | (0, 10, 0), EMPTY_PAGE | 33 |

Every expected page includes its literal ordered concept codes. Empty target fields produce an
omitted property; getTargetFields(null) produces explicit JSON null. Other target strings retain
case, padding, empty and whitespace values. The 11 nonmatching categories are whole name,
uppercase, unknown code, prefix, substring, misspelling, synonym-only word/unrelated concept,
padded word, empty string, one space and wildcard literal. See the Java domain lists for values.

## Actual data and access

NCIt 25.12e uses A14 / Neoplasm_Has_Special_Category, from Melanoma C3224 to C9292 / Solid Neoplasm;
C12971 / Breast is the actual excluded witness. MedDRA's available 28_0 sample uses RQ / RQ,
10000096 / Abdominal syndrome acute to 10000647 / Acute abdomen; 20000022 is excluded. The sample
has no melanoma. Source evidence and limitations are recorded in real-data-evidence.md and
../query-expectations/README.md. Original OWL/actual source records were independently reviewed.

Each invocation verifies the actual release, association metadata, source/target witnesses and
genuine access before executing POST HasAssociation with include=minimal and its expected page's
literal offset/size. It compares HTTP 200, exact total, ordered page codes, versions and exclusion.
A changed release or relevant data fails; independently review drift before changing expectations.

Configure ES_HOST / ES_PORT / ES_SCHEME and actual indexed aliases NCIT_TERMINOLOGY /
MEDDRA_TERMINOLOGY. Missing genuine MEDDRA_LICENSE_KEY skips only MedDRA invocations. The actual
operator/CI secret location still needs configuration. Tests reject the UI bypass and check real
restricted metadata/enforcement; request dumps are disabled to protect credentials.

MedDRA remains draft: counts describe the real available sample, not a complete official release.
Provide a correctly indexed/enforced actual release and independently review its fixed answers
against original data before claiming genuine licensed coverage. The old sample has object
associations; nested matching requires an appropriately indexed actual release. Tests do not
repair mappings, seed vocabulary or invent credentials.

## Shared coverage

Shared infrastructure #547 owns requests, actual access/release setup and fixed-page assertions.
Sibling #545 owns include/exclude, bundles and representative highlighting across 16 nodes (528 endpoint
cases plus one registration check). Paging boundary expansion remains separate. #530 rejects
invalid associations (30 NCIt + 29 MedDRA endpoint cases and four binding checks); #532 covers 18
NCIt nested-validation cases. None are multiplied into this behavior provider. The cross/union
operators have four self-contained unit checks. The final planned stack remains 659 checks:
615 runnable NCIt/shared checks plus 44 genuine-licensed endpoint cases pending actual access.
