---
name: feature-spec
description:
  Scaffold and complete a feature specification for layout algorithms, Archi integration or Maven
  and OSGi packaging. Use to draft or refine a spec and its acceptance criteria.
argument-hint: "<feature name or short description>"
---

# Feature Spec

Draft or refine behavior in `SPEC.md`. Use the [lifecycle](../../../docs/specs/README.md#lifecycle)
for transitions and approvals.

## Procedure

1. Read the linked issue, existing spec if present, relevant glossary and ADRs, and
   [feature-spec guidelines](../../instructions/feature-spec.instructions.md). Confirm the intended
   scope and resolve ambiguities with the user.
2. Before moving an Intent to Draft, obtain approval for the transition. For a new spec, use
   [the template](assets/feature-spec-template.md) at `docs/specs/<feature-slug>/SPEC.md`. For
   refinement, preserve existing content and IDs outside the requested scope.
3. Fill the applicable sections with observable behavior, non-goals, constraints, and
   Given/When/Then success and error criteria. Assign stable IDs to new criteria. Ground module and
   host assumptions in the actual project and target host.
4. Record risks and questions using the [ID rules](assets/open-question-ids.md). Identify changes
   that invalidate a prior review or plan; apply the lifecycle's stale-plan rules.
5. Request approval for any status transition, then synchronize the required records. Hand off a
   complete Draft to `spec-review`; do not present a Draft as Ready.
