# HasAssociation exact target names and fixed expected pages

The provider supplies (terminology, association selector, target fields, fixed expected page).
Each code and its full preferred name share one singleton page domain; no expected answer is
calculated from source data or the endpoint during a test. Queries are standalone HasAssociation.

## Stack and counts

#552 provides six omitted/null-target cases. #553 adds six matching cases, using full preferred
names alongside codes (12 cumulative). #554 adds 33 nonmatching cases (45 cumulative).
This branch has 45 cases (30 NCIt + 15 MedDRA) grouped by 5 fixed pages.

## Positive products

| Product, each also × its singleton fixed page | Offset / size / total | Cases |
|---|---|---:|
| NCIt × {A32, Is_Value_For_GDC_Property} × {omitted, null} × {NCIT_UNRESTRICTED_PAGE} | 6334 / 10 / 10260 | 4 |
| NCIt × same selectors × {C178243, Family Cancer History Relative Primary Diagnosis Question} × {NCIT_TARGET_PAGE} | 10 / 10 / 52 | 4 |
| MedDRA × {RQ} × {omitted, null} × {MEDDRA_UNRESTRICTED_PAGE} | 34 / 10 / 3672 | 2 |
| MedDRA × {RQ} × {10000647, Acute abdomen} × {MEDDRA_TARGET_PAGE} | 1 / 10 / 4 | 2 |

Each code/full-name pair shares the exact total and ordered page. NCIt pages explicitly contain
Melanoma C3224. Full names are whole, case-sensitive values; name words family / acute do not
identify these targets. In #554 they are nonmatching inputs, alongside case/prefix/substring,
extra-character, padding, unrelated actual code, empty/blank and wildcard controls.

## Nonmatching products in #554

(NCIt × two selectors × 11 target literals × {EMPTY_PAGE}) union
(MedDRA × RQ × 11 target literals × {EMPTY_PAGE}) = 33 cases. EMPTY_PAGE is (0, 10, 0, []).
Full preferred names are removed from the empty-page group; full-name variants and partial words
are explicit negative controls. Domains and math are commented above the parameterized test.

## Shared matching dependency

Shared relationship fix #556 supplies the exact-name query in HasRelationship and the common
Relationship mapping for all four relationship nodes. HasAssociation inherits that query; this
behavior PR has no override, custom association mapping or production-code changes.

Existing indexes need the one-time four-list mapping update and backfill documented in root
OPENSEARCH.md. Endpoint tests do not migrate indexes or perform metadata/license prechecks.
#556 owns the common mapping; #557 and the incremental inverse-node PRs own the other three nodes' regression tests. This PR adds only the matching
association cases and their reviewed evidence; #554 adds the nonmatching cases.

## Real data and licensed limitation

The original NCIt 25.12e OWL independently supplies the fixed association inputs and pages. See
real-data-evidence.md. A14 remains a valid fixture in the separate validation PR #550; these
behavior products use melanoma's A32 relationship and C178243 target.

The available MedDRA 28_0 sample independently has identical four-source sets for code 10000647
and full name Acute abdomen. Its fixed page is sample-specific. Genuine MEDDRA_LICENSE_KEY,
the operator/CI secret location, and correctly nested/indexed actual licensed data remain pending.
The old object-mapped sample is not silently repaired and no genuine licensed endpoint execution
is claimed. No fake credentials, UI bypass, synthetic terminology or automatic expected-answer refresh.

Shared request infrastructure is #549; cross/union helpers are #548. #550 is the independent
standalone input-validation sibling. #551 and #555 remain closed/deferred. Merge #552, #556, #557, the two incremental inverse-node PRs, #553, then #554 after their shared infrastructure parents,
ultimately into develop-mcp; #552 remains unchanged and ready for review.

The association mapping is added as one value to the existing shared mapping test here.
HasAssociation endpoint cases are not repeated in the shared relationship suite.
