---
name: behavior-matrix
description: Create a behavior matrix of valid input combinations and tests for an endpoint, function, constructor, or other entry point. Use when asked for a behavior matrix or a complete table of parameter interactions and expected behavior.
---

# Behavior matrix

Inspect the entry point and its execution path to find every input that can change observable behavior, including returned values, displayed content, state changes, emitted events or device actions where relevant. Discover valid domains, defaults and cross-input constraints using the relevant parts of `domain-restriction-discovery` when available, an applicable existing handoff, or direct execution-path analysis. A full rejection review is not needed to choose valid behavior cases. Do not use existing tests to decide the matrix scope; use them as evidence after discovering the behavior.

Discover input and data-state domains from the execution path, contracts and documented restrictions, not from the values or states present in a dataset or fixture. An absent example does not make a state invalid or prove it cannot occur; when its validity is not established, retain it as unknown. Inspect data to select representative entities and determine whether proposed cases can observe a behavior, and distinguish those fixture-specific observations from general domain restrictions. If the user explicitly confines the analysis to a fixed dataset, state that scope without treating its contents as a general contract.

Distinguish a field or key that is absent from one that is present with a null value; also distinguish empty and non-empty values when they can behave differently. Name each state precisely and trace its handling and reachability through the execution path. A fixture that contains null values does not establish whether absent keys are possible, and vice versa. Include each valid state that changes behavior; report validity or reachability as unknown when the evidence does not establish it.

Report the documented contract and the runtime-accepted domain separately when they differ or their relationship is unclear. An example that the implementation accepts is evidence of acceptance for that invocation path, not by itself evidence that the contract intends to permit it. Do not silently exclude an accepted value solely because documentation does not mention it: describe the discrepancy, its observable effect and any uncertainty, and include it in the proposed choices when it is a distinct valid behavior. If whether it belongs in the valid behavior domain remains unresolved, ask the user to decide before treating it as excluded or as an established contract guarantee.

Choose input values as follows:

- **Categorical alternatives:** include every valid enum, Boolean or other finite set of meaningful alternatives.
- **Quantitative ranges:** choose representative values, not every integer. For a bounded integer range include minimum, minimum + 1, a middle value, maximum - 1 and maximum where valid and distinct. Adapt for one-sided, narrow and conditional ranges. For floating-point values, include representation-sensitive examples when relevant to the behavior.
- **Data-dependent identifiers:** different IDs typically select different data while exercising the same behavior. Use a representative entity established by the request or context; otherwise ask the user which entity to use. Include forms or states that exercise different behavior, such as name versus code and present versus omitted. If different entities trigger different rules, include those distinctions.
- **Null and omitted:** treat these as distinct choices whenever both are valid, even if their expected results are equivalent.

Include all parameters that change any part of the observable behavior. Do not fix a parameter just because it doesn't change selection or matching. Invalid inputs belong to validation analysis.

## Staged interaction analysis

Before proposing groups, create a temporary Markdown working file outside the project working tree. Update it at the end of each stage and preserve earlier entries so choices, evidence and uncertainties remain available. Do not create a permanent deliverable unless requested. Use the same discovered choices and evidence in the final proposal.

1. **Inventory:** Record each input's discovered domain, selected choices, defaults, null and omission in a table, with evidence. Record relevant data states separately; do not infer their domains from fixture contents.
2. **Trace:** For each input, trace every relevant path through called functions to observable effects, including relevant outputs, displayed content, state changes, emitted events and device actions. Record an input-to-effect table with source references.
3. **Find interaction candidates:** Compare traces for shared data, branches, constraints, defaults and outputs, and whether one input affects observability of another. Record each candidate and why it needs examination. Shared data flow alone does not prove an interaction.
4. **State claims:** For each candidate separation, write a scope-limited claim about whether changing one input changes the rule by which another affects the result. Cite evidence and conditions. Distinguish the data selected from the rule applied to that data: independent rules need not produce identical complete outputs, and different selected values alone do not establish an interaction between rules. Where a rule applies uniformly to selected data, assess whether representative cases cover the relevant data states; do not require every concrete value to be observed under every choice solely because the values differ.
5. **Try to disprove claims:** Trace selected choices, branches, boundaries, special values and relevant data states. Record evidence or counterexamples and classify each claim as supported, disproved or unresolved. Examples can reveal interactions but do not alone establish independence across the selected scope.
6. **Assess observability:** Record the data states and fixture characteristics needed to expose each behavior and interaction, which are available, and what remains unobservable or unknown. Distinguish fixture observations from domain restrictions.
7. **Propose groups:** Start with the full feasible product. Record each proposed group, fixed inputs, representative data, counts, evidence for separation, omitted cross-group combinations, interaction cases and limitations. Keep affected choices together when rules interact or separation is unresolved, subject to the user-approved exception below.
8. **Confirm:** Present the proposal using the confirmation workflow below. Do not generate matrix rows or focused cases before confirmation.

By default, include all selected parameters in one matrix and take the complete feasible Cartesian product. Propose separating a dimension only when source or documented execution-path evidence supports independence for the selected choices and scope. Identify the relevant processing, shared constraints and observable outputs, and explain why changing choices in one group cannot alter how the other group's choices affect those outputs. A different purpose, separate code, a large product, or an assumption of independence is not sufficient evidence.

Identify known and plausible interactions and the selected choices they affect. Retain the feasible combinations needed to exercise each interaction, either in a matrix or in explicitly enumerated interaction cases; explain why those cases cover the interaction. If independence or interaction coverage cannot be established, retain the affected combinations in the Cartesian product. A narrower scope requires the user's explicit approval after presenting the uncertainty and coverage limitation; do not silently discard combinations.

For any proposed separation, include every selected choice, including distinct null and omitted choices, and explain the evidence, fixed inputs, representative data, interaction cases, and coverage limitations. Do not narrow a domain merely because an input can be tested in isolation. Present the groups, cross-group combinations omitted by separation, interaction cases and counts for confirmation alongside the selected domains. Only a confirmed separation may remove those cross-group combinations; apply the complete-product rule within each confirmed matrix and include every confirmed focused case.

Before generating the matrix, present the proposed input names and selected test domains in this format:

**Input names:**

A, B, C

**Proposed test domains:**

- A ∈ {true, false}
- B ∈ {true, false, omitted}
- C ∈ {1, 2, 3, 4}

The resulting matrix would have **2 × 3 × 4 = 24 rows**, with A outermost and C varying fastest.

Are these the domains you want to use?

Replace the example with the actual input names, test choices, order and count. Distinguish selected test domains from the discovered valid domains, and briefly identify representative data, fixed inputs, relevant restrictions, infeasible combinations and unknowns. Ask the user to confirm or adjust the proposal, and wait for their response before generating any matrix rows. A large product or elapsed time is not confirmation. Apply the user's changes before proceeding; if they have already explicitly confirmed the same proposal, do not ask again.

Within each confirmed matrix, order the parameters by the number of selected choices, smallest outermost and largest innermost; break ties consistently. Create the complete Cartesian product of its selected feasible choices: one row per combination, parameter values in columns, followed by a test name describing the expected behavior and following the project style guide. Vary the last input fastest. Include all confirmed separate interaction and focused cases. State the expected row count for each group and explain infeasible combinations. Never substitute an excerpt. If the full product or cases exceed available output, explicitly report the incomplete result and continue it rather than silently sampling.

Derive expectations from source and documented behavior. Copy existing test method names exactly and cite them; label new names proposed. Explain what existing tests actually assert and any relevant uncertainty. Do not claim tests passed unless run. Equivalent inputs can have focused comparison tests, but remain distinct matrix choices.
