# Reviewed NCIt HasProperty expectations

Dataset: original NCIt 25.12e `ThesaurusInferred_monthly.owl`, SHA-256
`3dd1276a319111f2585461ff0e3768d6ef09bc1bc1af91803e426e9eb4ae5120`.
Independent enumeration found 208527 named concept classes and 1320 concepts with P211 annotations.
Direct P211 annotations supply literal values; their OWL axiom annotations supply qualifiers for
that exact (source concept, property, value) assertion. Duplicate values/qualifiers are counted once.
Runtime tests use only fixed literals; they do not read this document/OWL, query expected results,
fetch metadata/concepts before requests, seed, remap, backfill, reindex or check licensing.

All pages use offset0, size10, lexical code order for these constant-score queries. Exact counts
characterize this release. Tests assert the declared total, ordered page and version; they do not
assert every page.

| Oracle | Total | Ordered first page |
|---|---:|---|
| UNRESTRICTED | 1320 | C19799, C19810, C20353, C20358, C20657, C24282, C24460, C24565, C28602, C45688 |
| DNA | 24 | C49409, C49410, C49411, C49440, C49534, C50977, C50979, C50980, C50982, C50985 |
| DNA_ID | 24 | C49409, C49410, C49411, C49440, C49534, C50977, C50979, C50980, C50982, C50985 |
| DNA_TAS | 22 | C49409, C49410, C49411, C49440, C50977, C50979, C50980, C50982, C50985, C50986 |
| ANY_TAS | 1178 | C19799, C19810, C20358, C24460, C24565, C45688, C49348, C49350, C49351, C49352 |
| DNA_EVI | 24 | C49409, C49410, C49411, C49440, C49534, C50977, C50979, C50980, C50982, C50985 |
| DNA_NOT_TAS | 2 | C49534, C50994 |
| DNA_BOTH | 22 | C49409, C49410, C49411, C49440, C50977, C50979, C50980, C50982, C50985, C50986 |
| DNA_EITHER | 24 | C49409, C49410, C49411, C49440, C49534, C50977, C50979, C50980, C50982, C50985 |

## Discriminating witnesses

- C49409 (RECQL4 wt Allele) has P106 `Gene or Genome`, but that value occurs on no P211 annotation.
  It has P211 `DNA repair` with P387 `GO:0006281` and P389 `TAS`. A different P211 entry,
  `DNA helicase activity`, has P387 `GO:0003678`. No reviewed DNA-repair axiom has GO:0003678.
  No P389 annotation has value `GO:0006281`. Each selected split-entry query therefore expects 0;
  an incorrect join could include C49409. Both P211 selector forms exercise every such query.
- C49534 (PCNA wt Allele) and C50994 (MSH3 wt Allele) have DNA-repair evidence `NR`, and other GO
  annotations with evidence `TAS`. They are the two results for DNA repair with No(go-evi=TAS).
  Concept-level negation would incorrectly exclude them, so the fixed expected result discriminates
  property-entry negation.

The nine selected nonmatching property values are absent from P211 values. Unknown sentinel values
are absent from the source qualifier values. Valid selectors P211/GO_Annotation and P389/go-evi
are known in their respective metadata catalogs; P387/go-id is used by the operator fixtures.
The index is assumed to have the production nested property/qualifier mapping. No mapping test or
fallback is included. The 120 endpoint plan is 56 rejected and 64 behavior cases; four JSON wiring
and six metadata-unit invocations are additional. Shared JSON whitespace cases remain shared.
