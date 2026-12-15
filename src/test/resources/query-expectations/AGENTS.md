# Reviewed real-data query expectations

- Expected answers and release/witness metadata are literal, independently reviewed values.
- Never generate, refresh or relax them from the endpoint under test to make a failure pass.
- Investigate release/data drift against original terminology distributions or independently
  inspected source records; record provenance and limitations for intentional updates.
- Keep concrete behavior inputs and expected pages beside the Java test that uses them.
- QueryNodeTestData / QueryTestTerminology contain only shared release, witness and access facts.
  Include examples/evidence belong in the separate include-suite PR and its own model.
- Genuine MedDRA credentials and actual enforced metadata are required. Keep keys and secret
  locations external; reject the UI bypass, disabled enforcement and fake license services.
- Do not seed, mutate or reindex vocabulary to satisfy these tests.

- Include evidence must be nonempty and identify known values. Record unavailable evidence in
  unavailableIncludes; keep include data/fixtures in this PR's include-only model and classes.
