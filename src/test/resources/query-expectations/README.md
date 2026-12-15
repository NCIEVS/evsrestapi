# Shared query-test infrastructure

AbstractSearchControllerQueryNodeTests executes actual Spring MVC query requests, selects the
indexed terminology/release, checks real access and witness metadata, and compares literal pages.
It has no include dataset, node example registry, include-field evidence or projection assertions.

QueryNodeTestData holds terminology, version, witnessCode and witnessName, plus the ExpectedPage
value type (offset, size, total, ordered codes). QueryTestTerminology supplies those fixed baseline
facts directly. Behavior suites keep their query inputs and fixed expected pages in Java beside
the assertions; no test reconstructs answers from a response or a second matching implementation.

## Fixed baselines and access

- NCIt: ncit 25.12e, C3224 / Melanoma, unrestricted.
- MedDRA: available actual mdr 28_0 sample, 10000096 / Abdominal syndrome acute; genuine license.

Configure ES_HOST / ES_PORT / ES_SCHEME and optional indexed aliases NCIT_TERMINOLOGY /
MEDDRA_TERMINOLOGY. Genuine MEDDRA_LICENSE_KEY and its actual operator/CI secret location remain
external configuration. Missing credentials skip only licensed invocations. Test setup verifies
actual restricted metadata and enforcement and rejects the UI bypass; request dumps are disabled.
The MedDRA sample is not a complete official release and has no melanoma witness. Independently
review actual correctly indexed/enforced licensed-release inputs/pages before claiming execution.

The resolved release and witness must match the reviewed baseline. A drift failure requires
independent source review, never automatic expectation regeneration. The original source records
and checked-in Java page constants remain the evidence for each consuming behavior suite.

## Consumers

The HasAssociation behavior and validation PRs depend directly on this shared infrastructure.
The include suite is a sibling consumer and adds its own model, NCIt evidence and include hooks.
Generic cross/union composition remains in the independent testhelpers PR #546.
