# Reviewed real-data query expectations

- Keep literal verified inputs and fixed expected responses in Java beside the tests.
- Independently inspect original terminology/source records when selecting/updating fixtures;
  record provenance and limitations. Never calculate expectations from the endpoint under test.
- Send requests directly to ncit_25.12e. No metadata, witness or licensing prechecks.
- Do not seed, mutate or reindex vocabulary to satisfy these tests.
- Existing indexes require the independently managed mapping/backfill documented in OPENSEARCH.md.
