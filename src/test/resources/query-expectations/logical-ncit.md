# Reviewed NCIt logical-node fixtures

The behavior suite searches NCIt **25.12e**. Independent fixture source:
`ThesaurusInferred_monthly.owl`, version 25.12e, SHA-256
`3dd1276a319111f2585461ff0e3768d6ef09bc1bc1af91803e426e9eb4ae5120`.
Original class names, synonyms, definitions, A8/A32 annotations, R105 restrictions, and hierarchy
edges were inspected before running the matrix. This document is evidence; runtime tests do not
read the OWL, fetch leaf-query results to calculate expectations, or prepare vocabulary/indexes.

## Fixed universe

Every matching assertion scopes the actual request to these 13 concept codes and requests a page
large enough to hold all 13. Expectations are complete **within this universe**, not global NCIt
counts or paginated samples. Concepts outside both operands remain in scope for complement tests.

| Code | Original preferred name |
| --- | --- |
| C105701 | Detection Limit |
| C12470 | Skin |
| C12851 | Female Breast |
| C12971 | Breast |
| C1909 | Pharmacologic Substance |
| C3224 | Melanoma |
| C33048 | Male Breast |
| C36873 | Melanoma Cell |
| C3744 | Breast Fibroadenoma |
| C47855 | Left Breast |
| C47856 | Right Breast |
| C4872 | Breast Carcinoma |
| C49409 | RECQL4 wt Allele |

## Literal leaf expectations and cyclic order

These sets are literal fixture data beside the Java queries. The cyclic order below is intentional:
And and Or combine row 1 with 2, 2 with 3, and so on, ending with 14 with 1. Every fixture occurs
once in each binary position and once beneath Not.

| Row | Java node | Complete expected codes within the universe |
| ---: | --- | --- |
| 1 | `HasAncestor("C13018")` | C12470, C12851, C12971, C33048, C47855, C47856 |
| 2 | `HasAssociation("A8", "C61410")` | C105701, C12470, C12971, C1909, C3224, C3744 |
| 3 | `StartsWith("breast")` | C12851, C12971, C3744, C4872 |
| 4 | `Contains("breast")` | C12851, C12971, C33048, C3744, C47855, C47856, C4872 |
| 5 | `Fuzzy("melanom")` | C3224, C36873 |
| 6 | `HasProperty("P211", "DNA repair")` | C49409 |
| 7 | `HasSynonym("Breast")` | C12971 |
| 8 | `InSubset("C81224")` | C105701 |
| 9 | `HasRole("R105", "C36873")` | C3224 |
| 10 | `HasInverseRole("R105", "C3224")` | C36873 |
| 11 | `HasInverseAssociation("A32", "C101132")` | C1909 |
| 12 | `HasDescendant("C12851", 1)` | C12851, C12971 |
| 13 | `Exact("C12971")` | C12971 |
| 14 | `Exact("__EVS_UNKNOWN_CONCEPT__")` | empty |

Source details that distinguish the fixtures:

- Organ (C13018) is a direct parent of Skin and Breast. Female, Male, Left, and Right Breast have
  Breast as a direct parent. The one-level HasDescendant fixture includes Female Breast itself and
  Breast, while Organ is two levels above it and outside the universe.
- The six row-2 concepts have direct A8 annotations to C61410. Female/Male/Left/Right Breast,
  Breast Carcinoma, Melanoma Cell, and RECQL4 wt Allele do not. Membership in another CDISC subset
  does not imply a direct C61410 annotation. Detection Limit also has A8 to C81224.
- Female Breast has the synonym `Breast, Female`, explaining its prefix match. Male, Left, and
  Right Breast contain the word but have no synonym beginning with it. Only Breast has a complete
  normalized synonym equal to `breast`. Breast Fibroadenoma and Breast Carcinoma also match the
  prefix. No other scoped name, synonym, or definition adds a breast match.
- `melanom` is one edit from the scoped names/synonyms `Melanoma` and `Melanoma Cell`; no other
  scoped search text contributes a match. This is a fixed matching fixture, not an exhaustive
  fuzzy-search specification.
- RECQL4 wt Allele has a P211 value `DNA repair`; no other scoped concept does.
- Melanoma has R105 to Melanoma Cell. Its other R105 targets C12917, C12922 and C36862 are outside
  this universe. No other scoped source has R105 to C36873.
- Original source C101132 has precisely one A32 target, C1909, independently establishing the
  inverse-association fixture without running its query.
- The nonmatching Exact literal is absent from the scoped concept codes and search names.

## Deriving compound expectations

The user-approved oracle combines the fixed leaf sets with standard Java collection operations:
And starts from a copy of the universe and applies `retainAll`; Or starts empty and applies
`addAll`; Not copies the universe and applies `removeAll`. Composite sets are copied before reuse,
so no test can alter a leaf fixture. No production query builder or actual query result contributes
expected membership data. Empty And therefore expects the whole universe; empty Or expects none.

## All three-predicate truth assignments

The focused laws use H = HasAncestor(C13018), A = HasAssociation(A8,C61410), and
S = StartsWith(breast). Their independently reviewed leaf sets contain every truth assignment:

| H | A | S | Witnesses |
| --- | --- | --- | --- |
| true | true | true | C12971 |
| true | true | false | C12470 |
| true | false | true | C12851 |
| true | false | false | C33048, C47855, C47856 |
| false | true | true | C3744 |
| false | true | false | C105701, C1909, C3224 |
| false | false | true | C4872 |
| false | false | false | C36873, C49409 |

## Case accounting

- `{And, Or}` x 14 selected ordered pairs: **28** cases.
- `Not` x 14 leaf fixtures: **14** cases.
- Empty/singleton/duplicate children: **8** cases.
- Both sides of De Morgan: **4** cases.
- Left/right/flat associativity: **6** cases.
- Both sides of distributivity: **4** cases.
- Absorption, double negation, complements: **5** cases.
- Identity/annihilation: **4** cases.
- Mixed Role/Association/Ancestor nesting: **1** case.
- Negation scoring with real OpenSearch, scoped by a score-neutral filter: **2** cases.

Behavior total: **42 matrix + 34 focused = 76**. Rejected requests (23) and logical binding cases
in the shared deserialization suite (37) remain separate: **136 logical-node cases** overall.

Scoring compares the retained prefix-match scores with their unnegated baseline and separately
checks that negation scores zero. Membership expectations remain fixed-source/set-derived data;
score comparisons do not substitute for them. Existing relationship mappings/backfill and loaded
NCIt 25.12e indexes are prerequisites managed outside these tests.
