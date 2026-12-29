# Changelog
All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](http://keepachangelog.com/en/1.0.0/)
and this project adheres to [Semantic Versioning](http://semver.org/spec/v2.0.0.html).

## [2.6.0.RELEASE] - 2027-MM-DD
### Added
- Hierarchy-constrained search: `descendantOf`, `notDescendantOf`, `ancestorOf`, `maxLevel`, and
  `includeSelf` parameters on concept search endpoints (including SPARQL-filtered search), so
  results can be restricted to a hierarchy branch on the server with exact totals and paging
- Concepts are indexed with `ancestors` and `ancestorDepths` fields, and terminology metadata
  records `hierarchyFields` when they are present. Terminologies must be reindexed for
  hierarchy search
- FHIR R5 `ValueSet/$expand` expands VCL implicit value set URLs
  (`url=http://fhir.org/VCL?v1=<expression>`) by GET and POST, for hierarchy expressions such as
  `(http://ncicb.nci.nih.gov/xml/owl/EVS/Thesaurus.owl)concept<<C3224`. A code system without a
  version uses the newest loaded version; an unknown code system, invalid VCL or an unsupported
  construct returns HTTP 400. See [the VCL README](src/main/java/gov/nih/nci/evs/api/fhir/vcl/README.md).
  POST with a non-VCL `url` still returns 405
### Changed
- FHIR R5 `ValueSet/$expand` compose: several concept filters in one include or exclude now must
  all hold, as the FHIR spec requires; previously their matches were combined. `child = X` and
  `parent = X` filters now find X's parents or children, alone or narrowing other filters;
  previously they matched nothing. An include or exclude `version` naming a loaded release now uses
  that release; previously only the first loaded release of a system could match
- `HasInverseAssociation` now returns HTTP 400 for unknown, misspelled, differently cased, blank or
  padded association selectors instead of HTTP 200 with empty results. Selectors must exactly
  match an association code or name in the searched terminology's metadata; unknown-selector
  errors list the valid codes and names. Nonmatching target strings remain valid and return
  HTTP 200 with empty results. This behavior change affects API clients, including MCP integrations.
- Direct `HasProperty` requests now reject blank, unknown, misspelled, differently cased and
  padded property or qualifier selectors with HTTP 400. Previously these executed with HTTP 200:
  invalid positive conditions usually matched nothing, while alternatives or negation could retain
  or broaden matches. Property selectors must match property metadata or names/codes stored on concept
  property entries; searchable types absent from metadata, including `Logical_Definition`, remain
  supported without a reload. Qualifier selectors must match the terminology's qualifier catalog.
  Blank/omitted/null selectors report `must not be blank`; unknown-selector errors list available codes and names.
  Qualifier All/Any/No validate every leaf. API and direct MCP callers see these new 400s. Literal
  target values and optional target/qualifier matching semantics are unchanged.
- Relationship target names now match complete, case-sensitive preferred names. **Before
  deployment**, add and backfill `relatedName.keyword` in `roles`, `inverseRoles`, `associations`,
  and `inverseAssociations` for every affected concept index, following
  [the mapping/backfill procedure](OPENSEARCH.md#exact-relationship-target-names). Without this
  migration, valid full-name targets silently return HTTP 200 with empty results; code targets
  continue to work.
- `HasRole` now reports `role: must not be blank` for blank, omitted or null role selectors,
  consistently with association validation. These inputs remain HTTP 400 for direct requests;
  nonblank unknown roles retain the catalog error and available-role list. Existing bean-validation
  cascading also rejects blank roles inside composites; recursive catalog validation stays deferred.
- `HasInverseRole` now returns HTTP 400 for unknown or blank role selectors instead of HTTP 200
  with empty results; unknown-selector errors list the valid roles. This behavior change affects
  API clients, including MCP integrations. Omitted or null role selectors remain HTTP 400, with
  the validation message changing from `role: must not be null` to `role: must not be blank`.
- The selector-validation refactor removes recursive `checkRoles` forwarding from `And`, `Or`,
  and `Not`. Nonblank unknown roles inside these operators no longer produce HTTP 400 and instead
  execute under normal composite semantics: `And` can return no matches, `Or` can return its other
  matches, and `Not` can broaden results. Composite selector validation is deferred to the logical
  node work; direct `HasRole` requests still reject unknown role names/codes.
- `HasAssociation` now returns HTTP 400 for unknown, misspelled, differently cased, blank or
  padded association selectors instead of HTTP 200 with empty results. Selectors must exactly
  match an association code or name in the searched terminology's metadata; unknown-selector
  errors list the valid codes and names. Nonmatching target strings remain valid and return
  HTTP 200 with empty results. This behavior change affects API clients, including MCP integrations.

## [2.5.0.RELEASE] - 2026-08-28
### Changed
- Small improvements for handling of NCIM data
- Support version variable interpolation in welcome text so it can be dynamic
- Fix vulnerabilities and bump versions
- Search improvements for "NEC" and "NOS" kinds of situations
- Search improvements for searches that involve boolean words ("and", "or", "not")
- Improve visibility of FHIR endpoints
- More auditing of data indexing runs (in particular calculation of stats)
- Fixes for owl sampling and RRF sampling algorithm
- Performance improvements for indexing of SNOMED and use of file-based map
- Improvements for handling of terminologies with inherently duplicated codes (e.g. HL7V3)
- Other minor bug fixes and test improvements


## [2.4.1.RELEASE] - 2026-05-26
### Changed
- Bug fix for searches with boolean words like "not", "and", and "or"

## [2.4.0.RELEASE] - 2026-04-06
### Changed
- Various minor bug fixes and typo corrections and updates for vulnerabilities
- Improve search result ranking algorithm and handling of shards in deployment servers
- Improve use of schema "hidden" tags on terminology metadata
- Standardize swagger documentation for fromRecord and pageSize parameters
- New REST endpoint to get propertly values (or samples at least)
- Improved use of "audit" data gathered during indexing and system operation
- Improvements to term form handling, in particular implementation of attachments for NCIt
- Implement relationship "group" to support NCIT 'logical definition'
- Improvements to FHIR support for parameters in "find" methods and to support "property" in $lookup/$expand
- Improve recaptcha handling for tests
- Improve handling of weekly/monthly and latest flags when reindexing
- Improve handling of removing stale terminologies when indexing
- Improve testing around data conditions in the test environment, especially with respect to changing versions

## [2.3.0.RELEASE] - 2026-02-20
### Changed
- Various minor bug fixes and typo corrections and updates for vulnerabilities
- FHIR improvements (resource _history, improved parameter support, POST call support for adhoc value sets, set dates properly on ConceptMap)
- On Reindex, handle "updates" to latest versions only once rather than for each terminology one at a time
- Ensure old mapsets get removed on reindex
- Update unit test data to newer versions and update corresponding sampling files
- Address CodeQL, dependabot, and trivy reported vulnerability issues
- Support viewable maps the NCI Thesaurus mappings
- Bring online support for CTCAE6
- Improve term form to support attachments in the style of the CDISC template (and improve error messages)
- Better handling of NPO complex definitions
- Swagger version update

## [2.2.0.RELEASE] - 2025-06-10
### Changed
- Various minor bug fixes and typo corrections and updates for vulnerabilities
- FHIR improvements (improved param support, improved swagger, improved metadata, more tests)
- Improvements to computed childhood neoplasm subsets
- Improved handling of complex definitions
- Improved handling of NCI Thesaurus cumulative history
- Minor swagger improvements

## [2.1.1.RELEASE] - 2025-04-30
### Changed
- Load childhood neoplasm data from a renamed file and include subsetLink data
- Fix the query for deleting mappings when fixing the mapping version.

## [2.1.0.RELEASE] - 2025-03-18
### Added
- Added support for Childhood Malignant Neoplasm Subset.
### Changed
- Various minor bug fixes and typo corrections and updates for vulnerabilities
- Backend migration from Stardog to Apache Jena for data loading and indexing
- Updates to the EVSRESTAPI SDK examples.

## [2.0.0.RELEASE] - 2025-01-28
### Added
- FHIR R5 terminology endpoints for CodeSystem, ValueSet, and ConceptMap
- Added vulnerability scanning
- Added endpoint for URL mapping from terms browser to evs explore
- Add sending email to term form handling
### Changed
- Various minor bug fixes and typo corrections and updates for vulnerabilities
- Upgrade backend to Spring Boot 3 (and J17), Upgrade tests to Junit 5
- FHIR R4 improvements and alignment with spec
- More consistent error handling
- Fixes to swagger
- Improvements to SPARQL query handling
- Improvements to backend handling of "mappings" to use a separate index for mappings

## [1.10.0.RELEASE] - 2024-07-22
### Added
- FHIR R4 terminology endpoints for CodeSystem, ValueSet, and ConceptMap
- Additional search endpoints to support Sparql querying (of rdf-loaded terminologies)
- Support for additional terminologies (both RRF and RDF) and corresponding tests
- Backend support for term form submission
### Changed
- Upgrade to Java17
- Upgrade to Elasticsearch 7.10+
- Improvements to elasticsearch "mappings" for model objects
- More work to factor out configuration info - notably: calculation of "terminology" values and sparql prefixes
- Fix bugs related terminology content

## [1.9.0.RELEASE] - 2024-02-01
### Added
- Added "concept.active" flag
- Implement MedDRA license check
- Implement loading of NCIm "source statistics" data
### Changed
- Improvements to loader scripts for logging and return values
- Changes to support new terminologies (MED-RT, CanMED, CTCAE5, UMLS Semantic Network)
- Fixes to sample testing to properly verify (and fixes to RRF sampling data for hierarchies)
- Cleanup of swagger to align with exactly what data to expose (and reconcile evsrestapi-client-SDK)
- Disable internal metrics recording
- Add stemming to concept indexes/search
- Improvements to handling/versioning of maps (including support for simpler data representation)
- Fix paging bugs

## [1.8.1.RELEASE] - 2023-10-31
### Added
- Swagger update for global header

## [1.8.0.RELEASE] - 2023-05-31
### Added
- Sampling QA for all terminologies loaded into the dev and deploy environments
1.9.0-RC-master- Support for additional RRF terminolologies, including ICD10CM, ICD9CM.
- New mapset endpoints for interacting with cross-terminology mapping data
- Support for loading cross-terminology mapping data sets
- New history endpoints for interacting with terminology history information
- New "history" field of Concept objects to represent individual history elements for a concept
- New subsets endpoints for accessing subset/value set data independenty of the metadata endpoints
- Some endpoints now have a "limit" parameter that causes less information to be loaded and allowing for a "load more later" approach
### Changed
- Metadata for remodeled properties is now being included with information about how it is remodeled.
- Limit page size to 10 for terminologies with license restrictions - to discourage bulk downloading
- Update to swagger libraries and some tuning of documentation
- Various bug fixes to searching, loading of qualifiers with URL values, and subset/member performance

## [1.7.2.RELEASE] - 2023-03-31
### Changed
- Fixed logic of /subsets call to avoid returning Publish_Value_Set=No

## [1.7.1.RELEASE] - 2023-03-15
### Changed
- Fixed performance of content /pathToRoot, /pathFromRoot, and /pathToAncestor calls and added paging params
- Fixed performance of metadata/{terminology}/subsets call to more efficiently return all ncit subsets

## [1.7.0.RELEASE] - 2023-01-13
### Added
- Added an additional "value" parameter that works with "property" and can also work with "term" 
- Added "has terminology hierarchy" info to terminology metadata to allow setting hierarchy links for terms that have a valid hierarchy
- Loading/Indexing of the ChEBI terminology.
- Loading/Indexing of the HGNC terminology.
- Loading/Indexing of the GO terminology.
- Add API endpoint for terminology "welcome text"
- Extended "subset" parameter in search calls to accept a wildcard to indicate any subset
- Support sortBy parameter in search API
- Created a QA harness to leverage the sampling files to perform QA.
### Changed
 - Improvement to role restriction query, it now uses a single query that finds all relevant paths.
 - Added limit on concept code/subtree results for quick retrieval of data by UI while allowing "full" data by default

## [1.6.0.RELEASE] - 2022-05-24
### Added
- Added MetaSourceElasticLoadServiceImpl to support loads of individual terminologies from NCIM data (and in particular starting with MDR)
- Added "uiLabel" to terminology metadata to support human readable (friendly) name for terminologies in EVS Explore

### Changed
- API endpoints and model object fields called "termGroup" or "xxxTermGroup" were renamed to "termType" and "xxxTermType". This represents a breaking change for existing users.
- Improvements to the MetaElasticLoadServiceImpl loader to better manage relationships and relationship qualifiers loaded from NCIM data

## [1.5.0-SNAPSHOT and prior]
### No change log for earlier releases


