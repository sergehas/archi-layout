---
name: test-planner
description:
  Plan or update acceptance-criterion coverage and verification evidence for a feature spec.
argument-hint: "<feature or spec path>"
---

# Test Planner

1. Read the [lifecycle](../../../docs/specs/README.md#lifecycle), spec, review outcome, linked
   issue, applicable [test rules](../../instructions/writing-tests.instructions.md), and
   `IMPLEMENT.md` when present. Identify the approved scope and existing evidence. If behavior or
   expected outcomes are ambiguous, ask before treating them as testable.
2. Use [the test-plan template](assets/test-plan-template.md) to create or update
   `docs/specs/<feature-slug>/TEST-PLAN.md`. Map every acceptance criterion to an observable
   scenario, expected result, applicable test level, and evidence or an explicit missing check.
   Reference existing criterion IDs; for older specs without IDs, quote each criterion or use an
   unambiguous section and text reference without rewriting the spec.
3. Cover applicable success, invalid input, boundary and regression cases. Choose pure layout,
   adapter, OSGi host, and installed-Archi checks according to the behavior, including undo/redo,
   nested geometry, selection, and packaging when relevant. Separate automated from manual checks;
   do not present an OSGi test as installed-host evidence.
4. Name the smallest relevant test commands and the repository verification command, with the
   applicable per-file coverage gate. Record a planned check as not run until actual evidence is
   available; cite existing results only after verifying their scope and outcome.
5. Record the reviewed spec and implementation-plan baseline and unresolved gaps. Present the plan
   for user approval; record approver, date, and approval scope after confirmation. A missing or
   stale plan remains unapproved. Planning alone does not change lifecycle status or implement
   tests.
