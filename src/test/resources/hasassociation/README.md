# HasAssociation matching against actual terminology data

These twelve PR groups test the real indexed NCIt and MedDRA terminologies. Tests do not create,
seed, copy, replace, reindex, or delete any terminology index. There is no synthetic vocabulary,
mock catalog, mocked query execution, fake license service, or UI-bypass credential.

## Independently verified bindings

See [verification evidence](real-data-evidence.md) for sources, releases, and limitations.

- NCIt: Melanoma (`C3224`) has `A14` / `Neoplasm_Has_Special_Category` to Solid Neoplasm
  (`C9292`). Both the code and name are independently verified association metadata. The target
  name word is `solid`; `tumor` occurs in a real target synonym but not its preferred name.
- MedDRA: metadata declares `RQ` and `RO`, with identical code and name for each. The available
  real `28_0` data verifies `RQ` from Abdominal syndrome acute (`10000096`) to Acute abdomen
  (`10000647`). That sample contains no melanoma record, so it is a documented fallback, not a
  melanoma claim. Configuration variables below allow a separately verified melanoma pair when
  a full licensed release is available. Code/name-identical selectors are deduplicated.

Defaults are never trusted as fixtures: setup checks the selected release's real catalog, direct
source/target records, same-entry association, names, versions, and actual index mapping.
A missing witness or unsuitable index fails setup. It does not create substitute data or skip
an enabled test silently.

## Independent expected results

The actual query endpoint runs SearchController, OpenSearchServiceImpl and HasAssociation using
real services. Its search response is never used to choose expected concept IDs.

1. Resolve an actual loaded terminology once, then pin every query to its explicit release.
2. Read the association catalog from that release's real object index. Verify both the selected
   association and every proposed nonmatching association string against the complete catalog.
3. Fetch the witness and target directly by ID, independently of HasAssociation. Verify the
   requested association and target occur on the same source entry. Verify the target's preferred
   name, selected word, and any synonym witness. Verify the field is nested with standard-analyzed
   relatedName and compare real analyzer output to the independent word oracle.
4. Read the loader-produced `associationEntries_<name>` object if available, checking its complete
   count, association label and release. This is a separate precomputed table, not the query under
   test. RRF-loaded terminologies may not have that graph-loader table: in that case perform a
   complete match-all scroll of actual concept `_source` records and select entries in Java.
   Assert all reported source documents were visited and clear only the owned scroll context.
5. Derive sorted unique expected source IDs in Java from those independently read entries. Assert
   every proposed nonmatching target really selects zero entries; an unlucky prefix or substring
   that matches another real target is a data-precondition failure, not an assumed empty result.
6. Request a ten-concept page beginning at the independently known witness position for positive
   cases, so melanoma is actually observed in NCIt results. Assert exact page IDs, exact global
   total, resolved versions and witness inclusion. Empty cases assert both an empty page and zero
   total. This is exact page-and-total evidence, not a claim that every returned page was traversed.

The reference table/source scroll is cached only within the test JVM per index/release/association.
Keep the release indexes stable during execution. Oracle and search still share terminology-loader
lineage; this is not an independent audit of the complete original terminology distribution.
Direct witness checks and release/analyzer checks prevent circular result selection and vacuity.

## Configuration and execution

Use Java 25 and an existing, correctly loaded test OpenSearch service containing real vocabulary
and `evs_metadata`/terminology object indexes. Its associations field must have the production
nested mapping. No graph service or synthetic fixture loading is performed by these tests.

| Variable | Meaning / default |
|---|---|
| `HAS_ASSOCIATION_TEST_PORT` | Required opt-in port of the existing terminology OpenSearch service |
| `HAS_ASSOCIATION_TEST_HOST` | Existing test service host; default `127.0.0.1` |
| `HAS_ASSOCIATION_TEST_SCHEME` | Default `http`; use the actual deployment scheme |
| `NCIT_TERMINOLOGY` | Loaded NCIt identifier; default `ncit`; resolution is pinned before testing |
| `MEDDRA_TERMINOLOGY` | Loaded licensed MedDRA identifier; default `mdr`; select a release indexed with nested associations |
| `MEDDRA_LICENSE_KEY` | Genuine `meddraId:meddraApiKey`, injected from the operator/CI secret provider |
| `MEDDRA_ASSOCIATION_CODE` | Default independently verified `RQ`; replace with actual metadata value for an alternate witness |
| `MEDDRA_WITNESS_CODE` | Default verified `10000096`; configure an actual melanoma source when available |
| `MEDDRA_TARGET_CODE` | Default verified `10000647`; must be the source's actual association target |
| `MEDDRA_TARGET_NAME_WORD` | Default `acute`; must be an actual standard-analyzed target-name term |
| `MEDDRA_NONMATCHING_TARGET_CODE` | Default real `20000022` (Acute pancreatitis (SMQ)), verified unrelated to RQ in the available sample; reverified in the selected release |

For licensed PRs, replace/inject `MEDDRA_LICENSE_KEY` from the relevant real secret location and
configure the actual data endpoint/release/witness variables before taking the PR out of draft.
The license-check template comes from the real indexed terminology metadata; the previous
`MEDDRA_LICENSE_CHECK` override and synthetic metadata are removed. Enforcement must be enabled.
No key value is committed, printed or supplied as a command-line argument by the tests.

With the variables exported from the appropriate environment/secret provider:

```sh
./gradlew test --tests '*HasAssociationUnlicensed*Association*Tests'
./gradlew test --tests '*HasAssociationLicensed*Association*Tests'
```

Without the port, all groups are explicitly disabled. Without genuine credentials, licensed
methods are explicitly disabled. With variables supplied, missing real data/mapping/metadata or
failed genuine validation fails setup. There is no synthetic fallback.

## Real-data-specific domains and counts

NCIt retains 165 cases: association code/name are distinct; 4 without target, 4 with valid target,
22 with nonmatching target, 18 nonmatching association/no target, 18 nonmatching association/valid
target, and 99 both nonmatching.

For the verified MedDRA RQ metadata, code and name are both `RQ`, so the positive selector is one
literal, not two artificially distinct requests: 2, 2, 11, 18, 18, 99 cases, totaling 150. An actual
configured association with different code/name would supply two positive forms automatically.
Across the twelve groups, the default real-data plan therefore contains 315 distinct cases.

A real-data difference is explicit: the verified MedDRA target has only preferred-name synonyms.
Its additional nonmatching-target case uses a different real concept code, independently looked
up and verified unrelated to the selected association, instead of inventing a synonym-only word.
NCIt retains its genuinely verified synonym-only `tumor` case.

The local MedDRA sample's old associations mapping is an object, not nested. Those licensed PRs
remain drafts pending an appropriately indexed actual release and genuine credentials. These
matching tests do not change that mapping or reindex user data.

Pending validation PR #530 changes the accepted nonmatching-association contract; these groups
continue asserting current develop-mcp HTTP 200/empty behavior and require deliberate reconciliation
if that validation PR merges. Paging/highlighting expansion remains in shared suites.
