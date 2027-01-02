# Implementation Plan: Tree and grid layouts

- Spec: [SPEC.md](./SPEC.md)
- Test plan: [TEST-PLAN.md](./TEST-PLAN.md), draft.
- Reviewed baseline: **Pending**. The
  [2027-01-01 renewed review](https://github.com/sergehas/archi-layout/issues/6#issuecomment-8278292980)
  has unresolved #7 policy blockers; it is not a successful review.
- Historical spec snapshot: committed baseline `20a82d7d44572a26c9fc2a565f68aa966e5d2d00` plus the
  2027-01-01 uncommitted section 5 clarification: “Count self-loops in incoming degree when
  selecting roots.” The existing rule still ignores self-loops and repeated edges when choosing
  forest parents and preserves all connections. Other scope is unchanged.
- Approval: **Pending**; approver, date, and scope have not been recorded.

## Current contract baseline

- The user approved
  [ADR 0005](../../adr/0005-delegate-undo-history-and-host-failure-recovery-to-archi.md) and the
  documentation-only alignment on 2027-01-02.
- Baseline: commit `c486b3680cc2f49e4484251240ceacdb9601b2aa` plus the dated SPEC.md contract
  revision. Affected historical baselines are stale; full-feature approval remains Pending.
- Preserve Java and tests. Normal undo/redo, pre-write rejection, and honest reporting remain
  required; no compensating transaction or host-history recovery is required.

## Technical approach

- Retain the host-neutral graph and grid in `layout-core` and the ELK Layered spanning forest in
  `layout-elk`, consistent with [ADR 0004](../../adr/0004-use-specialized-layouts-alongside-elk.md).
  Forest selection uses visual IDs and ordered breadth-first traversal. Root indegree counts
  self-loops; parent selection ignores self-loops and repeated edges. Grid uses ID order,
  square-root fill, size-aware cells, and positive spacing.
- **Unmet requirement:**
  [`TreeLayout.java:68-72`](../../../layout-elk/src/main/java/org/archilayout/elk/TreeLayout.java#L68-L72)
  currently excludes self-loops from incoming counts. Change root counting and add a regression that
  distinguishes the selected forest; the existing passing tests do not establish this rule.
- Use the `layout-archi` chooser and shared command for active-diagram or selected visual instances,
  validated geometry, preserved semantics, and one GEF undoable operation. Existing code is a
  partial slice, not evidence that the whole host contract is complete.
- Treat general nesting, resizing, and optional routing as the external
  [nesting and routing package](../nesting-routing/SPEC.md), issue #7, currently Blocked. Its narrow
  rectangular-sibling and selected-subtree slices do not establish full support. Issue #5 and host
  integration #9 remain In Progress.
- Verify assumptions with pure tests, OSGi host tests, and installed Archi 5.12.1 tests. The
  [distribution report](../distribution/TEST-PLAN.md) records Windows command/layout/undo/redo on an
  approved model, but does not identify a tree/grid mode matrix or establish nested routing.

## Delivery slices

| Slice                      | Spec criteria                                                                                                                     | Modules and changes                                                                                                                                                                                                 | Dependencies                                                                                     | Verification handoff                                                                                                          |
| -------------------------- | --------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------ | ----------------------------------------------------------------------------------------------------------------------------- |
| Review and plans           | All section 4 criteria and section 5 rules                                                                                        | Review the current spec and this remaining-scope approach; update both plans and obtain approvals.                                                                                                                  | Review outcome and current baselines required before affected work.                              | Confirm scenario coverage and approvals in `TEST-PLAN.md`; do not change status merely by planning.                           |
| Forest and grid gaps       | Tree direction, complex and disconnected graphs, self-loop root indegree; grid size, determinism, directions, errors, empty input | Correct the self-loop indegree mismatch in `layout-elk`; extend `layout-tests` for that regression and where existing checks do not prove BFS parents, component bounds, repeatability, or complete error behavior. | Approved review and plans.                                                                       | Run focused pure checks and record exact assertions and results, including the root-selection regression.                     |
| Flat host contract         | Both modes, visual identity, selection, original connections, errors, undo/redo                                                   | Verify `layout-archi` and `layout-archi-tests` for each mode, including loops, parallel and boundary links, invalid inputs, stale snapshots, and unchanged unrelated geometry.                                      | Approved plans; #5 and #9 integration.                                                           | Record OSGi checks and installed-host mode-specific results separately.                                                       |
| Shared nesting and routing | Eligible siblings, parent-local coordinates, resizing, routing off/on, one undoable host operation                                | Integrate and verify accepted #7 behavior for both modes without broadening the safe subset before geometry and rendering are verified.                                                                             | #7 geometry/rendering blockers resolved; approved shared design and plans. No #10 recovery gate. | Run #7 geometry and normal undo/redo checks for each mode; use shared host error reporting rather than recovery requirements. |
| Completion                 | Every section 4 criterion and applicable section 5–8 contract                                                                     | Record evidence and remaining limitations; apply the user's existing authorization for an eligible In Progress → Done transition and linked issue update/closure only when prerequisites are met.                   | All required checks pass, including installed host; dependencies resolved.                       | Full verification and coverage gate; synchronize lifecycle and issue records only when eligible.                              |

## Open decisions

- 🔴 High — Review and plan prerequisites — project contributors: obtain and record a spec review,
  resolving the renewed review blockers, then approve current implementation and test plans with
  approver, date, scope, and baselines.
- 🔴 High — General nesting and routing — #7 owners: resolve safe container geometry, routing
  policies, and rendering; verify before exposing the capability. #10 documents an accepted host
  limitation, not a requirement to reconstruct history.
- 🔴 High — Tree root selection — project contributors: count self-loops in incoming degree and add
  the distinguishing forest regression described in the test plan.
- 🟡 Medium — Installed-host scope — project contributors: record modes, directions, selection,
  undo/redo, and route settings actually exercised; do not extrapolate the distribution report.
