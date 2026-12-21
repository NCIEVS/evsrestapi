# Reviewed NCIt relationship expectations

All fixtures use NCIt 25.12e and were independently re-reviewed against the original official inferred OWL during this consolidation. Runtime tests never read the OWL, metadata or this document to calculate expected answers.

Original file: ThesaurusInferred_monthly.owl. SHA-256: `3dd1276a319111f2585461ff0e3768d6ef09bc1bc1af91803e426e9eb4ae5120`.

Role R105 is Disease_Has_Abnormal_Cell. Association A32 is Is_Value_For_GDC_Property. Melanoma C3224 has R105 targets C12917 (Malignant Cell), C12922 (Neoplastic Cell), C36862 (Neoplastic Melanocyte), C36873 (Melanoma Cell). Its A32 targets are C176985 (Histology ICD-O Morphology Code), C177621 (ICD-O-3 Morphology Term Diagnosis Question), C178243 (Family Cancer History Relative Primary Diagnosis Question).

The forward sets enumerate source concepts with the relevant original restriction/annotation; the inverse sets enumerate distinct original targets. Repeated restrictions count once per source. Preferred names come from P108. Every proposed nonmatching target was checked against the corresponding exact code and full preferred-name sets. Empty string and one space have no matches.

## Fixed pages

| Node / group | Offset | Size | Total | Ordered codes |
|---|---:|---:|---:|---|
| HasRoleMatching | 178 | 10 | 308 | C3224, C3510, C35780, C35781, C35782, C35783, C37257, C3802, C4022, C40239 |
| HasRoleUnrestricted | 0 | 10 | 15360 | C100051, C100054, C100093, C101539, C101540, C101541, C101542, C102570, C102845, C102846 |
| HasInverseRoleMatching | 0 | 10 | 4 | C12917, C12922, C36862, C36873 |
| HasInverseRoleUnrestricted | 0 | 10 | 528 | C12487, C12560, C12607, C12660, C12847, C12914, C12917, C12922, C154337, C154338 |
| HasAssociationMatching | 10 | 10 | 52 | C3161, C3208, C3224, C3242, C3267, C3270, C3359, C3513, C3539, C35506 |
| HasAssociationUnrestricted | 0 | 10 | 10260 | C100089, C100101, C1004, C1005, C1007, C1008, C100805, C100806, C100809, C1009 |
| HasInverseAssociationMatching | 0 | 10 | 3 | C176985, C177621, C178243 |
| HasInverseAssociationUnrestricted | 0 | 10 | 353 | C102562, C102704, C103339, C104014, C104015, C104017, C104018, C104023, C104027, C105721 |

## Scope and prerequisite

These fixed totals and pages characterize the reviewed release; they do not prove completeness beyond the independently enumerated source sets. The endpoint is checked only for the declared ordered page and total, with its version asserted per returned concept. Data/version changes require independent source review and a deliberate update.

All four relationship lists must be nested and have populated relatedName.keyword fields. The available unchanged local NCIt index has nested lists but lacks those keyword subfields; exact full-name requests cannot pass until the independently managed migration documented in OPENSEARCH.md has completed. Tests do not add mappings, backfill, seed or reindex vocabulary.

The 172-case inventory is 17 rejected requests per node; 20 valid cases each for HasRole, HasInverseRole and HasInverseAssociation, and 30 for HasAssociation; six shared JSON string cases and two concrete-field binding cases per node. Shared query paging and default tests cover endpoint options; include projection checks are maintained in a separate query-response PR with fixed paging.

## HasInverseAssociation reviewed coverage extension (#562)

Original NCIt 25.12e OWL (SHA-256 above) was independently enumerated. C101132 (mTOR1/2 Kinase Inhibitor ME-344) has exactly one outgoing A32 target, C1909. Both source code and full preferred name therefore return total 1 and codes [C1909] through inverse associations. The partial names mTOR1/2 Kinase Inhibitor and Kinase Inhibitor ME-344, appended-character mTOR1/2 Kinase Inhibitor ME-344x, and literal wildcard mTOR1/2 Kinase Inhibitor ME-344* are absent from all source preferred names and return zero. These multiword examples expose token matching.

C101857 (CDISC SDTM Diabetes Therapy Terminology) has A12 → C99532 (Diabetes Therapy) and no A32 relationships. C139651 (Alpha-glucosidase Inhibitor) has A32 → C99532. For selector A32 and target C101857, the correct result set is empty; matching different inverse entries incorrectly returns exactly C99532. Both selector forms exercise this fixture and assert empty codes plus total 0.

The extended HasInverseAssociation suite has 34 behavior cases (8 positive, 22 nonmatching, 4 omitted/null), 17 rejected requests, 2 JSON field-binding and 3 selector-unit checks: 56 total. The six shared JSON whitespace cases remain owned by #531, including empty-string preservation. Tests never calculate expectations from this document or modify terminology data.
