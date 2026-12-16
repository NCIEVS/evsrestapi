# Reviewed exact relationship targets

The parameterized test keeps literal expected pages in Java. It never reads metadata, this document
or source records to calculate expected answers at runtime. Each incremental PR adds node-specific
input domains and a fixed page to the same test method.

The original NCIt 25.12e ThesaurusInferred_monthly.owl release has SHA-256
`3dd1276a319111f2585461ff0e3768d6ef09bc1bc1af91803e426e9eb4ae5120`.
Type names, target names and relationships were independently reviewed against the OWL and stored
NCIt data. Repeated restrictions count once per source concept. Pages use lexical code order.

| Node | Type code / name | Target code / full name | Fixed answer |
| --- | --- | --- | --- |
| HasRole | R105 / Disease_Has_Abnormal_Cell | C36873 / Melanoma Cell | 308 concepts; offset 178, size 10, starts C3224 |
| HasInverseRole | R105 / Disease_Has_Abnormal_Cell | C3224 / Melanoma | C12917, C12922, C36862, C36873 |
| HasInverseAssociation | A32 / Is_Value_For_GDC_Property | C3224 / Melanoma | C176985, C177621, C178243 |

Each node contributes {typeCode,typeName} × {targetCode,fullName} × {fixedPage} (4 cases),
plus {typeCode,typeName} × {wrongCase,partialWord,paddedName} × {EMPTY_PAGE} (6 cases).
This stage has 30 endpoint cases and 3 generated-mapping cases. Totals and exact ordered pages
are checked; answers are not derived from endpoint responses.

HasAssociation's equivalent positive and negative endpoint cases already live in #553/#554 and are
excluded here. Its unique association mapping check is added to the shared mapping domain in #553.
The actual MedDRA cases remain in those association PRs and require genuine MEDDRA_LICENSE_KEY.

The forward-role page was enumerated from R105 restrictions pointing to Melanoma Cell C36873.
Melanoma C3224 has R105 targets C12917, C12922, C36862 and C36873. Its A32 annotations identify
C176985, C177621 and C178243. These source-reviewed facts provide the inverse expected sets.
Index backfill is an operator step in OPENSEARCH.md, never endpoint-test preparation.
