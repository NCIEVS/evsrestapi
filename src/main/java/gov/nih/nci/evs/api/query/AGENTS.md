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

## Combining Conditions

- Use `And`, `Or`, and `Not` for concept-level composition. They forward validation to every
  child before matching; don't add controller subtype checks or skip validation for alternatives.
- Keep raw OpenSearch for field-local conditions (`nestedQuery`, `constantScoreQuery`, ...),
  especially conditions that must match the same nested entry. Refactoring existing helpers is
  separate from the logical-node validation work.
- Build leaf conditions with `MatchAnyOf` (or `NameOrCodeMatch` for a name or code) and call its
  `fetchOpenSearchQuery` instead of writing `termQuery`/`termsQuery` by hand.
- `MatchAnyOf` and `NameOrCodeMatch` are only for building nodes. Don't make them public.
- Keep the raw combining code in small, clearly named helpers, so each maps onto one logical node.

## Tests

- Add logical-node binding and representation-equivalence cases to the existing combined
  `JsonStringDeserializationTests` suite; use canonical nulls in downstream rejection products.
  Keep valid empty arrays distinct from null and preserve them in serialization.
- Check logical forwarding through parameterized endpoint requests, including sibling positions
  and mixed nesting. Don't add standalone logical-node unit tests or a logical-query input class.
  Endpoint input tests contain only rejected requests; behavior tests contain only valid queries
  with independent expected matches. Keep expression helpers local to their test suite.
- Logical behavior pairs each valid leaf fixture with literal source-reviewed expected codes in a
  fixed universe. Derive compound oracles with Java set operations on those fixed sets; never run
  child queries or production query builders to generate expectations. Keep fixture pairs and
  operator domains explicit in the parameterized providers.
- `EvsQueryTest` covers what every node shares: the terminology checks and the query depth limit.
