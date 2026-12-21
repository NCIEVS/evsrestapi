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

All four relationship lists must be nested and have populated relatedName.keyword fields. An index without those keyword subfields and their backfill cannot support exact full-name requests until the independently managed migration documented in OPENSEARCH.md has completed. The local index used for the latest #561 verification has completed that migration. Tests do not add mappings, backfill, seed or reindex vocabulary.

The historical 172-case inventory was 17 rejected requests per node; 20 valid cases each for HasRole, HasInverseRole and HasInverseAssociation, and 30 for HasAssociation; six shared JSON string cases and two concrete-field binding cases per node. Shared query paging and default tests cover endpoint options; include projection checks are maintained in a separate query-response PR with fixed paging.

## HasInverseRole same-entry exclusion (#561)

The original NCIt 25.12e OWL with the SHA-256 above was independently enumerated for this fixture. C2442 (Canarypox-hIL-12 Melanoma Vaccine) has R150 → C36873 (Melanoma Cell), and has no outgoing R105 relationships. C3224 (Melanoma) has R105 → C36873. Consequently, C36873 has inverse entries R150 → C2442 and R105 → C3224, but no R105 → C2442 entry. For either selector `R105` or `Disease_Has_Abnormal_Cell`, target `C2442` must produce total 0. Matching the selector and target on different inverse entries would instead produce exactly one result, C36873. The test asserts an empty ordered page and total 0, so this incorrect result is observable.

The additional nonmatching target strings `Melanom`, `elanoma`, `Melanomax`, and `Melanoma*` are absent from all original preferred names; they exercise a longer prefix, suffix fragment, appended character and literal wildcard. Melanoma is a single-word name, so the truncation examples remove characters rather than whole words. All five new targets cross both selector forms. #561 now has 30 behavior cases (4 matching + 22 nonmatching + 4 omitted/null), 17 rejected requests, 2 field-binding cases and 3 unit checks: 52 node-specific checks. This adds 10 to the historical 172-case four-node plan, making 182 plan cases. Shared JSON is still counted once by #531.

## Multiword inverse-role fixture review (#561)

The same original NCIt 25.12e OWL was enumerated for C111020 (Uveal Class 1 Melanoma). Its outgoing R105 targets are exactly C12917, C12922, C36862 and C36873, so either its code or full name must return the existing four-item inverse-role MATCHING_PAGE. `Uveal`, `Uveal Class 1`, and `Class 1 Melanoma` are not original preferred names and must return zero matches. Crossing these five additions with both selector forms adds ten cases: #561 now has 40 behavior + 17 validation + 2 JSON + 3 unit = 62 checks. Its approved-plan subtotal is 59, adding 20 to its original 39-case share; other drafts may independently extend the historical 172-case plan. Shared JSON is counted once by #531. These multiword examples close a fixture gap relative to merged #550 without broadening the valid input domain.
