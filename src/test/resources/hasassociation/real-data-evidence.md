# HasAssociation fixed-answer provenance

Expectations were reviewed on December 14, 2026, independently of the HasAssociation endpoint.
Runtime tests pass literal pages/counts as the fourth domain in each provider cross product. They do not calculate expected
matches using loader data or source records. Independent source review establishes these fixed values; requests have no metadata prechecks. See ../query-expectations/README.md for full fixture rules and limitations.

## NCIt: preferred melanoma example

The original official inferred OWL reports versionInfo **25.12e**. Its SHA-256 is
`3dd1276a319111f2585461ff0e3768d6ef09bc1bc1af91803e426e9eb4ae5120`.
Independent inspection/enumeration confirms:

- A14 is Neoplasm_Has_Special_Category, a normal association rather than subset membership.
- Melanoma C3224 has A14 to Solid Neoplasm C9292. Target synonyms include Solid Tumor.
- There are 105 distinct A14 source concepts, all pointing to C9292.
- The ordered offset-17, size-10 page is C3224, C3230, C3264, C3267, C3268, C3270, C3359,
  C3403, C3411, C3422. This list and total are fixed beside the Java tests.
- The independently stored loader table agrees. Actual source/target records confirm the link.
- Breast C12971 is an actual concept and has no A14 assertion in the original OWL.

Earlier independent official API checks in **26.11e** also confirm the stable witness:
[association metadata](https://api-evsrest.nci.nih.gov/api/v1/metadata/ncit_26.11e/associations),
[Melanoma](https://api-evsrest.nci.nih.gov/api/v1/concept/ncit_26.11e/C3224?include=associations),
[Solid Neoplasm](https://api-evsrest.nci.nih.gov/api/v1/concept/ncit_26.11e/C9292?include=inverseAssociations,synonyms),
and [the separate loader table](https://api-evsrest.nci.nih.gov/api/v1/concept/ncit_26.11e/associations/A14?fromRecord=0&pageSize=1000).
That newer release has 104 rows, not 105. This is real drift: the test must fail when the resolved
release differs from its verified 25.12e baseline. It must not silently calculate a replacement answer.

## MedDRA: actual sample, genuine endpoint execution pending

The actual local 28_0 catalog has RQ/RQ and RO/RO. The
[public catalog](https://api-evsrest.nci.nih.gov/api/v1/metadata/mdr/associations) separately confirmed
those metadata values in 29_0; licensed concept access was not claimed.

The available 28_0 sample contains 5048 actual concept records and 5858 RQ edges. Independent
review of those raw records found 3672 distinct RQ source concepts. The fixed no-target page at
offset 34 starts with 10000096 / Abdominal syndrome acute. It points to 10000647 / Acute abdomen.
Four sources point specifically to that code; 29 point to names containing the analyzed word
acute. The recorded offset-1 pages include the witness. Actual unrelated concept 20000022 is
Acute pancreatitis (SMQ); its membership relationships use RO, and no RQ entry targets it here.
No melanoma record was found in this available sample, so no melanoma example is invented.

These are sample-specific counts and pages, not an audit of the full official release. The old
sample has object associations, which do not support this nested query. Before genuine licensed
execution, supply a correctly indexed/enforced actual release and review its fixture against its
original distribution/actual source data. Update recorded inputs, versions and answers together
only after independent review. No automatic refresh, fake key, UI bypass or mapping repair is used.

## Verification boundaries

Actual terminology data is copied with the original directory mounted read-only. Test helpers
perform no vocabulary seed, reindex or lifecycle operations. Literal comparison catches changes
affecting the stored page/count; it does not prove every record outside that page is correct.
The include evidence is separately tested in the foundation; known missing witnesses remain explicit.
Invalid-association behavior products remain retired in favor of input-validation PR #550.

Fixed-answer sensitivity verification: temporarily using the wrong relationship field caused
all four NCIt no-target cases to fail; temporarily ignoring targets caused all 22 NCIt
nonmatching-target cases to fail. Both mutations were restored. The combined simplified foundation, behavior,
 validation, nested-validation and binding selection passed 611 checks. MedDRA reported tests/templates
 were disabled for missing genuine credentials (44 planned endpoint cases). No mutated production
 files or temporary companion classes are committed.
