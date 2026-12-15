# Direct query requests and fixed expected responses

AbstractSearchControllerQueryNodeTests sends actual MVC endpoint requests and compares their
responses with fixed expected pages. QueryTestTerminology provides the explicit request identifiers
ncit_25.12e and mdr_28_0, the expected response versions, and the MedDRA credential-variable name.
ExpectedPage is a standalone Java record containing offset, page size, total and ordered codes.

Tests send verified inputs directly. The endpoint resolves terminology, validates association
selectors and authorizes requests. There are no test-side catalog/concept reads, witness checks,
license verification calls, release lookup steps or metadata prerequisite assertions.

Use ES_HOST / ES_PORT / ES_SCHEME for the actual service. Supply genuine MEDDRA_LICENSE_KEY through
the actual operator/CI secret provider. Missing credentials skip licensed positive invocations;
configured credentials are passed to the endpoint and its response determines success or failure.
Requests use the reviewed versioned identifiers directly rather than configurable latest aliases.

The fixed NCIt release is 25.12e. The MedDRA 28_0 answers describe the available actual sample,
not a complete official release. Independently review actual correctly indexed licensed data and
its expected answers before claiming genuine licensed execution. One-time source verification is
recorded as provenance; it is not repeated as metadata tests before requests. Returned concept
versions remain part of the fixed response assertions.

Generic cross/union composition is in #548. Include projection coverage is a sibling consumer;
its evidence and assertions live with that suite.
