# AGENTS.md

## Scope

This package tests Spring MVC REST controllers, endpoint payload behavior, and terminology sample
coverage.

## MockMvc/SpringBootTest Pattern

- Most controller tests use `@SpringBootTest(webEnvironment = RANDOM_PORT)` and
  `@AutoConfigureMockMvc`.
- Tests commonly exercise the actual Spring context and require the configured test OpenSearch and
  graph data described by the root project docs.
- Keep expected endpoint behavior near the controller being tested; shared terminology sample
  behavior belongs in `SampleTest` and `ConceptSampleTester`.

## Sample Test Pattern

- `SampleTest.java` is a disabled superclass that loads tab-delimited sample fixture files.
- Terminology-specific sample tests extend `SampleTest` and point at files under
  `src/test/resources/samples`.
- Do not duplicate sample parsing logic in individual terminology tests.

## Core Test Files

- `ConceptControllerTests.java`
- `ConceptControllerIncludeTests.java`
- `ConceptControllerExtensionTests.java`
- `SearchControllerTests.java`
- `MetadataControllerTests.java`
- `MetadataControllerIncludeTests.java`
- `SubsetControllerTests.java`
- `MapsetControllerTests.java`
- `HistoryControllerTests.java`
- `TermSuggestionFormControllerTests.java`
- `TermSuggestionFormControllerEmailTests.java`
- `SampleTest.java`

## Test Data Mapping

Controller tests use fixtures from `src/test/resources`, especially `samples`,
`mapsetControllerParamTestSamples`, `historyControllerParamTestSamples`, and `formSamples`.

## Shared query-test requests

- Node suites reuse AbstractSearchControllerQueryNodeTests only for direct MVC requests and fixed
  response assertions. QueryTestTerminology holds explicit versioned request identifiers, expected
  response versions and the credential environment-variable name.
- Endpoint tests must not prefetch terminology metadata/concepts or pre-validate licenses. Send the
  verified inputs and genuine credential header and assert the endpoint's normal response.
- ExpectedPage is a standalone value type. Keep literal input domains and expected pages beside
  the behavior tests; each cross product supplies its expected page explicitly.
- Independently review fixtures against original source data when selecting/updating them. This
  review is provenance work, not runtime preparation or a metadata test before each request.

## Shared include suite

- SearchControllerQueryIncludeTests and AbstractSearchControllerQueryIncludeTests own include
  parameterization, evidence selection and overridable inclusion/exclusion checks.
- QueryNodeIncludeData / NcitQueryIncludeExpectations contain the fixed NCIt projection evidence
  and node examples. Every registered node needs an example; document unavailable evidence.
- Keep include-only types out of shared query infrastructure and association behavior suites.
