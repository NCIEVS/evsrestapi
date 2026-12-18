# NCIt relationship query expectations

The four node suites use NCIt 25.12e only. Validation, behavior and JSON deserialization are
separate. Endpoint providers contain literal domains composed with shared cross/union helpers;
each endpoint provider begins with the explicit singleton List.of(NCIT), and each behavior group is paired with one reviewed ExpectedPage. The terminology argument is passed through to the shared request helper. See relationship-ncit.md for source
provenance. Tests do not compute answers, prefetch metadata/witnesses, or change indexed vocabulary.

The exact target-name query requires nested relationship lists with populated relatedName.keyword
subfields. OPENSEARCH.md documents the operator migration. Mapping generation is independently
covered by RelationshipMappingUnitTest; tests never run the migration themselves.

The planned four-node inventory is 68 rejected endpoint cases, 53 valid behavior cases and 14 JSON
deserialization cases (six shared string cases plus two field cases per node): 135 total. Existing
paging/include/default and source-witness assertions plus shared mapping/helper tests are retained
outside that inventory. Empty string and one space are the only endpoint whitespace representatives.
