# Implementation Plan: Host integration

- Spec: [SPEC.md](./SPEC.md)
- Test plan: [TEST-PLAN.md](./TEST-PLAN.md)
- Spec review: Changes required
- Implementation-plan approval: Pending
- Plan status: Draft

## Baseline snapshot

- Current contract baseline: commit `c486b3680cc2f49e4484251240ceacdb9601b2aa` plus the 2027-01-02
  SPEC.md revision and
  [ADR 0005](../../adr/0005-delegate-undo-history-and-host-failure-recovery-to-archi.md).
- The user approved this documentation-only contract alignment on 2027-01-02. Affected historical
  baselines are stale for the contract; full-feature approval remains Pending.
- Preserve Java and tests. Existing compensation is optional stronger behavior, not a delivery
  obligation. The older baseline and results below are historical evidence.

- Repository commit: `20a82d7d44572a26c9fc2a565f68aa966e5d2d00`.
- The snapshot is the clean tracked host-integration specification and implementation at that
  commit.
- Spec review recorded in
  [issue #9 comment 8263248030](https://github.com/sergehas/archi-layout/issues/9#issuecomment-8263248030)
  on 2026-12-31 found **Changes required** because Q-01 and Q-02 remain unresolved. The recorded
  outcome names Copilot as reviewer and retains the In Progress status; no review approval or plan
  approval is recorded.
- Baseline verification: `bash scripts/verify-archi.sh` passed on Windows with Java 21 in an
  isolated copy of the clean tracked commit. It ran 38 pure-layout tests, 97 host OSGi tests, and
  all per-file branch and method coverage gates, with no failures or skips.
- Existing Windows installed-host evidence is limited to the distribution-scope user report:
  installation, command use, layout, and one-command undo/redo in Archi 5.12.1.
  `docs/specs/distribution/TEST-PLAN.md:18-22` records that report.
- This plan does not extend the Windows report to nesting, routing, every acceptance criterion,
  macOS, Linux, or installed-host behavior not named in the report.

## Remaining implementation scope

The current host slice remains narrower than the full host-integration specification:

- General nested containers and container resizing remain in the host-integration specification, but
  implementation is unfinished and depends on nesting/routing issue `#7`.
- Optional routing and route recomputation are external to this work package and remain owned by
  `#7`. Host integration preserves default stored bendpoints and rejects unsupported recomputation.
- The implemented support is a flat diagram or a verified sibling subset in a top-level rectangular
  group. General nesting, whole-diagram nested layouts, and resizing remain rejected.
- The spec review outcome is Changes required, and the plan approvals remain Pending for the In
  Progress work package.

## Technical approach

1. Preserve the visual-instance adapter boundary and visual-instance graph contracts.
   `layout-archi/src/main/java/org/archilayout/archi/ArchiGraphAdapter.java:17-20` and
   `layout-core/src/main/java/org/archilayout/core/Node.java:1-40`.
2. Resolve selection and active-editor scope in `LayeredLayoutHandler.execute`, filter
   connection-only or foreign selections, and use the active editor GEF command stack.
   `layout-archi/src/main/java/org/archilayout/archi/LayeredLayoutHandler.java:181-207`.
3. Build one stale-checked host command for bounds and supported nested geometry.
   `layout-archi/src/main/java/org/archilayout/archi/LayeredDiagramLayout.java:125-290, 292-448`.
4. Preserve stored bendpoints by default. Routing recomputation remains an external prototype
   boundary and must not change the diagram-wide router or unrelated connections.
   `layout-archi/src/main/java/org/archilayout/archi/LayeredDiagramLayout.java:480-547`.
5. Keep current geometry restrictions explicit: supported nested siblings require a proven safe
   rectangular group area; a selected container must have bounded descendants and no locked
   descendant. `LayeredLayoutHandler.java:195-246` and `LayeredDiagramLayout.java:585-620`.
6. Preserve existing OSGi integration and active command/menu contributions.
   `layout-archi/META-INF/MANIFEST.MF:4`, `layout-archi/plugin.xml:4-15`,
   `layout-archi-tests/src/test/java/org/archilayout/archi/tests/ArchiContributionTest.java:17-38`.

## Delivery slices

| Slice                           | Spec coverage                                                           | Existing implementation/evidence                                            | Remaining handoff                                                                       |
| ------------------------------- | ----------------------------------------------------------------------- | --------------------------------------------------------------------------- | --------------------------------------------------------------------------------------- |
| Selection and dialog            | Plan-local AC-HI-01 to AC-HI-03; BR-HI-09 to BR-HI-10                   | `LayeredLayoutHandler.java:181-207,277-339`; existing handler tests         | Spec review; verify any host-only gap in installed Windows scope                        |
| Graph and geometry validation   | Plan-local AC-HI-04, AC-HI-06, AC-HI-07, AC-HI-10; BR-HI-01 to BR-HI-05 | `ArchiGraphAdapter.java:17-20`; `LayeredDiagramLayout.java:125-290,585-620` | Test-plan approval; retain unresolved routing/resize exclusions                         |
| One undoable host operation     | Plan-local AC-HI-04 to AC-HI-06; BR-HI-07 to BR-HI-08                   | `LayeredDiagramLayout.java:292-448`; GEF snapshot tests                     | Verify normal undo/redo and pre-write rejection; do not require host-exception recovery |
| Supported nested sibling subset | Plan-local AC-HI-07 to AC-HI-11                                         | `LayeredLayoutHandler.java:195-246`; nested handler tests                   | Keep #7 blocked; do not report general nesting as implemented                           |
| OSGi/host registration          | BR-HI-10 and integration impact                                         | Singleton manifest, plugin extension declarations, contribution test        | Spec review; repeatable installed-host menu evidence remains a separate gap             |

## Verification and handoffs

- `test-planner`: approve/record [TEST-PLAN.md](./TEST-PLAN.md) against every criterion and material
  business rule while preserving the In Progress lifecycle status.
- `spec-review`: resolve Q-01/Q-02 and renew or record the approved review outcome. The completed
  full #9 review remains recorded as Changes required.
- `#7` remains an external dependency for general nesting, resizing, optional routing, normal
  routing undo/redo, and boundary routing.
- Issue #7 records Reviewed as its preceding status; that status does not establish a spec-review
  approval or unblock #7.
- `#10` documents an accepted host-history limitation under ADR 0005; it does not block route
  recomputation. No history reconstruction or compensating transaction is required.
- The test plan maps existing OSGi evidence, existing Windows installed-host evidence, and specific
  gaps. It does not infer evidence beyond the documented scope.

## Approval status

- Spec review: **Changes required**.
- Implementation-plan approval: **Pending**.
- Test-plan approval: **Pending**.
- Issue/roadmap status transition: **Not requested**.
