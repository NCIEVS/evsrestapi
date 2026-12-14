# HasAssociation matching fixtures

The twelve `SearchControllerHasAssociation*Association*Tests` groups implement 330 matching
cases (165 per licensing context), separate from shared paging/highlighting/validation tests.
Each group has one parameterized method; its display names identify the exact selector forms.

## Scope and independent oracle

These are controlled **synthetic index records**, not real NCIt or MedDRA vocabulary claims.
Tests exercise real MVC binding, `SearchController`, `HasAssociation` query construction,
`OpenSearchServiceImpl`, and OpenSearch nested matching. Only discovery of the owned terminology
metadata and the unrelated role catalog is stubbed. Neither query execution nor license validation
is mocked. Licensed cases retain the real MedDRA license validator and page-size restrictions.

`matching-concepts.json` deliberately distinguishes direct, self, indirect, split-entry,
duplicate-entry, wrong-relationship-list, absent/null/empty-list and unrelated-text cases:

| Codes | Data | Expected behavior |
|---|---|---|
| I | A_TEST -> P01 | Match without target; do not follow transitively to T_TEST |
| P01 | A_TEST -> T_TEST | Match both forms |
| P02 | A_TEST -> U | Match without target; no implicit expansion from U to its ancestor T_TEST |
| P03 | Duplicate A_TEST -> T_TEST, plus unrelated entry | Return once |
| P04 | A_TEST -> U; B_TEST -> T_TEST | Match without target; exclude for T_TEST on the same-entry condition |
| T_TEST | A_TEST -> itself | Match because it has a qualifying outgoing association |
| N01 | B_TEST -> T_TEST only | Exclude |
| N02 | Matching pair only in inverseAssociations | Exclude |
| N03 | Matching pair only in roles/inverseRoles | Exclude |
| N04 / N05 / N06 | associations absent / null / empty | Exclude; preserve separate raw index states |
| N07 | Matching strings only in ordinary fields | Exclude |
| U | Child of T_TEST, no outgoing association | Exclude |

The independently specified complete ordered results are:

- Association code `A_TEST` or name `Example_Association`, with omitted or JSON-null target:
  `I, P01, P02, P03, P04, T_TEST` (total 6).
- Either association form with target code `T_TEST` or indexed related-name word `blue`:
  `P01, P03, T_TEST` (total 3).
- Every selected nonmatching association or target literal: empty (total 0) in this fixture.

Each request asserts HTTP 200, the complete ordered concept codes and exact total. The response
cannot pass vacuously or return extra concepts. All matches fit the licensed size limit of 10.
The production Concept mapping is used. Related names use its text analyzer; queries use literal
terms, so the whole multiword name, uppercase word, prefix and wildcard-like strings are distinct
negative choices. Targets that are synonyms only do not match relatedName.

These results describe the current `develop-mcp` acceptance contract. Pending validation PR #530
would reject nonmatching association strings and requires deliberate reconciliation if merged.
The nonmatching groups do not assert HTTP 400 and do not test rejected/missing association input.
Raw index states are intentional; this suite does not claim the normal graph loader emits all of them.

## Running

Use Java 25 and a **disposable loopback OpenSearch server**. No production vocabulary index is
modified. Each class creates one UUID-named `evs-hasassociation-matching-*` index, populates and
refreshes it, then deletes only that owned index in teardown. Never share these tests' disposable
server with a production environment.

Set `HAS_ASSOCIATION_TEST_PORT` to its loopback HTTP port, then run:

```sh
./gradlew test --tests '*HasAssociationUnlicensed*Association*Tests'
```

Both existing OpenSearch 1.3.20 compatibility handling and production query execution remain in
use. Without the port variable, these opt-in integration classes are explicitly skipped.

For licensed groups, additionally configure `MEDDRA_LICENSE_KEY` through a secure environment
source as a genuine `meddraId:meddraApiKey` pair. Configure `MEDDRA_LICENSE_CHECK` with the real
operational MedDRA license-check template, in the format expected by TerminologyUtils:
`POST;https://<real-license-service>;application/json;<payload-template>`.
Use the actual operational URL/content type/payload with its `${id}` and `${apiKey}` placeholders;
the angle-bracket values here are documentation placeholders, not a runnable license service.

```sh
./gradlew test --tests '*HasAssociationLicensed*Association*Tests'
```

No UI credential or disabled license check is supplied. Without genuine credentials, licensed
classes are skipped. With credentials present but a missing or non-HTTPS operational template,
setup fails explicitly instead of substituting fake acceptance. Cache hits are permitted only
through the real validator's successful-validation path; isolated license lifecycle coverage
belongs to the shared suite. Do not put credentials in command arguments, test data or commits.

## Group sizes

For each access context: valid association/no target 4; valid association/valid target 4;
valid association/nonmatching target 22; nonmatching association/no target 18;
nonmatching association/valid target 18; nonmatching association/nonmatching target 99.
The shared fixture/helper is identical across the twelve independent PR branches so each group
can compile and run directly against develop-mcp without depending on another matching PR.
