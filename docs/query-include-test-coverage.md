# Query include behavior coverage

Independent draft #563 targets develop-mcp, with no dependency on the four relationship PRs. Skills source: elijahsimkin/claude-skills main c1a76c336048c576deb22de4c7c8dcb663956f15; behavior-matrix and its interaction-analysis recipe were freshly read.

The complete selected product is `{"ncit_25.12e"} × {"minimal", "summary", "full", "*"}`: four cases. The query is fixed to Exact(C4872), page size 10, with the offset omitted/defaulting to zero. Required/excluded field lists are dependent expectations, not independent inputs. All four cases passed in the preceding independent verification. No application tests were rerun for this diagram update.

`SearchControllerQueryResponseBehaviorTests.testIncludeReturnsExpectedConceptFields` asserts exactly C4872, nonempty arrays for required fields, absence of excluded fields and no raw highlights. A populated witness makes these selected projections observable. Absent/null/empty property-state completeness is not established. The inspected EvsQuery path supplies relationship matching and source filtering separately, but no global independence from all paging/backend resource effects is asserted. Keeping shared includes separate is the user's approved scope.

[Tests](../src/test/java/gov/nih/nci/evs/api/controller/SearchControllerQueryResponseBehaviorTests.java) · [Mermaid source](query-include-behavior-coverage.mmd)

```mermaid
%% Skills: elijahsimkin/claude-skills main c1a76c336048c576deb22de4c7c8dcb663956f15
%% Application: dea0d472ddd98548ebc9b039745fa1f40b8f98de; approved scope and cases unchanged.
%%{init: {'theme':'neutral','flowchart':{'htmlLabels':true,'nodeSpacing':24,'rankSpacing':40},'themeVariables':{'fontSize':'15px'}}}%%
flowchart LR
  E["SearchController.search<br/>POST /api/v1/concept/{terminology}/search<br/>Separate shared response behavior · draft #563 → develop-mcp"]
  P["Selected inputs: terminology × include<br/>{&quot;ncit_25.12e&quot;} × {&quot;minimal&quot;, &quot;summary&quot;, &quot;full&quot;, &quot;*&quot;}<br/>1 × 4 = 4 complete selected cases<br/>Fixed Exact(C4872), size10, offset default0"]
  E --> P
  I1["include = &quot;minimal&quot;<br/>Source-filtered response projection"]
  P --> I1
  I1C["Required populated arrays: []<br/>Excluded fields: [&quot;roles&quot;, &quot;synonyms&quot;, &quot;definitions&quot;, &quot;properties&quot;, &quot;children&quot;, &quot;parents&quot;, &quot;associations&quot;, &quot;inverseAssociations&quot;, &quot;inverseRoles&quot;, &quot;maps&quot;, &quot;history&quot;, &quot;disjointWith&quot;, &quot;subsetLink&quot;, &quot;mapsetLink&quot;, &quot;paths&quot;, &quot;ancestors&quot;, &quot;descendants&quot;, &quot;extensions&quot;]<br/>These lists are dependent expected data"]
  I1 --> I1C
  I2["include = &quot;summary&quot;<br/>Source-filtered response projection"]
  P --> I2
  I2C["Required populated arrays: [&quot;synonyms&quot;]<br/>Excluded fields: [&quot;roles&quot;, &quot;children&quot;, &quot;parents&quot;, &quot;associations&quot;, &quot;inverseAssociations&quot;, &quot;inverseRoles&quot;, &quot;maps&quot;, &quot;history&quot;, &quot;disjointWith&quot;, &quot;subsetLink&quot;, &quot;mapsetLink&quot;, &quot;paths&quot;, &quot;ancestors&quot;, &quot;descendants&quot;, &quot;extensions&quot;]<br/>These lists are dependent expected data"]
  I2 --> I2C
  I3["include = &quot;full&quot;<br/>Source-filtered response projection"]
  P --> I3
  I3C["Required populated arrays: [&quot;roles&quot;, &quot;synonyms&quot;]<br/>Excluded fields: [&quot;ancestors&quot;, &quot;descendants&quot;, &quot;paths&quot;, &quot;extensions&quot;]<br/>These lists are dependent expected data"]
  I3 --> I3C
  I4["include = &quot;*&quot;<br/>Source-filtered response projection"]
  P --> I4
  I4C["Required populated arrays: [&quot;roles&quot;, &quot;synonyms&quot;, &quot;ancestors&quot;]<br/>Excluded fields: []<br/>These lists are dependent expected data"]
  I4 --> I4C
  T["SearchControllerQueryResponseBehaviorTests<br/>testIncludeReturnsExpectedConceptFields<br/>✓ explicit · endpoint · 4 cases<br/>Exactly C4872; required arrays nonempty; excluded fields absent<br/>Raw highlights absent for each selected include value"]
  I1C --> T
  I2C --> T
  I3C --> T
  I4C --> T
  L["Predicate/source-filter paths are separate in EvsQuery.fetchConcepts.<br/>This fixture exposes selected projection fields; it is not proof of all data states.<br/>No global independence from paging/backend resource behavior is asserted.<br/>Crosses with node and paging cases stay omitted under user-approved test scope."]
  classDef happy fill:#E1F5EE,stroke:#0F6E56,color:#085041;
  classDef unhappy fill:#FAECE7,stroke:#993C1D,color:#712B13;
  class I1,I1C,I2,I2C,I3,I3C,I4,I4C,T happy;
```
