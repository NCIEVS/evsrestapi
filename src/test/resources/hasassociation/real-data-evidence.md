# Real-data verification for HasAssociation

Verification performed 2026-12-14. These are provenance notes, not test fixtures. The tests read
and reverify the selected real release at runtime. No exported MedDRA record collection is
included in these PRs.

## NCIt: melanoma preferred and verified

Independent official API reads, pinned consistently to NCIt `26.11e`:

- [Association metadata](https://api-evsrest.nci.nih.gov/api/v1/metadata/ncit_26.11e/associations):
  `A14` is `Neoplasm_Has_Special_Category`.
- [Melanoma record](https://api-evsrest.nci.nih.gov/api/v1/concept/ncit_26.11e/C3224?include=associations):
  `C3224` / Melanoma has an outgoing A14 entry to `C9292` / Solid Neoplasm.
- [Target record and inverse data](https://api-evsrest.nci.nih.gov/api/v1/concept/ncit_26.11e/C9292?include=inverseAssociations,synonyms):
  the target exists, its inverse A14 entries include Melanoma, and real synonyms include Solid Tumor.
- [Independent loader-produced entry table](https://api-evsrest.nci.nih.gov/api/v1/concept/ncit_26.11e/associations/A14?fromRecord=0&pageSize=1000):
  total 104, all 104 rows fetched; Melanoma is a source. All rows target C9292 in this release.

Separately verified in the available real NCIt `25.12e` indexes and original downloaded OWL:

- Association property A14 has label/preferred name Neoplasm_Has_Special_Category.
- The original Melanoma class C3224 contains an A14 resource reference to C9292.
- Direct source/target index records confirm that same association and actual synonyms.
- The real precomputed entry table has 105 rows in this older release, including Melanoma.
- The actual Concept index associations field is nested. No index records were inserted or changed.

The 104-versus-105 difference is real release drift. Tests pin the resolved release and compute
expectations from its own independent entry table instead of hardcoding either count.
This choice exercises a normal association, not Concept_In_Subset.

## MedDRA: verified metadata and actual fallback data, licensed execution pending

The [official association catalog](https://api-evsrest.nci.nih.gov/api/v1/metadata/mdr/associations)
reports `RO` / `RO` and `RQ` / `RQ` in release `29_0`. No licensed public concept access was claimed.

The available real local `mdr_28_0` catalog independently confirms those same codes/names.
A read-only complete scan of its 5048 actual concept records found 5858 RQ entries, including:

- Source `10000096`, Abdominal syndrome acute.
- Association type `RQ`, with a `classified_as` qualifier in its real stored data.
- Target `10000647`, Acute abdomen, independently fetched by ID.
- A different actual concept `20000022`, Acute pancreatitis (SMQ), independently fetched by ID;
  no RQ entry targets it in this available sample (its SMQ membership relationships use RO).

This local sample contains no melanoma-named concept. It is not a complete MedDRA release, and
these observations must not be generalized to every MedDRA version. The chosen default witnesses
are real fallback records; configure an independently verified melanoma pair when suitable licensed
data is available. Nonmatching target selectors and the unrelated target are rechecked in the selected release.

The MedDRA target's actual synonyms in this sample repeat its preferred name; no synonym-only
word is invented. The corresponding negative case instead uses the verified unrelated real target.

The actual local MedDRA association mapping is an older object mapping, which cannot satisfy this
node's required nested query. Licensed test execution remains pending a current correctly indexed
real MedDRA release and a genuine secret source for MEDDRA_LICENSE_KEY. The three active licensed behavior PRs stay
as drafts with these explicit data/configuration prerequisites. The tests do not mock enforcement,
install synthetic licensed metadata, bypass the license, or silently repair mappings.

## Verification boundaries

The original index directory was mounted read-only while copying it into an isolated verification
service. Tests and verification performed reads against the copy; the original indexes were not
modified. Tests themselves contain no index lifecycle or data-writing operations and require an
existing actual terminology service. A copied real dataset is still actual vocabulary data; no
fabricated concepts or relationships were added to make assertions pass.

The independent reference paths are metadata, direct ID reads, original NCIt OWL, precomputed
association tables and (where graph-loader tables are unavailable) complete raw-source scrolls.
None uses HasAssociation search responses as expected data. They share some loader/storage lineage;
this does not claim an independent complete audit of each original distribution.

## Input-validation reconciliation

The six invalid-association behavior PRs (#536-#538 and #542-#544) are superseded by PR #530.
Their old HTTP 200/empty expectation must not be merged: association strings absent from the
selected metadata are rejected with HTTP 400 before matching. The active six behavior groups
contain 30 NCIt and 15 MedDRA default cases (45 total), all using declared association selectors.
The original 165 NCIt and 150 MedDRA counts describe the superseded plan, not current coverage.
Empty, whitespace-only and nonexistent target strings remain accepted inputs under PR #530.
