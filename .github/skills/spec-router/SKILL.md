---
name: spec-router
description:
  Recommend the next spec lifecycle handoff. Use for feature-spec status, next steps, or roadmap
  requests.
---

# Spec Router

Recommend the correct lifecycle handoff without changing files or moving to the next owner by
itself.

## Procedure

1. Identify the requested feature and its roadmap row, linked issue, and spec if one exists. Read
   the [lifecycle](../../../docs/specs/README.md#lifecycle), requested action, status, review
   outcome, plan approvals and baselines, blockers, and relevant verification evidence. Intent can
   exist without a spec.
2. If the feature is ambiguous, ask the user. If status records conflict, report the mismatch and
   ask for the authoritative state; do not infer a transition.
3. Recommend the first applicable handoff:
   - **Intent**: `feature-spec` to draft.
   - **Draft**: `feature-spec` to refine if incomplete; otherwise `spec-review`.
   - **Reviewed**: `spec-implement` to plan if a required implementation plan is missing,
     unapproved, or stale; then `test-planner` for a missing, incomplete, unapproved, or stale test
     plan; otherwise request approval for Ready.
   - **Ready**: if prerequisites no longer hold, recommend the relevant review or planning handoff;
     otherwise use `spec-implement` to start after approval.
   - **In Progress**: use `spec-implement` to resolve a required missing, incomplete, unapproved, or
     stale implementation plan for remaining scope, then `test-planner` for missing, incomplete,
     unapproved, or stale test coverage; otherwise use `spec-implement` to continue or verify
     completion.
   - **Blocked**: identify the blocker and preceding status; request resolution before resuming.
   - **Done**: report evidence; ask for an explicit new scope or reopening decision before work.
4. For a feature that is not Blocked, if a changed spec invalidates review, recommend `spec-review`
   before dependent planning or implementation. If the user requests a specific action, explain
   unmet prerequisites instead of silently substituting another action.
5. State the reason and recommended handoff, then ask for confirmation. For an idea not yet in the
   roadmap, recommend `spec-intent`.

The router does not edit files, change status, or invoke another skill or agent.
