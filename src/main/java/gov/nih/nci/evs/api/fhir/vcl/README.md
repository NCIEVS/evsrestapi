# VCL Hierarchy Search (FHIR R5)

The FHIR R5 `ValueSet/$expand` operation accepts a
[ValueSet Compose Language (VCL)](https://build.fhir.org/ig/FHIR/ig-guidance/vcl.html) expression
as an implicit value set URL. VCL is a short text form of a FHIR `ValueSet.compose`, so a client
can ask "Melanoma and everything below it" in one line instead of building a compose resource.

This package parses the expression; `fhir/R5/VclComposeConverterR5` turns it into a compose, and the
existing R5 expand code expands it. Every example below was run against NCIt 25.12e. Each one is
also covered by `FhirR5ValueSetExpandVclBehaviorTests`.

## The URL

```text
http://fhir.org/VCL?v1=<VCL expression>
```

Send it as the `url` parameter of `ValueSet/$expand`, by GET or POST. Other `url` values are
unchanged, including the 405 for POST.

### GET

```bash
curl -G "$API_URL/fhir/r5/ValueSet/\$expand" \
  --data-urlencode "url=http://fhir.org/VCL?v1=(http://ncicb.nci.nih.gov/xml/owl/EVS/Thesaurus.owl)concept<<C3224" \
  --data-urlencode "count=10"
```

`--data-urlencode` encodes the whole `url` value once, which is enough for these expressions. The
VCL spec also lets a client percent-encode the expression inside the URL before encoding the `url`
parameter. The server decodes the expression once more, so both forms give the same answer. In the
expression itself, `+` is a literal plus. If you encode it yourself, write a space as `%20`.

### POST

```bash
curl -X POST "$API_URL/fhir/r5/ValueSet/\$expand" -H "Content-Type: application/fhir+json" -d '{
  "resourceType": "Parameters",
  "parameter": [
    {"name": "url", "valueUri": "http://fhir.org/VCL?v1=(http://ncicb.nci.nih.gov/xml/owl/EVS/Thesaurus.owl)concept<<C3224"},
    {"name": "count", "valueInteger": 10}
  ]
}'
```

The usual `$expand` parameters (`count`, `offset`, `filter`, `activeOnly`, `includeDesignations`,
`includeDefinition`) work as they do for a compose.

## The code system

Every expression names its code system in brackets in front of it: the terminology's FHIR URI,
optionally with `|version`.

```text
(http://ncicb.nci.nih.gov/xml/owl/EVS/Thesaurus.owl)concept<<C3224          newest loaded NCIt
(http://ncicb.nci.nih.gov/xml/owl/EVS/Thesaurus.owl|25.12e)concept<<C3224   NCIt 25.12e
```

- **No version:** the newest loaded version of that system is used.
- **A version:** that loaded version is used. A version that isn't loaded finds nothing.
- **A bracketed group:** the system in front of it applies to everything inside, e.g.
  `(uri)(concept<<A;concept<<B)`. A system in front of one operand applies to that operand only.
- **No system:** HTTP 400.
- **A system that isn't loaded:** HTTP 400,
  `system: 'http://example.org/foo' isn't a code system of this server`.

`GET /fhir/r5/CodeSystem` lists each terminology's URI.

## Hierarchy expressions and their JSON equivalents

The same questions can be asked with the JSON concept search (`POST
/api/v1/concept/ncit/search`, see the query package README). Melanoma (C3224) has 19 children,
parents Malignant Neoplasm (C9305) and Melanocytic Neoplasm (C7058), and 7 ancestors.

| VCL (after the system) | Means | NCIt 25.12e | JSON search |
|---|---|---:|---|
| `concept<<C3224` | Melanoma and everything below it | 308 | `{"type": "HasAncestor", "target": "C3224"}`, 308 |
| `concept<C3224` | everything below Melanoma, not Melanoma | 307 | `HasAncestor` above, without the target |
| `concept<!C3224` | Melanoma's children | 19 | `{"type": "HasAncestor", "target": "C3224", "maxLevel": 1}` is these plus Melanoma, 20 |
| `concept>>C3224` | Melanoma and everything above it | 8 | `{"type": "HasDescendant", "target": "C3224"}`, 8 |
| `child=C3224` | Melanoma's parents: concepts that have Melanoma as a child | 2 | `{"type": "HasDescendant", "target": "C3224", "maxLevel": 1}` is these plus Melanoma, 3 |
| `parent=C3224` | Melanoma's children: concepts that have Melanoma as a parent | 19 | as `concept<!C3224` |
| `C3224` | Melanoma only | 1 | `{"type": "Exact", "term": "C3224"}` |

VCL has no symbol for "direct parents", so `child=C3224` asks the question the other way round.

### Combining

| VCL (after the system) | Means | NCIt 25.12e |
|---|---|---:|
| `(concept<<C3224;concept<<C4872)` | either tree: Melanoma's or Breast Carcinoma's | 632 |
| `(concept<<C3224,concept>>C3510)` | concepts in both: below Melanoma and above Cutaneous Melanoma | 2 (C3224, C3510) |
| `(concept<<C3224,concept~<<C3802)` | Melanoma's tree without Amelanotic Melanoma's | 305 |
| `(concept<<C4872 - concept<<C5214)` | Breast Carcinoma's tree without Ductal Breast Carcinoma's | 122 |
| `C3224;(http://www.nlm.nih.gov/research/umls/umlssemnet.owl)T001` | a code from each of two systems | 2 |

`;` is "or", `,` is "and", and `-` removes the right side from the left side. Use brackets to group,
or put spaces around `-`: codes may contain dashes (`LA10533-0` is one LOINC code), so `A-B` without
spaces can read as a single code.

## What's supported

| Form | Supported |
|---|---|
| `concept<<X`, `concept<X`, `concept<!X`, `concept>>X` | yes |
| `concept~<<X` | only joined with `,` to a filter that finds concepts, e.g. `concept<<A,concept~<<B` |
| `child=X`, `parent=X` | yes |
| a single code | yes |
| `;` | yes, across systems too |
| `,` | filters on one system only, not codes or bracketed groups |
| `-` | once, around the whole expression |
| `concept!!<X`, regex `/`, `?`, `=` on other properties, `*`, `^`, `{...}`, `.` | no: HTTP 400 `not-supported` |

Codes are matched exactly. A name such as `concept<<Melanoma`, or an unknown code, finds nothing
(HTTP 200, empty).

## Errors

| Problem | HTTP | OperationOutcome code | Example message |
|---|---|---|---|
| Not valid VCL | 400 | `invalid` | `invalid VCL: missing a code at the end of the expression (at position 61)` |
| No code system | 400 | `invalid` | `no code system is given for 'concept<<C3224'; write one in brackets in front of it, e.g. (uri)concept<<C3224` |
| Code system not loaded | 400 | `not-found` | `system: 'http://example.org/foo' isn't a code system of this server` |
| Valid VCL that isn't supported | 400 | `not-supported` | `'concept!!<C3224' isn't supported; supported filters are concept<<X, concept<X, concept<!X, concept>>X, concept~<<X, child=X and parent=X` |
| Unknown code | 200 | | empty expansion |

## Code map

| Class | Role |
|---|---|
| `VclUrl` | Recognizes `http://fhir.org/VCL?v1=` and decodes the expression once |
| `VclParser` | Parses the expression with the ANTLR grammar `src/main/antlr/.../VCL.g4` |
| `VclTreeBuilder` | Builds the `VclExpression` tree and passes each `(system)` down to its operands |
| `VclExpression` | The tree: `Code`, `Filter`, `AllOf` (`,`), `AnyOf` (`;`), `Excluding` (`-`) |
| `fhir/R5/VclComposeConverterR5` | Turns the tree into a compose and fills in the newest loaded versions |
| `fhir/R5/ValueSetProviderR5` | `expandImplicit` sends VCL URLs to the converter, then to the existing compose expansion |
