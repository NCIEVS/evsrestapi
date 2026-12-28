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

B = cross(T, N, M, {DERIVATION_TYPES})
  union cross(T, N, Z, {NO_MEMBERS})
  union cross(T, N, C, {CDISC_MEMBERS})

|B| = (1 * 2 * 2 * 1) + (1 * 2 * 11 * 1) + (1 * 2 * 1 * 1) = 28
```

The three unions partition the complete selected target domain; neither node samples that domain.
There are 14 InSubset invocations and 14 explicit-association reference invocations. Terminology
is outermost, node type next, and target varies fastest in each group.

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

## Separate rejection, JSON and metadata domains

```text
Vmissing = cross(T, {InSubset}, {target omitted, target null})       = 2
Vshape   = cross(T, {InSubset}, {target {}, target []})              = 2
Vextra   = cross(T, {InSubset}, {target C81224 plus subsetCode})     = 1
V = Vmissing union Vshape union Vextra                             = 5

J = {InSubset} * {target} * {JSON escaped U+2003 -> Java U+2003}     = 1

Shared string preservation = {empty, one space, three spaces,
                             TAB, LF, U+2003}                     = 6

Metadata unit cases = {no terminology metadata, omitted subsetMember,
                       empty subsetMember, another terminology
                       supplying A8 alongside missing metadata}   = 4
```

All five V cases assert HTTP 400. Shape cases name target in the Jackson binding path;
Vextra supplies both target and unknown subsetCode as C81224, isolating unknown-field rejection.
J uses the MVC mapper factory and EvsQuery discriminator without HTTP or services. It supplements
the six shared string cases instead of repeating them. Numeric/boolean coercion is outside this
matrix; no stricter string-only JSON rule is claimed.

The first three metadata checks assert the existing configuration exception before search.
The fourth establishes query-construction acceptance when membership metadata is available;
it does not assert search results across distinct terminologies. Metadata states are not crossed
with the endpoint target domain. Include/paging, licensing and logical combinations retain their
existing separate scope.

The InSubset/reference behavior, rejection, field-binding and metadata suites contain
28 + 5 + 1 + 4 = 38 invocations. The six shared string cases are counted separately once.
