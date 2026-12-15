# Combined HasAssociation provider with fixed expected pages

The Java provider supplies (terminology, association selector, target fields, fixed expected page).
Each cross product includes a singleton ExpectedPage domain; union joins groups with different
answers. Expectations are literal Java constants, never calculated from endpoint responses.

## Review stack

#552 introduces six omitted/null-target cases; #553 adds six matching-target cases (12 cumulative);
#554 adds 33 nonmatching-target cases (45 cumulative). These extend one suite rather than duplicate it.
This branch has 6 cases (4 NCIt + 2 MedDRA), grouped by two pages. Mathematical products and domains are also
commented immediately above the parameterized test.

## Final expected-result groups

| Input product (each also × its singleton page) | Page (offset, size, total) | Cases |
|---|---|---:|
| NCIt × {A32, Is_Value_For_GDC_Property} × {omitted, null} | NCIT_UNRESTRICTED_PAGE (6334, 10, 10260) | 4 |
| NCIt × same two selectors × {C178243} | NCIT_CODE_PAGE (10, 10, 52) | 2 |
| NCIt × same two selectors × {family} | NCIT_WORD_PAGE (10, 10, 57) | 2 |
| MedDRA × {RQ} × {omitted, null} | MEDDRA_UNRESTRICTED_PAGE (34, 10, 3672) | 2 |
| MedDRA × {RQ} × {10000647} | MEDDRA_CODE_PAGE (1, 10, 4) | 1 |
| MedDRA × {RQ} × {acute} | MEDDRA_WORD_PAGE (1, 10, 29) | 1 |
| (NCIt × 2 selectors × 11 nonmatches) ∪ (MedDRA × RQ × 11 nonmatches) | EMPTY_PAGE (0, 10, 0) | 33 |

NCIt's three groups have different totals and ordered pages, so ignoring the target cannot pass
the matching-target cases. Melanoma C3224 is explicitly present in all three fixed NCIt pages.
Targets are literal exact codes or analyzed name words; the whole preferred name is a nonmatch.
The 11 NCIt nonmatch strings are defined explicitly beside the provider, including unrelated
actual concept C9292 / Solid Neoplasm. Strings retain case, padding, empty and whitespace values.

## Independently reviewed real data

NCIt 25.12e: A32 / Is_Value_For_GDC_Property links Melanoma C3224 to C178243 /
Family Cancer History Relative Primary Diagnosis Question (among other A32 targets).
The original official OWL contains 10,260 distinct A32 source concepts, 52 targeting C178243 and
57 targeting a name containing family. All 10,260 stored source-edge sets independently agree
with the OWL. Literal page codes are beside the tests; detailed provenance is in real-data-evidence.md.
Standalone validation PR #550 retains its independently verified A14 inputs; it does not assert these pages.

MedDRA's reviewed actual 28_0 sample and its pages remain unchanged. Genuine MEDDRA_LICENSE_KEY
configuration and a usable licensed dataset remain pending. The available sample is not a full
distribution and its old object association mapping cannot execute this nested relationship query.
Tests do not repair data or mappings, invent credentials, or refresh expected results automatically.

Requests go directly to the reviewed versioned terminology. The endpoint validates and authorizes;
there are no test-side metadata, witness or license prechecks. Missing genuine credentials skip
licensed cases. This is provenance review, not runtime fixture preparation.

## Focused-node scope

Shared infrastructure #549 owns direct requests and fixed response assertions. #550 covers
standalone HasAssociation validation (29 NCIt + 28 MedDRA endpoint cases and four binding checks).
The cross/union operators have four self-contained unit checks. Container-node composition and
shared multi-node include/highlight coverage are deferred; neither is part of these PRs.
