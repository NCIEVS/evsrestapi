# Reviewed real-data query expectations

- Keep literal verified inputs and fixed expected responses in Java beside the tests that use them.
- Never calculate or refresh expected answers from the endpoint under test to make a failure pass.
- Independently inspect original terminology/source records when selecting or updating inputs and
  record provenance and limitations. This does not add runtime metadata or witness prechecks.
- Send requests directly to the reviewed versioned terminology identifier. The endpoint performs
  terminology resolution, input validation and authorization.
- Supply genuine MedDRA credentials from external configuration; do not substitute UI credentials
  or fake license services. Missing credentials may skip the licensed positive cases.
- Do not seed, mutate or reindex vocabulary to satisfy these tests.

- Include evidence must be nonempty and identify known values. Record unavailable evidence in
  unavailableIncludes; keep include data/fixtures in this PR's include-only model and classes.
