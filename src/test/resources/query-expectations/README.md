# NCIt relationship query expectations

The four node suites use NCIt 25.12e only. Validation, behavior and JSON deserialization are
separate. Endpoint providers contain literal domains composed with shared cross/union helpers;
each endpoint provider begins with the explicit singleton List.of(NCIT), and each behavior group is paired with one reviewed ExpectedPage. The terminology argument is passed through to the shared request helper. See relationship-ncit.md for source
provenance. Tests do not compute answers, prefetch metadata/witnesses, or change indexed vocabulary.

Endpoint tests assume the production mapping and remap are already prepared, including populated
relatedName.keyword subfields. Mapping correctness is outside these node suites; they do not test
or perform mapping changes. OPENSEARCH.md retains the operator migration instructions.

The planned four-node inventory is 68 rejected endpoint cases, 53 valid behavior cases and 14 JSON
deserialization cases (six shared string cases plus two field cases per node): 135 total. Source-witness assertions and shared query/helper tests remain outside that inventory.
Paging and defaults are covered by existing endpoint tests; include projection checks live in
SearchControllerQueryResponseBehaviorTests with fixed paging, independently of node matching. Empty string and one space are the only endpoint whitespace representatives.
