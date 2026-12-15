# Include projection evidence

The include-only suite uses NCIt 25.12e / C3224 Melanoma. QueryNodeIncludeData contains its fixed
one-concept page, field evidence, node examples and unavailableIncludes. NcitQueryIncludeExpectations
holds these literal Java values. Requests go directly to the reviewed NCIt release; the returned
concept code, name and version are asserted as response values. No MedDRA include projection is claimed.

AbstractSearchControllerQueryIncludeTests owns witness anchoring, include evidence lookup and
protected verifyIncludedData / verifyExcludedData hooks. SearchControllerQueryIncludeTests supplies
the NCIt data and parameterizes 16 registered query nodes over 14 field include/exclude choices,
two representative highlight states and three bundles (summary, full, *).

16 × (14 × 2 + 2 + 3) = 528 endpoint cases, plus one node-registration check = 529 checks.
Each request is anchored to Exact C3224: offset 0, size 1, total 1, codes [C3224]. Inclusion checks
known nonempty content; exclusion checks raw response fields. These are projection tests through
each node, with representative highlight toggles. Paging boundary expansion remains separate.

The 14 evidenced fields are synonyms, definitions, properties, children, parents, associations,
inverseAssociations, roles, inverseRoles, maps, ancestors, descendants, paths and extensions.
History, logicalDefinition, disjointWith, subsetLink and mapsetLink lack reviewed nonempty evidence
in this available release and remain explicit gaps. Empty data never proves inclusion.

Witness associations/parents/synonyms/properties were checked in original NCIt OWL 25.12e;
loader-enriched maps, extensions and hierarchy fields share loader lineage and prove projection.
Evidence was independently reviewed from actual source records, not generated from the query under
test. Source-distribution SHA-256: 3dd1276a319111f2585461ff0e3768d6ef09bc1bc1af91803e426e9eb4ae5120.
Follow AGENTS.md for release drift and independent review before changing expected evidence.
