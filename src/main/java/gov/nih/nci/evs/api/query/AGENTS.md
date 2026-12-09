# AGENTS.md

## Scope

This package models a concept search as a tree of query nodes (`EvsQuery`). Each node builds its
OpenSearch query in `fetchOpenSearchQuery(operations, terminologies)`; nodes don't hold the
terminologies. Read `README.md` in this package before
adding or changing a node: it covers term searches, field nodes, relationships, hierarchy
queries, and how to add a new node.

## Flat Nodes

- Only the logical nodes (`And`, `Or`, `Not`) hold other `EvsQuery` nodes. Every other node
  holds only plain `String` names, codes, and values, compared exactly against fields stored on the
  concept, e.g. a relationship's `target`. Don't add nodes that nest queries.
- Partial, fuzzy, or case-insensitive matching is only done by the term searches (`Exact`,
  `StartsWith`, `Contains`, `Fuzzy`, subclasses of `TermSearch`), which mirror the legacy
  `GET /concept/search` by calling `OpenSearchServiceImpl.getMatchQuery`/`getContainsQuery`. Don't
  add per-field match modes to the field nodes.
- The hierarchy nodes call the target "target", not "anchor". They look up target codes first
  (`HasHierarchyRelative.fetchTargetCodes`) only until ancestors and descendants are reindexed as nested
  entries. Don't add other searches that run before the main query.
- `StoredPaths` belongs to the reindexing work; leave it as it is. Every index has the ancestor
  fields, so don't add fallbacks for indexes without them.
- Nodes don't sort. `fetchConcepts` sorts by `_score` descending, `_index` ascending, then `code`
  ascending. Callers that want another order can build a search around `fetchOpenSearchQuery` and
  add their own sorts. Don't add sort hooks to nodes.
- Typeahead isn't a node: it's `service/Typeahead`, which ranks suggestions with its own sorts and
  can't be nested in a tree.

## Combining Conditions: Raw OpenSearch For Now

- Queries will eventually be built almost entirely from logical operator nodes (`And`, `Or`,
  `Not`). On the exploratory branch `eas/explore-filters` they're merged in and may be used to
  combine nodes, e.g. in tests. They're still only lightly tested: on other branches, don't add them
  and don't depend on `eas/logical-operators`.
- Until they land, combine conditions inside `fetchOpenSearchQuery` with raw OpenSearch
  (`QueryBuilders.boolQuery()`, `nestedQuery`, `constantScoreQuery`, ...). This code will be
  refactored onto the logical nodes later.
- Build leaf conditions with `MatchAnyOf` (or `NameOrCodeMatch` for a name or code) and call its
  `fetchOpenSearchQuery` instead of writing `termQuery`/`termsQuery` by hand.
- `MatchAnyOf` and `NameOrCodeMatch` are only for building nodes. Don't make them public.
- Keep the raw combining code in small, clearly named helpers, so each maps onto one logical node.

## Tests

- Node tests are being redone with a new approach; the earlier per-node tests were removed.
- `EvsQueryTest` covers what every node shares: the terminology checks and the query depth limit.
