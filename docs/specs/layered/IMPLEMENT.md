# Implementation Plan: Layered Layout and Dialog

- Spec: [SPEC.md](./SPEC.md)
- Test plan: [TEST-PLAN.md](./TEST-PLAN.md)
- Reviewed baseline snapshot: commit `20a82d7d44572a26c9fc2a565f68aa966e5d2d00`, the unchanged full
  #5 spec. The review is recorded in
  [issue #5 comment 8263243547](https://github.com/sergehas/archi-layout/issues/5#issuecomment-8263243547):
  Copilot, 2026-12-31, full #5 scope, outcome Ready with follow-ups (R-01 wording; R-04 risk
  remains).
- Historical implementation-plan approval: Approved by @SHASSOUN_CGEMU on 2027-01-01 for the full #5
  remaining scope in the prior baseline; stale for the changed host-failure contract.

## Current contract baseline

- The user approved
  [ADR 0005](../../adr/0005-delegate-undo-history-and-host-failure-recovery-to-archi.md) and this
  documentation-only alignment on 2027-01-02.
- Baseline: commit `c486b3680cc2f49e4484251240ceacdb9601b2aa` plus the dated SPEC.md revision.
  Normal undo/redo, pre-write rejection, and honest reporting remain required; host recovery does
  not.
- Full remaining-scope approval needs renewal. Preserve Java and tests, including existing optional
  compensation; this alignment does not authorize Java simplification.

## Technical approach

- Preserve the existing core, ELK, and Archi module boundaries. Keep visual instance IDs in layout
  graphs, use host-measured figures for automatically sized objects, and keep stored dimensions
  unchanged.
- Reuse `ElkLayout`, `TreeLayout`, `GridLayout`, and `StarLayout` through the existing
  `LayeredLayoutHandler` chooser. Use the existing `LayeredDiagramLayout` GEF command for one
  undoable host bounds operation. Internal prototype code may preserve or recompute routes, but the
  delivered dialog exposes no routing option and this feature does not add routing control.
- Preserve parent-relative coordinates and the diagram-wide connection router. Support only
  top-level objects and the already verified fixed-size rectangular group case. Reject unsupported
  nesting, locked objects, stale geometry, unsafe extents, and overlaps before writing.
- Keep general nesting and routing outside this slice. Boundary, bent, locked, and
  connection-to-connection links are to remain unchanged. This plan does not implement routing
  recomputation or general container resizing.
- Do not present OSGi tests or a Linux startup smoke test as installed-host verification.
- Keep #5 In Progress; the full #5 spec review is recorded, but dependency #9 remains unresolved.
  The roadmap's remaining-scope rule applies; the existing implementation is not treated as
  whole-feature completion.
- The user has approved eligible In Progress to Done transitions and issue updates or closure.

## Delivery slices

| Slice                    | Spec criteria                                                                           | Modules and changes                                                                  | Dependencies                                                                     | Verification handoff                                                                                                   |
| ------------------------ | --------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------ | -------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------- |
| Evidence and gap mapping | Every section 4 criterion and section 5 rule                                            | Documentation only; no production or test implementation changes                     | Current SPEC.md snapshot and existing evidence                                   | Map every scenario to existing pure, adapter, OSGi, or installed-host evidence; retain gaps                            |
| Recorded spec review     | Host APIs, unsupported geometry, routing, and acceptance criteria                       | Documentation only; no scope change                                                  | Recorded at commit `20a82d7d44572a26c9fc2a565f68aa966e5d2d00`                    | Outcome: Ready with follow-ups; R-01 needs wording clarification and R-04 remains a risk                               |
| Plan approval            | Complete criterion coverage and remaining delivery scope                                | No implementation change                                                             | Spec review and current TEST-PLAN.md                                             | Historical 2027-01-01 approvals are stale for the changed contract; scoped documentation alignment approved 2027-01-02 |
| Remaining verification   | Dialog, installed menu, real measurement and selection, undo/redo, and unresolved risks | Verification only, unless a documented test or defect requires a code change         | Approved scope; graphical display; Windows/macOS/Linux host access as applicable | Run or record exact command or manual procedure; do not infer unperformed scopes                                       |
| Lifecycle completion     | All section 4 criteria and all blocking material rules                                  | Update status documents and issue as eligible under the existing transition approval | Passing evidence for every required check; no open blocking risk                 | Retain In Progress until every acceptance criterion is verified and lifecycle prerequisites are met                    |

## Open decisions

- R-01: The installed Archi host and plugin distribution have not been completely verified for every
  required menu, dialog, measurement, selection, and undo case. Owner: feature owner. Next action:
  record a criterion-specific installed-host matrix and only use scope confirmed by the operator.
- R-04: GEF history loss after a host exception is an accepted host limitation under ADR 0005.
  Document it without making history repair a feature-delivery prerequisite.
- R-05: SWT display setup and threading need applicable platform evidence. Owner: test/CI owner.
  Windows and Linux use the verification script and Linux uses Xvfb. Earlier macOS runs reported
  `Invalid thread access`; CI run 52983700920 later passed macOS for the unchanged product and
  scripts documented for that run.
- R-02: A host exception can leave partial state. Do not claim guaranteed restoration; existing
  compensation and suppressed-failure reporting remain unchanged implementation behavior.
- Q-01: General nesting and optional routing are not defined in this slice. Owner: nesting/routing
  feature. Next action: resolve boundary and unrelated-connection behavior in #7 rather than
  expanding this feature.
- Dependency #9 remains open. Its flat host slice is prerequisite evidence, but this plan does not
  mark #9 or #5 complete.
