# Direct query requests and fixed expected responses

AbstractSearchControllerQueryNodeTests sends actual MVC endpoint requests and compares their
responses with fixed expected pages. QueryTestTerminology provides the explicit request identifiers
ncit_25.12e, mdr_28_0 and umlssemnet_2023AA, the expected response versions, and the MedDRA
credential-variable name. MedDRA remains the association fixture; UMLS Semantic Network supplies
licensed role fixtures.
ExpectedPage is a standalone Java record containing offset, page size, total and ordered codes.

Tests send verified inputs directly. The endpoint resolves terminology, validates association
selectors and authorizes requests. There are no test-side catalog/concept reads, witness checks,
license verification calls, release lookup steps or metadata prerequisite assertions.

Use ES_HOST / ES_PORT / ES_SCHEME for the actual service. Supply genuine MEDDRA_LICENSE_KEY through
the actual operator/CI secret provider. Missing credentials skip MedDRA invocations; configured
credentials are passed to the endpoint and its response determines success or failure. UMLS Semantic
Network is licensed data, but its reviewed API metadata configures no external license check. Its
requests therefore use the normal endpoint access path without a fabricated key or UI override.
Requests use the reviewed versioned identifiers directly rather than configurable latest aliases.

The fixed NCIt release is 25.12e. The MedDRA 28_0 answers describe the available actual sample,
not a complete official release. Independently review actual correctly indexed licensed data and
its expected answers before claiming genuine licensed execution. One-time source verification is
recorded as provenance; it is not repeated as metadata tests before requests. Returned concept
versions remain part of the fixed response assertions.

The reviewed UMLS release label is 2023AA (the backing index name uses lowercase 2023aa). Role
T133 / part_of, source T017 / Anatomical Structure and target T008 / Animal were checked against
original SRDEF and relationships.txt records, including T017 --T133--> T008. The available copied
UMLS index supports nested roles but its inverseRoles field is not nested. Accepted inverse-role
execution requires correctly prepared vocabulary data; tests must not migrate or repair that data.

Generic cross/union composition is in #548. Current consumers cover standalone query nodes only.
