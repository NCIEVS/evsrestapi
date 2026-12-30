# EVS Query Tree

This package models a concept search as a tree of small query objects. Each node turns itself into
an OpenSearch `QueryBuilder`. Behavior is chosen by which classes you put in the tree (dynamic
dispatch), not by switching on a `type` string as `OpenSearchServiceImpl.getTermQuery` does.

Every node is an `EvsQuery` and says which concepts match. There are three kinds:

- **Term searches** (`TermSearch`: `Exact`, `StartsWith`, `Contains`, `Fuzzy`) search a
  concept's name, code, and synonyms for a term, the way the legacy `GET /concept/search` does for
  that `type`, and rank by relevance.
- **Field nodes** (`HasProperty`, `HasSynonym`, `HasRole`, `InSubset`, `HasAncestor`, ...) match
  names, codes, and values stored on the concept. Each value is a plain `String`, compared exactly.
- **Logical queries** (`And`, `Or`, `Not`) combine other queries.

`MatchAnyOf` (one field equal to any of a set of values) and `NameOrCodeMatch` (a name field or a
code field equal to any of a set of names or codes) are the leaves nodes are built from. They're
package-private, not part of the API: tests showing how to use the API stick to the public nodes.

Because every query has the same interface, any query can be nested inside any composite:

```lisp
(and (fuzzy "melanoma")
     (or (exact "C3224")
         (starts-with "blood")))
```

## Logical operators

Use `And`, `Or`, and `Not` to combine concept-level query nodes. They forward query-building
arguments and recursively validate every child against each searched terminology before matching.
A valid alternative or negation cannot hide an invalid selector. The endpoint checks the query
depth before this metadata traversal.

Inside a node's own `fetchOpenSearchQuery`, existing nodes still combine conditions with raw
OpenSearch (`QueryBuilders.boolQuery()`, `nestedQuery`, `constantScoreQuery`, ...), e.g. a
property's type and value on one nested entry, which the concept-level logical nodes can't
express. Keep these field-local conditions explicit:

- Build leaf conditions with `MatchAnyOf` (or `NameOrCodeMatch` for a name or code) and call its
  `fetchOpenSearchQuery`, rather than writing `termQuery`/`termsQuery` by hand.
- Keep the raw combining code (`bool`, `must`, `should`, `must_not`, `constant_score`) in small,
  clearly named helpers, so each one maps onto a single logical node.

## Hierarchy

```mermaid
classDiagram
    direction TB

    class EvsQuery {
        <<abstract>>
        +fetchOpenSearchQuery(OpenSearchOperations, List~Terminology~)* QueryBuilder
        +fetchConcepts(OpenSearchOperations, List~Terminology~, Pageable, IncludeParam) SearchHits~Concept~
    }

    class TermSearch {
        <<abstract>>
        -String term
        #getTermQuery(String escapedTerm)* QueryBuilder
    }
    class Exact
    class StartsWith
    class Contains
    class Fuzzy

    class HasRelationship {
        <<abstract>>
        -String relationshipType
        -String target
        #getRelationshipType() String
        #getRelationshipListFieldName()* String
    }

    class InSubset {
        -String target
    }

    class HasProperty {
        -String property
        -String target
        -QualifierCondition qualifiers
    }

    class HasSynonym {
        -String target
        -String source
        -String termType
        -String subSource
    }

    class QualifierCondition {
        <<interface>>
        +getPropertiesMatching(String, OpenSearchOperations, List~Terminology~) QueryBuilder
    }
    class AllQualifiers {
        -List~QualifierCondition~ conditions
    }
    class AnyQualifiers {
        -List~QualifierCondition~ conditions
    }
    class NoQualifiers {
        -QualifierCondition condition
    }
    class PropertyQualifier {
        -String qualifier
        -String target
    }

    class And {
        -List~EvsQuery~ children
    }
    class Or {
        -List~EvsQuery~ children
    }
    class Not {
        -EvsQuery child
    }

    class MatchAnyOf {
        -String field
        -Set~String~ values
        +fetchOpenSearchQuery(OpenSearchOperations, List~Terminology~) TermsQueryBuilder
    }
    class NameOrCodeMatch {
        -String nameField
        -String codeField
        -Set~String~ namesOrCodes
    }

    class HasHierarchyRelative {
        <<abstract>>
        -String target
        -Integer maxLevel
        #fetchTargetCodes(OpenSearchOperations, Terminology) Set~String~
        #fetchRelativesQuery(OpenSearchOperations, Terminology, Set~String~)* QueryBuilder
    }
    class HasAncestor
    class HasDescendant

    EvsQuery <|-- TermSearch
    TermSearch <|-- Exact
    TermSearch <|-- StartsWith
    TermSearch <|-- Contains
    TermSearch <|-- Fuzzy
    EvsQuery <|-- HasRelationship
    EvsQuery <|-- HasProperty
    EvsQuery <|-- And
    EvsQuery <|-- Or
    EvsQuery <|-- Not
    EvsQuery <|-- HasSynonym
    HasRelationship <|-- HasRole
    HasRelationship <|-- HasAssociation
    HasRelationship <|-- HasInverseRole
    HasRelationship <|-- HasInverseAssociation
    EvsQuery <|-- InSubset
    InSubset ..> HasAssociation : builds
    And o-- EvsQuery : children
    Or o-- EvsQuery : children
    Not o-- EvsQuery : child
    HasProperty o-- QualifierCondition : qualifiers
    QualifierCondition <|.. PropertyQualifier
    QualifierCondition <|.. AllQualifiers
    QualifierCondition <|.. AnyQualifiers
    QualifierCondition <|.. NoQualifiers
    AllQualifiers o-- QualifierCondition : conditions
    AnyQualifiers o-- QualifierCondition : conditions
    NoQualifiers o-- QualifierCondition : condition
    EvsQuery <|-- MatchAnyOf
    EvsQuery <|-- NameOrCodeMatch
    NameOrCodeMatch ..> MatchAnyOf : builds
    EvsQuery <|-- HasHierarchyRelative
    HasHierarchyRelative <|-- HasAncestor
    HasHierarchyRelative <|-- HasDescendant
```

| Class | Role |
|---|---|
| `EvsQuery` | Base type for every node. Its contract is `fetchOpenSearchQuery(operations, terminologies)`. Nodes don't hold the terminologies being searched: they're passed in when the tree runs (see [Why `operations` and `terminologies` are parameters](#why-operations-and-terminologies-are-parameters)). `fetchConcepts` runs the query and applies stable result ordering (see [Sorting](#sorting)). Code that accepts a query should accept `EvsQuery`, so leaves and composites can be used interchangeably. |
| `TermSearch` | Base type for the term searches. Holds `term` and searches a concept's name, code (including the original code property), and synonyms for it, the way the legacy `GET /concept/search` does for one `type`: it escapes the term (`OpenSearchServiceImpl.escape`), asks the subclass for the legacy query (`getTermQuery`), and boosts active concepts above inactive ones. `fetchConcepts` orders results by score, then index and code (see [Sorting](#sorting)). In JSON: `{"type": "Contains", "term": "melanoma"}`. |
| `Exact`, `StartsWith`, `Contains`, `Fuzzy` | The term searches, one per legacy search `type` (`match`, `startsWith`, `contains`, `fuzzy`). See [Term searches](#term-searches). |
| `HasRelationship` | Matches concepts by a relationship's type and target, each a name or code compared exactly to the entry's name and code (see [Relationships](#relationships)). In JSON the type is `role` (`HasRole`, `HasInverseRole`) or `association` (`HasAssociation`, `HasInverseAssociation`), since `type` names the node. |
| `InSubset` | Matches members of a subset, given by its code or name. A subset is a concept, and membership is an association to it (NCIt's Concept_In_Subset, A8, read from the terminology's `subsetMember` metadata), so it delegates to `HasAssociation` for each configured membership type and matches any of them. Membership only: CDISC grouper filtering is excluded. Subset combinations are deferred to the logical-node work. |
| `HasProperty` | Matches concepts with a property of a given type name or code, optionally with a value, both on the same property entry and compared exactly. Searches only `properties`, not synonyms or definitions. Property selectors must be nonblank exact names/codes from property metadata or stored concept properties; qualifier leaves use its qualifier catalog, even inside All/Any/No. Unknown selectors return HTTP 400 with available codes/names. Literal targets are optional; omitted/null qualifiers add no restriction. |
| `HasSynonym` | Matches concepts with a synonym whose name, and optionally source, term type, and sub-source, match on the same synonym entry. Searches the remodeled `synonyms` list. The name is compared to the synonym's `normName`, after normalizing it the same way (`ConceptUtils.normalize`), so matching ignores case and punctuation; the other fields are compared exactly. Combine nodes with the concept-level `And`/`Or`/`Not`; OR or NOT between fields of one synonym isn't supported yet. |
| `QualifierCondition` | A condition on one property entry's qualifiers, checked inside `HasProperty`'s nested query on that entry. `AllQualifiers`, `AnyQualifiers`, and `NoQualifiers` combine conditions (`bool` `must`, `should`, `must_not`). They're separate from the concept-level `And`/`Or`/`Not`, which combine sets of concepts and so can't keep qualifiers on one entry; the Javadoc explains the choice and the generic alternative. |
| `PropertyQualifier` | The leaf `QualifierCondition`: a qualifier a `HasProperty` property must have, a type name or code, optionally with a value, compared exactly on one qualifier entry of that same property. Built into the property's nested query, not run as a separate search, because a separate search can only say which concepts have the qualifier, not which property it's on. Remodeled qualifiers (a synonym's source, a definition's source, map fields) aren't property qualifiers. |
| `MatchAnyOf` | The package-private leaf nodes are built from: a field equal to any of a set of values, as one `terms` query (case sensitive, whole value). OpenSearch enforces the index's configured terms limit. |
| `NameOrCodeMatch` | Package-private. A name field or a code field equal to any of a set of names or codes: two `MatchAnyOf`s, either one enough. Used for a relationship's type and target, a property's or qualifier's type, and the hierarchy targets. |
| `HasHierarchyRelative` | Base type for hierarchy nodes. The targets are the concepts whose name or code is `target`. When the concept's own fields can't answer the query yet, it looks up the target codes first (`fetchTargetCodes`), then, for each terminology version, matches the targets' relatives only in that terminology's index (see [Hierarchy queries](#hierarchy-queries)). Handles `maxLevel` (shortest distance, at least 1). Subclasses implement `fetchRelativesQuery`. A target that matches no concept matches nothing. |
| `HasAncestor` | Matches concepts below the targets, optionally within `maxLevel` levels, and the targets themselves. `ancestors` holds codes only, so it always looks up the target codes first. It then matches with one query on `ancestors` (or `ancestorDepths` with `maxLevel`). Convenience constructors take a code. |
| `HasDescendant` | The upward counterpart: matches concepts above the targets, optionally within `maxLevel` levels, and the targets themselves. Without `maxLevel` it's one query on the concept's stored `descendants` names and codes. With `maxLevel` it looks up the target codes and reads their stored paths to root (`StoredPaths`). |
| `RawBoolQueries` | The raw `bool` combining helpers (`getAllOfQuery`, `getAnyOfQuery`, `getMatchNothingQuery`) used until the logical operator nodes land; each maps onto `And`, `Or`, or `Not`. |
| `And`, `Or`, `Not` | Logical queries. They hold child `EvsQuery` nodes instead of names, codes, and values, and forward validation recursively. See [Logical queries](#logical-queries). |

## Term searches

A term search is a whole concept-level search, not a comparison on one field. Each mirrors the
legacy `GET /concept/search` with the matching `type`, using the same `OpenSearchServiceImpl`
query, so matches correspond to the legacy endpoint; stable tie ordering may differ:

| Node | Legacy `type` | Finds concepts whose name, code, or synonym… | Built by |
|---|---|---|---|
| `Exact` | `match` | is the term (normalized names, uppercased code) | `getMatchQuery(term, false)` |
| `StartsWith` | `startsWith` | starts with the term | `getMatchQuery(term, true)` |
| `Contains` | `contains` | contains the term's words | `getContainsQuery(criteria, term, false, false)` |
| `Fuzzy` | `fuzzy` | contains the term's words, allowing a typo per word | `getContainsQuery(criteria, term, true, false)` |

There's no case-insensitive, prefix, fuzzy, or contains match on a single field. The field nodes
compare their names, codes, and values exactly; to search by part of a name, use a term search and
combine it with the field nodes:

```java
final EvsQuery query =
    new And(List.of(new Contains("melanoma"), new HasRole("R101", "C12470")));
final SearchHits<Concept> hits = query.fetchConcepts(operations, terminologies, pageable, include);
```

### Choosing a field

Exact matching (`MatchAnyOf`, a `terms` query) compares whole values only on `Keyword` fields. On
an analyzed `Text` field such as `name` or a relationship's `relatedName`, OpenSearch stores
lowercased tokens, so a value is compared to individual words instead of the full value.

Today **no field stores concept or synonym names in their original case**:

- `name` and `synonyms.name` are `Text`, so they're tokenized and lowercased.
- `normName` and `synonyms.normName` are `Keyword`, but `ConceptUtils.normalize` lowercases them
  and strips punctuation first, so a value compared to them must be normalized the same way (as
  `HasSynonym` does).

Relationship target names have a `relatedName.keyword` subfield for full, case-sensitive
matching. All four `HasRelationship` nodes use it, while retaining the analyzed text field for
other searches. Existing indexes need the mapping update and backfill in
root `OPENSEARCH.md` before deploying this query.
Concept and synonym names would need their own keyword subfields for the same behavior.

Fields under `synonyms`, `definitions`, and `properties` are nested. Queries on them must be
wrapped in a `nestedQuery`, which is a natural job for a future `In` composite. Like
`HasRelationship`, it would own the list's field paths and take a value for each part of an entry.

## Logical queries

| Class | Matches when… | OpenSearch query |
|---|---|---|
| `And` | every child matches. No children matches everything. | `bool` with each child in `must` |
| `Or` | at least one child matches. No children matches **nothing**, so an empty list of alternatives (e.g. a dependency that found no concepts) doesn't widen a search to everything. | `bool` with each child in `should`, `minimum_should_match: 1`; `must_not: match_all` when empty |
| `Not` | the child doesn't match, including when the child's field is missing. Adds nothing to the score. | `bool` with `filter: match_all` and the child in `must_not` |

### Child inputs and tests

`And` and `Or` require a non-null `children` array containing non-null queries; `Not` requires a
non-null `child` query. Omission and explicit JSON null both bind to Java null. Getters preserve
that value so validation does not depend on whether the query has already been inspected. Empty
arrays remain valid and are always serialized: dropping `children: []` would turn a valid constant
query into an invalid missing-field request. Whitespace strings are not normalized into null.

The logical-node suites keep representation, rejection, and matching products separate:

- The existing combined `JsonStringDeserializationTests` suite proves omitted/null equivalence,
  rejects malformed child shapes, and pins round-trip JSON shapes, including empty arrays. Endpoint
  tests then use one null representative rather than repeating both representations in every tree.
- Forwarding is checked through parameterized endpoint requests. Fourteen fixed `(node, expected
  codes)` fixtures cover every public leaf type plus a valid nonmatching Exact. Fourteen ordered
  cyclic pairs put every fixture in both child positions: And/Or × 14 pairs = 28 requests, plus
  Not × 14 fixtures = 14 requests. No standalone logical-node unit suite or shared input class is
  needed.
- `SearchControllerLogicalQueryInputValidationTests` contains only rejected requests: required
  children, cascaded constraints, nested unknown selectors, malformed binding, and depth precedence
  with the deepest child in either sibling position.
- `SearchControllerLogicalQueryBehaviorTests` contains only valid requests: the 42-case matrix,
  32 focused expression cases, and two scoring cases. Each leaf's expected code set is literal and
  independently reviewed from NCIt 25.12e source within a fixed 13-concept universe. Java
  `HashSet.retainAll`, `addAll`, and `removeAll` derive compound intersections, unions, and
  complements from those fixed sets; endpoint results never supply oracle inputs. Requests retrieve
  the entire bounded universe, including witnesses outside both operands. HasAncestor, HasAssociation,
  and StartsWith fixtures cover all eight truth assignments for the three-operand laws. Equality
  means matching-set equality; scores have separate assertions because negation discards scores.

[Complete leaf sets, source provenance, and matrix](../../../../../../../../../src/test/resources/query-expectations/logical-ncit.md)

## Sorting

Nodes don't sort; `fetchConcepts` applies stable ordering to the results: `_score` descending,
`_index` ascending, then `code` ascending. Term searches rank by relevance as the legacy search
does, and nodes that only filter give every match the same score. The index and code sorts break
ties deterministically.

To order results another way, build the search yourself around the node's query and add sorts with
the OpenSearch library:

```java
final NativeSearchQuery search =
    new NativeSearchQueryBuilder()
        .withQuery(query.fetchOpenSearchQuery(operations, terminologies))
        .withSorts(SortBuilders.fieldSort("code").order(SortOrder.ASC))
        .withPageable(pageable)
        .build();
final SearchHits<Concept> hits =
    operations.search(
        search, Concept.class, TerminologyUtils.getIndexCoordinates(terminologies));
```

`fetchConcepts` and [Typeahead](#typeahead-not-a-node) apply sorts at the search level; nodes
themselves don't sort.

## Typeahead (not a node)

`gov.nih.nci.evs.api.service.Typeahead` is the search behind `GET /concept/typeahead`. It isn't an
`EvsQuery` and can't be nested in a tree: it returns suggestions, ranked best first, not every
match, and it applies its own sorts. `getOpenSearchQuery()` returns its query,
`getSearch(page, include)` returns the whole request with its sorts (and highlights) attached, and
`fetchConcepts(operations, terminologies, page, include)` runs it.

It builds its OpenSearch query directly: preferred names with a `bool_prefix` `multi_match` over
`name.search_as_you_type` and its `._2gram` / `._3gram` subfields (every typed word, in any order,
only the last one partial, ignoring case), and codes case sensitively with `term` (whole code) and
`prefix` (partial code) on `code`, leaving out concepts with `active: false`. Its sorts put matches
into tiers (a whole typed code, then name matches, then code-only matches), rank general concepts
with short names first within a tier, and break ties by terminology (`_index`), then `code`. It
ranks on the `descendantCount` field stored at load time, falling back to counting
`descendants.leaf` on indexes loaded before that field existed. The count is the size of the stored
`descendants`, so the SNOMED root (`138875005`), whose descendants the loader skips, has a count of
0 and ranks like a leaf.

`Typeahead.getHasWordsToComplete(term)` says whether a term has anything to complete; the
constructor rejects terms that don't, and the endpoint returns an empty list for them. The
endpoint's `total` stops at 10,000 (OpenSearch's default count limit): typeahead doesn't page, so
unlike search it doesn't run a second query for the exact count.
`SearchControllerTypeaheadTests.testTypeaheadTotalCapsAtCountedHitLimit` pins this.

Highlighting is optional: the endpoint takes an `include` parameter like search (default
`minimal`). With `include=minimal,highlights`, the endpoint returns OpenSearch's highlight of each
suggestion's name (or of its code, if only the code matched). OpenSearch marks whole words: `lung
ca` gives `<em>Lung</em> <em>Carcinoma</em>`. Typeahead highlights the main `name` field with a
`match_bool_prefix` highlight query, because highlighting the `search_as_you_type` subfield it
matched never marks the partial last word (and the nodes' highlight fields, listed in
`EvsQuery.HIGHLIGHTED_FIELDS`, don't include `name`'s subfields). `TypeaheadTest` lesson 10,
`SearchControllerTypeaheadTests.testTypeaheadNameMatchHighlightsTypedWords`,
`...testTypeaheadCodeMatchHighlightsCode`, `...testTypeaheadEndpointDefaultIncludeReturnsNoHighlights`,
and `...testTypeaheadEndpointHighlightsIncludeReturnsHighlights` pin this.

## Relationships

The query endpoint invokes one polymorphic `EvsQuery.validate(Terminology, OpensearchQueryService)` hook per
searched terminology. A relationship node requests its own catalog: roles for HasRole and
HasInverseRole, associations for HasAssociation and HasInverseAssociation. Unknown selectors keep
their existing HTTP 400 errors. Nodes without a selector-specific rule do not fetch catalogs.
Each node receives the terminology and existing query service directly, then fetches only the
metadata required by its own validation rules. Logical operators forward this hook to their children.

**Roles and associations share one node.** A concept's `roles` and `associations` are both lists of
entries pairing a type (name and code) with a related concept's code and name, so `HasRelationship` searches
either. It's abstract: each subclass says which list it searches by overriding
`getRelationshipListFieldName()`; `HasRole` returns `roles`, `HasInverseRole` returns `inverseRoles`,
`HasAssociation` returns `associations`, and `HasInverseAssociation` returns `inverseAssociations`.
`HasRelationship` owns the list, the nested query on it, and which entry fields it compares
(`type` and `code`; `relatedName` and `relatedCode`), with the list's name in front (`roles.type`,
...). `roles`, `inverseRoles`, `associations`, and `inverseAssociations` are all mapped as nested.

**Direction is a list, not a flag.** An `inverseAssociations` entry mirrors another concept's
association: same type, with that other concept as the related concept. So
`HasInverseAssociation` is the same search on a different list, and its target is the
association's source. "The subsets Cutaneous Melanoma is in" is
`new HasInverseAssociation("Concept_In_Subset", "C01")`. A subset
concept holds one inverse entry per member (about 32,000 for the CDISC Terminology), past
OpenSearch's default of 10,000 nested entries per document, so indexes are created with a higher
`index.mapping.nested_objects.limit`.

**The type and the target are names or codes.** Each is compared exactly to both the entry's
name and its code, so the caller doesn't name the entry's fields:
`new HasRole("Disease_Has_Primary_Anatomic_Site", "C12470")` or `new HasRole("R101")`. The target
name uses `relatedName.keyword`, so its full preferred name and code identify the same target.
Partial words, case changes and extra whitespace do not match. Both are stored on the entry itself,
so no other search runs.

**Targets aren't queries.** Only the logical queries (`And`, `Or`, `Not`) hold other
queries. "Primary site is Skin or anything below Skin" would need the codes below Skin first,
because a role entry only stores its target's code and name; that's left to the caller, who can run
one query and pass its codes back as an `Or` of one node per code.

## Subset membership

`InSubset` is semantic sugar over `HasAssociation`: it reads the membership association types
from the searched terminologies' `subsetMember` metadata instead of requiring callers to supply
an association type. For NCIt, membership is `Concept_In_Subset` (`A8`). It checks associations
stored on the member concept; it does not traverse the subset hierarchy or infer membership.

For example, post this body to `/api/v1/concept/ncit/search` to retrieve members of CDISC SEND
Terminology through the common search service:

```json
{"type": "InSubset", "target": "C77526"}
```

With NCIt's `A8` membership metadata this has the same matching behavior as:

```json
{"type": "HasAssociation", "association": "A8", "target": "C77526"}
```

The required `target` has the same exact, case-sensitive name-or-code matching behavior as
`HasAssociation`. Empty-string and whitespace-only targets intentionally return HTTP 200 with no
members, as they do for `HasAssociation`. An empty subset or unknown target returns no members.
Terminologies without membership metadata contribute no association types; if none of the searched
terminologies defines one, the endpoint returns HTTP 400 with `subsetMember` in the error message.
For example, a valid InSubset body against a loaded terminology without membership support is a
rejected terminology/query combination, distinct from an unknown terminology's HTTP 404.

**CDISC grouper behavior is deliberately excluded.** The legacy subset search and member endpoints
can hide ordinary members of CDISC groupers to present codelists or other groupers. `InSubset`
returns stored members regardless of their names. A separate filter or later extension can provide
that browsing behavior; this node does not change the legacy endpoints.

M1.7 covers the single-subset predicate. Any-of, all-of, and exclusion combinations are deferred to
the logical-node work using `Or`, `And`, and `Not`; no combination options are added to `InSubset`.

## Hierarchy queries

The hierarchy nodes take the target concept's name or code, not an inner query.
They match the targets themselves and everything above or below them, like the REST search by
default: `{"type": "HasAncestor", "target": "C12971"}` is Breast and everything below it. With
`maxLevel`, the targets are still included, e.g. `maxLevel` 1 is the targets and their direct
children (or parents). A target that matches no concept matches nothing.

To leave a code target out, combine with `And` and `Not`:

```json
{"type": "And", "children": [
  {"type": "HasAncestor", "target": "C12971"},
  {"type": "Not", "child": {"type": "Exact", "term": "C12971"}}]}
```

This only works for a code target. A name target matches every concept with that word in its
name, while `Exact` matches a whole name or synonym, so `Not(Exact)` leaves most name targets in.

Some cases can't be answered from the concept's own fields yet, so `HasHierarchyRelative.fetchTargetCodes`
looks the target codes up first, one terminology at a time:

| Node | Without `maxLevel` | With `maxLevel` |
|---|---|---|
| `HasAncestor` | looks up target codes, then `ancestors` | looks up target codes, then `ancestorDepths` tokens |
| `HasDescendant` | one query on `descendants.name` / `descendants.code` | looks up target codes, then `StoredPaths` |

`ancestors` holds codes only, so a name match needs the lookup. `descendants` entries hold names
and codes, but they're mapped as `object`, so an entry's level isn't tied to its code, and the level
is the depth-first discovery depth rather than the shortest distance.

The lookup pages through every matching concept with `search_after`, sorted by code. It reads no
stored documents, which can be very large: each hit's code is its sort value, read from doc values.
The node then matches each terminology's relatives only in that terminology's index, because codes
are only unique within one terminology version.

TODO: remove the lookup once ancestors and descendants are indexed as nested `{code, name, level}`
entries.

#### Why `operations` and `terminologies` are parameters

A static lookup hides which nodes search and makes tests change global state; injecting
`operations` at construction means every tree containing a search needs it just to be built.
Taking it in `fetchOpenSearchQuery` keeps trees plain data, and lets unit tests pass a mock.

The terminologies are passed the same way, as their own parameter. Most nodes only hand them to
their children; the nodes that read them are `fetchConcepts` (which searches their indexes),
`HasHierarchyRelative` (which looks up targets and matches each terminology's relatives in that
terminology's index), and `InSubset` (which reads each terminology's
`subsetMember` metadata). So the same tree can run against any terminologies, and a node can run a
child against different ones.

**Limit:** OpenSearch enforces each target index's `index.max_terms_count` setting when it
executes a `terms` query. The search service translates a terms-limit rejection into
`QueryTooBroadException`, which the query endpoint returns as HTTP 400 with guidance naming request fields, without backend host or index details.
Query building and hierarchy expansion do not impose a separate terms-count cap or truncate codes.
GET `descendantOf` and POST `HasAncestor` clamp `maxLevel` to the maximum distance already stored
in `ancestorDepths` before allocating tokens. A shared Spring singleton caches the aggregation result
by concrete index UUID; each lookup resolves the current UUID so replacing an index refreshes the
bound. Index contents must remain stable while serving searches; mutating an existing index's
hierarchy in place requires restarting the API to clear the cache. No mapping changes or reload
are required. Failed or incomplete aggregations are not cached and do not generate depth tokens.

**Reindex:** `roles`, `inverseRoles`, `associations`, and `inverseAssociations` are nested.
Concept indexes loaded before that mapping need a reindex for `HasRole`, `HasInverseRole`,
`HasAssociation`, `HasInverseAssociation` (and any `HasRelationship`). Each nested entry is its own
hidden document, so NCIt's many associations (e.g. `Concept_In_Subset`) grow the index, and the
inverse lists roughly double that growth.

## Extending

### Adding a term search

To mirror another legacy search `type`, extend `TermSearch` and return the legacy query from
`getTermQuery(escapedTerm)`; `TermSearch` already escapes the term, boosts active concepts, and
ranks by score. Give it a no-arg constructor and a `(term)` constructor, like `Exact`, and register
it in `EvsQuery`'s `@JsonSubTypes` so it can be sent as JSON. For example, `StartsWith`:

```java
/**
 * Finds concepts whose name, synonym, or code starts with the term, like the legacy search type
 * {@code startsWith}.
 */
public class StartsWith extends TermSearch {

  /** Instantiates an empty {@link StartsWith}. */
  public StartsWith() {
    // n/a
  }

  /**
   * Instantiates a {@link StartsWith}.
   *
   * @param term the term to search for
   */
  public StartsWith(final String term) {
    super(term);
  }

  /* see superclass */
  @Override
  protected QueryBuilder getTermQuery(final String escapedTerm) {
    final boolean isPrefix = true;
    return OpenSearchServiceImpl.getMatchQuery(escapedTerm, isPrefix);
  }
}
```

### Adding a composite query

> `And`, `Or`, and `Not` already exist on this branch (see
> [Logical operators](#logical-operators)). This section describes how
> composites work.

Extend `EvsQuery` directly. A composite holds child nodes and combines their builders. It never
needs to know which concrete classes its children are. For example, `And`:

```java
package gov.nih.nci.evs.api.query;

import gov.nih.nci.evs.api.model.Terminology;
import java.util.List;
import org.opensearch.index.query.BoolQueryBuilder;
import org.opensearch.index.query.QueryBuilder;
import org.opensearch.index.query.QueryBuilders;

/** Matches when every child query matches. */
public class And extends EvsQuery {

  /** The child queries. */
  private final List<EvsQuery> children;

  /**
   * Instantiates an {@link And}.
   *
   * @param children the queries that must all match
   */
  public And(final List<EvsQuery> children) {
    this.children = List.copyOf(children);
  }

  /* see superclass */
  @Override
  public QueryBuilder fetchOpenSearchQuery(
      final OpenSearchOperations operations, final List<Terminology> terminologies) {
    final BoolQueryBuilder boolQuery = QueryBuilders.boolQuery();
    for (final EvsQuery child : children) {
      boolQuery.must(child.fetchOpenSearchQuery(operations, terminologies));
    }
    return boolQuery;
  }
}
```

`Or` is the same with `should(...)` and `minimumShouldMatch(1)`. `Not` uses `mustNot(...)`.

Composites nest without any extra code:

```java
final EvsQuery query =
    new And(
        List.of(
            new Fuzzy("melanoma"),
            new Or(List.of(new Exact("C3224"), new StartsWith("blood")))));
```

### Checklist for a new query

1. Name it after what it matches, and document that behavior in the class Javadoc.
2. Build an OpenSearch query in `fetchOpenSearchQuery(operations, terminologies)` (or
   `getTermQuery(escapedTerm)` for a term search). Don't run a search there: only the hierarchy
   nodes do, until the reindex (see [Hierarchy queries](#hierarchy-queries)). A new node holds
   names, codes, and values, not other queries, unless it's a logical query.
3. Escape any characters in the term that are syntax for the OpenSearch query you use (see
   `OpenSearchServiceImpl.escape`, which `TermSearch` applies).
4. Annotate the fields a client must send, e.g. `@NotNull` on a required name or code, `@Min` on a
   bound, `@Valid` on nested queries or qualifier conditions. The query endpoint validates the body
   with `@Valid`, so a missing or out-of-range field is a 400 naming the field, not a 500 when the
   node runs. If the node can match too much to run, throw `QueryTooBroadException`, which the
   endpoint also reports as a 400.
5. Add a test for the node that runs the query against the test index and asserts which concepts
   it finds. Test behavior, not the built `QueryBuilder`.
6. Run `./gradlew spotlessApply`.

### Property and qualifier input domains

`HasProperty.property` must exactly equal a nonblank code or name from the searched terminology's
property metadata or the names/codes stored on its concept property entries. The stored-selector
lookup is cached and paginated, preserving searchable types such as NCIt's loader-generated
`Logical_Definition` even when metadata omits them; no metadata reload is required. Every
`PropertyQualifier.qualifier` must belong to its separate qualifier metadata.
Blank, omitted or null selectors return HTTP 400 with `must not be blank`; unknown selectors return
HTTP 400 naming the selector and terminology and listing available codes/names. All/Any/No validate
every leaf before matching, so valid alternatives and negation cannot hide an invalid selector. The
qualifier catalog is cached per terminology object index, so additional leaves reuse the same backend
read. The public service returns copies before applying include filters to protect the cached catalog.

`QueryValidation` shares the sorted code/name lookup and available-choice message formatting across
properties, qualifiers, roles and associations. Each node chooses its own catalog and validation
rules; the domain-specific exception classes retain their existing messages, including additional
stored property selectors.

Property and qualifier targets remain literal strings, including empty, blank and unknown values.
They match complete values with case preserved; accepted nonmatches return HTTP 200 with an empty
page. Omitted/null targets allow any value. Omitted/null outer qualifiers impose no restriction.
All/Any require non-null lists with non-null conditions; No requires a condition. Empty All matches
every otherwise eligible property entry; empty Any matches none. These are qualifier conditions,
not the concept-level And/Or/Not operators.

[HasProperty coverage and reviewed NCIt fixtures](../../../../../../../../../docs/has-property-test-coverage.md)

Catalog validation follows the same polymorphic hook through both concept-level logical operators
and qualifier-condition trees. Shared include, paging and depth behavior remain owned by their
existing suites.
