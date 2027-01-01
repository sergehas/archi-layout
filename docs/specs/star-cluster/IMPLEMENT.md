# Implementation Plan: Star and cluster layouts

- Spec: [SPEC.md](./SPEC.md)
- Test plan: [TEST-PLAN.md](./TEST-PLAN.md), draft.
- Reviewed baseline: **Pending**. The
  [2027-01-01 renewed review](https://github.com/sergehas/archi-layout/issues/4#issuecomment-8278403537)
  has unresolved #7 policy blockers; it is not a successful review.
- Current spec snapshot: committed baseline `20a82d7d44572a26c9fc2a565f68aa966e5d2d00` plus these
  2027-01-01 uncommitted changes, with other scope unchanged:
  - Section 4 direction criterion: “Given any supported direction and a star or cluster with at
    least one non-center instance, When either mode is applied, Then the first non-center visual
    rectangle center lies on the requested cardinal side of the selected center's rectangle center
    and remaining positions follow a deterministic order. For an empty input or a star or cluster
    containing only its center, radial direction does not apply because there is no non-center
    position.”
  - Section 5 radial rule: “Use visual rectangle centers for radial geometry, with the selected
    center's rectangle center as the radial origin. Direction controls the starting cardinal side of
    the radial ordering; visual instances retain their original dimensions and orientation.”
- Approval: **Pending**; approver, date, and scope have not been recorded.

## Technical approach

- Retain host-neutral radial arrangements in `layout-core`, consistent with
  [ADR 0004](../../adr/0004-use-specialized-layouts-alongside-elk.md). Use unique undirected
  adjacency, ID-tied maximum connectivity, distance/ID radial order, weak components, and size-aware
  nonoverlap. Use the selected visual rectangle center as radial origin and place the first
  non-center rectangle center on the requested cardinal side. Radial direction does not apply when
  there is no non-center instance. Sort clusters by center ID and pack them with the grid.
- Use the `layout-archi` chooser and shared command for active-diagram or selected visual instances,
  validated geometry, preserved semantics, and one GEF undoable operation. Existing code is a
  partial slice, not evidence that the whole host contract is complete.
- Treat general nesting, resizing, and optional routing as the external
  [nesting and routing package](../nesting-routing/SPEC.md), issue #7, currently Blocked. Its narrow
  rectangular-sibling and selected-subtree slices do not establish full support. Issue #5 and host
  integration #9 remain In Progress.
- Verify assumptions with pure tests, OSGi host tests, and installed Archi 5.12.1 tests. The
  [distribution report](../distribution/TEST-PLAN.md) records Windows command/layout/undo/redo on an
  approved model, but does not identify a star/cluster mode matrix or establish nested routing.

## Delivery slices

| Slice                      | Spec criteria                                                                                                                      | Modules and changes                                                                                                                                                                                                                      | Dependencies                                                                           | Verification handoff                                                                                              |
| -------------------------- | ---------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------- |
| Review and plans           | All section 4 criteria and section 5 rules                                                                                         | Review the current spec and this remaining-scope approach; update both plans and obtain approvals.                                                                                                                                       | Review outcome and current baselines required before affected work.                    | Confirm scenario coverage and approvals in `TEST-PLAN.md`; do not change status merely by planning.               |
| Radial and component gaps  | Rectangle-center origin, cardinal side, ties, disconnected nodes, weak components, singletons, all directions, errors, empty input | Extend `layout-tests` to establish unequal-size center geometry, distance/ID order, component bounding-box separation, cluster direction and cases without a non-center instance where existing assertions do not; fix defects if found. | Approved review and plans.                                                             | Run focused pure checks and record exact assertions and results.                                                  |
| Flat host contract         | Both modes, visual identity, selection, connections, errors, undo/redo                                                             | Verify `layout-archi` and `layout-archi-tests` for each mode, including boundary links, invalid inputs, stale snapshots, and unchanged unrelated geometry.                                                                               | Approved plans; #5 and #9 integration.                                                 | Record OSGi checks and installed-host mode-specific results separately.                                           |
| Shared nesting and routing | Eligible siblings, parent-local coordinates, resizing, routing off/on, atomic undo/redo                                            | Integrate and verify the accepted #7 behavior for both modes; do not broaden the currently safe subset before geometry and routing policies are verified.                                                                                | #7 blocker and #10 history-recovery policy resolved; approved shared design and plans. | Run #7 checks for each mode, including container dimensions, affected and unaffected links, failure and rollback. |
| Completion                 | Every section 4 criterion and applicable section 5–8 contract                                                                      | Record evidence and remaining limitations; apply the user's existing authorization for an eligible In Progress → Done transition and linked issue update/closure only when prerequisites are met.                                        | All required checks pass, including installed host; dependencies resolved.             | Full verification and coverage gate; synchronize lifecycle and issue records only when eligible.                  |

## Open decisions

- 🔴 High — Review and plan prerequisites — project contributors: obtain and record a spec review,
  resolving the renewed review blockers, then approve current implementation and test plans with
  approver, date, scope, and baselines.
- 🔴 High — General nesting and routing — #7 owners: resolve safe container geometry, routing
  policies, and #10 undo/redo history recovery; verify before exposing the capability.
- 🟡 Medium — Installed-host scope — project contributors: record modes, directions, selection,
  undo/redo, and route settings actually exercised; do not extrapolate the distribution report.
