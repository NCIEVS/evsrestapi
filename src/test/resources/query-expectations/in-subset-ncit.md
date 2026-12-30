# Reviewed NCIt subset membership expectations

The endpoint cases use NCIt 25.12e. Original source: `ThesaurusInferred_monthly.owl`,
SHA-256 `3dd1276a319111f2585461ff0e3768d6ef09bc1bc1af91803e426e9eb4ae5120`.
The source was independently enumerated for direct A8 annotations and P108 preferred names.
Expected values stay literal in Java; tests do not read this file or calculate expectations from
the endpoint, fetch witnesses, or prepare indexed vocabulary.

## Reduction from HasAssociation

Use the existing HasAssociation target categories, bind the association to the configured NCIt
membership type A8, and remove the caller-supplied selector dimension. InSubset requires a target,
so omission/null belong to rejection tests instead of unrestricted-result behavior cases.
Each retained target also runs through explicit HasAssociation(A8), with the same independently
reviewed expected page. Broad CDISC membership remains an additional regression group.

## Behavior domains and union

Fixed inputs: include `minimal`, offset 0, page size 10. A reviewed expected page is dependent
oracle data attached to its group, not another independent input factor.

```text
T = {ncit_25.12e}
N = {InSubset, HasAssociation(association=A8)}

M = {
  "C81224",
  "CDISC ADaM Derivation Type Terminology"
}

Z = {
  "CDISC",
  "cdisc adam derivation type terminology",
  "CDISC ADaM Derivation Type",
  "ADaM Derivation Type Terminology",
  "CDISC ADaM Derivation Type Terminologyx",
  " CDISC ADaM Derivation Type Terminology ",
  "CDISC ADaM Derivation Type Terminology*",
  "C9292",
  "__EVS_UNKNOWN_SUBSET__",
  "",
  " "
}

C = {"C61410"}

Cases = cross(M, {DERIVATION_TYPES})
  union cross(Z, {NO_MEMBERS})
  union cross(C, {CDISC_MEMBERS})

B = cross(cross(T, N), Cases)

|B| = (1 * 2) * ((2 * 1) + (11 * 1) + (1 * 1)) = 28
```

The three case groups partition the complete selected target domain; neither node samples it.
There are 14 InSubset invocations and 14 explicit-association reference invocations. Terminology
is outermost, node type next, and each pair runs the matching, no-match, and CDISC groups in that
order. Each target stays paired with its group's independently reviewed expected page.

Z retains the HasAssociation categories: one name word, lowercase full name, leading/trailing
name fragments, appended character, padding, literal wildcard, unrelated existing code, unknown
literal, empty string and one space. C9292 exists as Solid Neoplasm, but is not an A8 target.
None of the eleven Z literals equals any original A8 target code or its P108 preferred name.
These are valid literal inputs with no matches in the reviewed release, not rejection cases.

## Independent expected pages

| Group | Total | Ordered first page |
|---|---:|---|
| M: C81224 or its complete preferred name | 29 | C105701, C132340, C132341, C132342, C132343, C139176, C170543, C170544, C170545, C170546 |
| Z: each of the eleven nonmatching literals | 0 | empty |
| C: C61410 | 31917 | C100000, C100001, C100002, C100003, C100004, C100005, C100006, C100007, C100008, C100011 |

C81224 has the preferred name `CDISC ADaM Derivation Type Terminology`. The broad CDISC subset
C61410 has the preferred name `Clinical Data Interchange Standards Consortium Terminology`.
The C page contains ordinary concepts whose preferred names do not begin with `CDISC `, proving
these cases retain members that legacy grouper browsing would hide.

The complete direct-source membership sets were independently enumerated to establish the totals.
Runtime assertions check the declared ordered page and exact total, plus version and pagination
metadata; they do not retrieve every page or prove arbitrary-release behavior. Existing keyword
mappings/backfill are prerequisites managed independently, as documented in OPENSEARCH.md.

## Controller input-validation union

```text
Vmissing = cross(T, {InSubset}, {target omitted, target null})       = 2
Vshape   = cross(T, {InSubset}, {target {}, target []})              = 2
Vextra   = cross(T, {InSubset}, {target C81224 plus subsetCode})     = 1
Vunsupported = cross({go}, {InSubset}, {target C81224})             = 1
V = Vmissing union Vshape union Vextra union Vunsupported           = 6
```

All six cases assert HTTP 400. Missing/null cases name target and require must not be null.
Shape cases require target in the error response. Vextra supplies both target and unknown
subsetCode as C81224 and requires subsetCode in the error response, isolating unknown-field
rejection. Binding cases avoid asserting Jackson's version-dependent message wording. One
parameterized test executes the union; each group carries its own expected error fragments.

Vunsupported uses the existing indexed GO terminology without subsetMember configuration and a
valid target, isolating the unsupported terminology/query combination. Its error must name
subsetMember instead of returning a server error. This adds no GO concept/page expectations and
does not fetch or mutate metadata before the request. Unknown terminology coverage stays in the
shared request-parameter suite, where an otherwise valid request returns HTTP 404.

This PR tests InSubset through the controller: 28 valid behavior/reference requests plus
6 rejected requests = 34 invocations. It contains no direct query-construction or mapper tests.
Serialization/deserialization infrastructure is separate. Include/paging, licensing and logical
combinations retain their existing shared scope. Terminology subsetMember configuration is resolved
by the application; these controller tests do not prepare or mutate it.
