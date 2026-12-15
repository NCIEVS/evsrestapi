# HasAssociation fixed-answer provenance

Expectations were reviewed on December 14, 2026, independently of the HasAssociation endpoint.
Runtime tests pass literal pages/counts as the fourth domain in each provider cross product. They do not calculate expected
matches using loader data or source records. Independent source review establishes these fixed values; requests have no metadata prechecks. See ../query-expectations/README.md for full fixture rules and limitations.

## NCIt: target-sensitive melanoma example

Reviewed on December 15, 2026, against original official inferred OWL versionInfo **25.12e**,
SHA-256 `3dd1276a319111f2585461ff0e3768d6ef09bc1bc1af91803e426e9eb4ae5120`.
The source annotation property A32 has preferred name/label Is_Value_For_GDC_Property.
Melanoma C3224 directly has A32 targets C176985, C177621 and C178243. The selected target
C178243 is Family Cancer History Relative Primary Diagnosis Question.

Independent enumeration of the original OWL gives:

- No target restriction: 10,260 distinct A32 source concepts.
- Exact C178243 target: 52 source concepts.
- The lowercase name word family: 57 source concepts across five targets (C177622, C178243,
  C200469, C29878 and C81180).
- All 10,260 source-to-target edge sets exactly agree with a separate read of stored NCIt concept
  records. This source review does not call the HasAssociation endpoint or reuse its query builder.
- A32 has no edge to actual concept C9292 / Solid Neoplasm, which supplies the unrelated-target
  nonmatch. Full names, case variants, prefix/substring/misspelling, padding, blanks and wildcard
  literals are nonmatches for these fixed inputs.

Fixed pages use lexical code order (all scores are zero for the nested constant-score matching),
and explicitly contain Melanoma. The unrestricted page starts at 6334. Both narrowed pages start
at 10, so their distinct totals and code sequences cannot be explained by different offsets.
The literal ordered codes are Java constants beside the test.

This replaces A14's behavior fixture: A14 exists, but all 105 reviewed sources target C9292,
so it did not distinguish omitted/null from a matching target. A14 remains valid for standalone
input-validation coverage in #550. No container-node behavior or metadata prechecks were added.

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
Shared multi-node include coverage is deferred outside this focused-node work.
Invalid-association behavior products remain retired in favor of input-validation PR #550.

