# HasAssociation fixed-answer provenance

Expectations were reviewed on December 14, 2026, independently of the HasAssociation endpoint.
Runtime tests pass literal pages/counts as the fourth domain in each provider cross product. They do not calculate expected
matches using loader data or source records. Independent source review establishes these fixed values; requests have no metadata prechecks. See ../query-expectations/README.md for full fixture rules and limitations.

## NCIt: full target name/code equivalence

Reviewed against original official inferred OWL versionInfo **25.12e**, SHA-256
`3dd1276a319111f2585461ff0e3768d6ef09bc1bc1af91803e426e9eb4ae5120`.
A32 is Is_Value_For_GDC_Property. Melanoma C3224 has A32 targets C176985, C177621 and C178243.
C178243's full preferred name is Family Cancer History Relative Primary Diagnosis Question.

Independent OWL enumeration gives 10,260 A32 source concepts and **52 sources for C178243**.
Exact preferred-name comparison gives the identical 52-source set. The unrestricted fixed page is
offset 6334 / size 10; the target page is offset 10 / size 10. Both include Melanoma C3224. The
literal ordered codes remain beside the tests and are never recalculated by the runtime suite.

The old analyzed-name query returned 57 sources for family. This was token matching, not full-name
identification. The shared HasRelationship query in #556 uses associations.relatedName.keyword for HasAssociation: family
is now a nonmatch, while the full name shares the code's 52-result page. All 11 negative literals
were independently checked against the original A32 target names/codes and have no exact matches.
A14's 105-source fixture remains valid for input validation but is not this behavior fixture.

## MedDRA: actual sample, genuine endpoint execution pending

The actual local 28_0 catalog has RQ/RQ and RO/RO. The
[public catalog](https://api-evsrest.nci.nih.gov/api/v1/metadata/mdr/associations) separately confirmed
those metadata values in 29_0; licensed concept access was not claimed.

The available 28_0 sample contains 5048 actual concepts. Raw relationship records (independently
read without the tested endpoint) identify the same **four sources** by relatedCode 10000647 and
exact relatedName Acute abdomen: 10000047, 10000096, 10042784 and 10062972. The reviewed offset-1,
size-10 page is 10000096, 10042784, 10062972 and is now shared by code and full name.
The no-target total/page remain 3672 and the reviewed offset-34 page. The old word acute matched
29 sources under the analyzed query; it is now a nonmatch. All 11 negative literals were separately
checked against the actual raw RQ target names/codes and have no exact matches. RQ is stored as the
type label in this legacy sample; its catalog code and name are both RQ. No melanoma source was found.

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

## Exact-name field deployment

Shared fix #556 adds relatedName.keyword through the Relationship model to roles, inverseRoles,
associations and inverseAssociations. HasAssociation inherits that shared query without an override.
A separate one-time backfill on a disposable real-data copy updated 171,137 documents with zero
failures/conflicts and unchanged Melanoma source values. Original storage remained read-only.
Endpoint tests do not perform that operation. Root OPENSEARCH.md documents the required migration.
Correctly indexed genuine MedDRA execution remains pending credentials and a usable licensed index.
