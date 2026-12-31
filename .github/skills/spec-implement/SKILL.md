---
name: spec-implement
description:
  Plan, implement, or verify a feature against its reviewed spec and test plan in delivery slices.
argument-hint: "<feature or spec path, optionally a slice>"
---

# Spec Implementation

## Plan

1. Read the [lifecycle](../../../docs/specs/README.md#lifecycle), reviewed spec, review outcome,
   linked issue, existing plans and evidence, relevant ADRs, and affected modules. Identify the
   remaining scope, dependencies, host constraints, and whether work is nontrivial under the
   lifecycle definition. Ask the user when classification or scope is unclear.
2. For nontrivial work, create or update `IMPLEMENT.md` using
   [the implementation-plan template](assets/implementation-plan-template.md). Trace the approach
   and each delivery slice to spec criteria; identify module boundaries, host APIs, sequencing,
   risks, and verification handoffs. For simple work, retain the technical approach in the spec's
   impact sections.
3. Record the reviewed baseline and present the approach and slices for user approval. Record the
   approver, date, and scope after confirmation. Refer missing, incomplete, or stale criterion
   coverage to `test-planner`. Planning does not itself change status.

## Execute

1. Confirm the spec review, test plan, required implementation plan, approvals, and baseline are
   current for the requested slice. Resolve blockers and stale plans before affected work. For an
   existing In Progress feature, plan its remaining scope without resetting the status.
2. If the status is Reviewed and prerequisites are satisfied, request approval for Ready. When
   starting from Ready, request approval for In Progress. Synchronize the lifecycle records for each
   approved transition. Implement each approved slice against its criteria; use the `tdd` skill for
   test-first cycles at public or integration seams.
3. Run focused checks during development and the documented repository verification before
   completion. Update the test plan with actual commands, results, evidence, and uncovered checks.
   Record partial delivery without marking the feature Done.
4. When every criterion and required check is complete, request approval for Done and permission to
   update the linked issue. Record the evidence in the issue, then synchronize the Done records. If
   permission is denied, the issue update fails, checks fail, or evidence is missing, report it and
   retain the current status.
