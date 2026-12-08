package gov.nih.nci.evs.api.controller;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** SERVICE validation must inspect nested graph expressions without querying any endpoint. */
class SparqlServiceValidationTest {

  @ParameterizedTest
  @ValueSource(
      strings = {
        "SELECT * WHERE { SERVICE <http://example.org/> { ?s ?p ?o } }",
        "SELECT * WHERE { SERVICE SILENT <http://example.org/> { ?s ?p ?o } }",
        "SELECT * WHERE { VALUES ?endpoint { <http://example.org/> } SERVICE ?endpoint { ?s ?p ?o }"
            + " }",
        "SELECT * WHERE { { SELECT * WHERE { SERVICE <http://example.org/> { ?s ?p ?o } } } }",
        "SELECT * WHERE { ?s ?p ?o FILTER EXISTS { SERVICE <http://example.org/> { ?s ?p ?o } } }",
        "SELECT * WHERE { ?s ?p ?o FILTER NOT EXISTS { SERVICE <http://example.org/> { ?s ?p ?o } }"
            + " }",
        "SELECT * WHERE { ?s ?p ?o FILTER (true && EXISTS { SERVICE <http://example.org/> { ?s ?p"
            + " ?o } }) }",
        "SELECT * WHERE { BIND (EXISTS { SERVICE <http://example.org/> { ?s ?p ?o } } AS ?found) }",
        "SELECT (EXISTS { SERVICE <http://example.org/> { ?s ?p ?o } } AS ?found) WHERE { ?s ?p ?o"
            + " }",
        "SELECT ?s WHERE { ?s ?p ?o } GROUP BY ?s HAVING (EXISTS { SERVICE <http://example.org/> {"
            + " ?s ?p ?o } })",
        "SELECT * WHERE { ?s ?p ?o } ORDER BY (EXISTS { SERVICE <http://example.org/> { ?s ?p ?o }"
            + " })",
        "SELECT * WHERE { ?s ?p ?o OPTIONAL { SERVICE <http://example.org/> { ?s ?p ?o } } }",
        "SELECT * WHERE { ?s ?p ?o MINUS { SERVICE <http://example.org/> { ?s ?p ?o } } }",
        "SELECT (SUM(IF(EXISTS { SERVICE <http://example.org/> { ?s ?p ?o } }, 1, 0)) AS ?count)"
            + " WHERE { ?s ?p ?o }",
        "SELECT ?found WHERE { ?s ?p ?o } GROUP BY (EXISTS { SERVICE <http://example.org/> { ?s ?p"
            + " ?o } } AS ?found)"
      })
  void detectsServiceInGraphPatternsAndExpressions(final String query) {
    assertTrue(SearchController.containsService(query), query);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "SELECT * WHERE { ?s ?p ?o } LIMIT 1",
        "SELECT * WHERE { ?s ?p \"SERVICE\" . # SERVICE <http://example.org/>\n }",
        "SELECT * WHERE { ?s ?p <http://example.org/SERVICE> }",
        "SELECT * WHERE { ?s ?p ?service }",
        "SELECT * WHERE { ?s ?p ?o FILTER EXISTS { ?s ?p ?o } }",
        "SELECT (EXISTS { ?s ?p ?o } AS ?found) WHERE { ?s ?p ?o }",
        "SELECT (COUNT(?service) AS ?count) WHERE { ?s ?p ?service }",
        "SELECT (COUNT(*) AS ?count) WHERE { ?s ?p ?o }"
      })
  void permitsQueriesWithoutAServiceClause(final String query) {
    assertFalse(SearchController.containsService(query), query);
  }
}
