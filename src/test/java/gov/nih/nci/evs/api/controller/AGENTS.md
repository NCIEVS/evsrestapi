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

## Shared query-test infrastructure

- Node behavior/validation suites reuse AbstractSearchControllerQueryNodeTests for actual MVC
  execution, terminology/access setup, release/witness guards and fixed expected-page comparisons.
- QueryNodeTestData contains only reviewed release/witness metadata and the ExpectedPage value type.
  QueryTestTerminology supplies actual NCIt / genuine-license MedDRA conditions directly; shared
  infrastructure must not import include fixtures, include models or include-specific assertions.
- Keep literal input domains and fixed expected pages beside the behavior test. Each cross product
  supplies its expected page explicitly; do not reconstruct answers from the query under test.
- Read src/test/resources/query-expectations/AGENTS.md before changing reviewed data or credentials.

## Shared include suite

- SearchControllerQueryIncludeTests and AbstractSearchControllerQueryIncludeTests own include
  parameterization, evidence selection and overridable inclusion/exclusion checks.
- QueryNodeIncludeData / NcitQueryIncludeExpectations contain the fixed NCIt projection evidence
  and node examples. Every registered node needs an example; document unavailable evidence.
- Keep include-only types out of shared query infrastructure and association behavior suites.
