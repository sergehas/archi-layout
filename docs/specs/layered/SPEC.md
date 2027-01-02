---
Status: In Progress
Owner: project contributors
Last updated: 2027-01-02
Related ADRs: 0001, 0002, 0004, 0004, 0005
---

# Feature: Initial Archi diagram layouts

![Status: In Progress](https://img.shields.io/badge/status-In%20Progress-007EC6?style=for-the-badge)

## 1. Summary

Arrange visual instances in the active Archi diagram with one undoable command. A single dialog
offers ELK Layered, tree, grid, single-center star, and clusters. This slice supports flat objects
and a narrowly verified nested selection; it rejects geometry it cannot safely preserve.

## 2. Goals and Non-goals

### Goals

- Offer the action in the diagram context menu with algorithm, direction, and spacing choices.
- Preserve semantic elements, unrelated instances, and the diagram's connection router.
- Detect invalid selections, unsupported geometry, and stale snapshots.

### Non-goals

- General nesting, container resizing, bendpoint routing, or routing across the selection boundary.
- Changing the diagram-wide router or distributing an installed plugin.
- Repairing host command history or guaranteeing recovery after host exceptions
  ([ADR 0005](../../adr/0005-delegate-undo-history-and-host-failure-recovery-to-archi.md)).

## 3. Epic

A diagram author can apply a reversible layout to supported visual instances.

## 4. User Stories and Acceptance Criteria

- As an author, I want layout configuration.
  - Given a supported diagram, When I choose any available algorithm, a direction, and finite
    positive spacing, Then the chosen algorithm arranges the visual instances using those options.
  - Given invalid spacing, When I confirm the dialog, Then an error is shown and no layout occurs.
  - Given I cancel the dialog, When it closes, Then the diagram is unchanged.
- As an author, I want a selection respected.
  - Given an empty selection, When layout succeeds, Then it applies to the diagram's objects.
  - Given selected objects and connections, When layout succeeds, Then it arranges the selected
    objects and ignores the selected connections.
  - Given a nonempty selection without visual instances, When layout is requested, Then an error is
    shown and the whole diagram is not laid out.
  - Given a nonempty selection containing an unsafe visual instance or another unsupported item,
    When layout is requested, Then an error is shown and no layout is applied.
  - Given a supported selection, When layout succeeds, Then unselected bounds and semantic elements
    are unchanged.
- As an author, I want changes to be reversible.
  - Given a successful layout, When I undo or redo once, Then all affected bounds are restored or
    reapplied together.
  - Given a stale snapshot or invalid geometry detected before execution, When application is
    requested, Then no layout changes are made and an error is reported.
  - Given a host failure during application, When the command fails, Then the error is reported
    without claiming success or guaranteed restoration of the diagram.
- As an author, I want unsupported cases to be explicit.
  - Given unsupported nesting, a locked object, an unsafe coordinate extent, or a proposed overlap,
    When layout is requested, Then it is rejected.
  - Given a boundary, bent, locked, or connection-to-connection link, When layout succeeds, Then its
    endpoints and stored bendpoints stay unchanged.

## 5. Business Rules

- Nodes represent visual instance IDs, not semantic element IDs.
- Bounds use the host's measured figure size for automatically sized objects; stored size remains
  unchanged.
- Connections between selected objects supply graph edges; connections crossing the selection are
  preserved without being included in the graph. Stored bendpoints and the diagram-wide router are
  not changed.
- Support top-level objects and the verified fixed-size rectangular group selection specified in the
  host integration feature. Results must be finite, have integer-safe extents, and not overlap
  selected or stationary objects after rounding.
- Use the
  [shared undo and host-failure contract](../../adr/0005-delegate-undo-history-and-host-failure-recovery-to-archi.md)
  for the plugin-owned command. Normal successful undo/redo is required; host recovery is not.

## 6. Domain and Module Impact

- Core types: use the existing graph contracts, `GridLayout`, and `StarLayout`.
- ELK changes: use the existing `ElkLayout` and `TreeLayout` implementations.
- Archi adapter changes: map visual instances and execute one undoable host bounds operation.
- OSGi or packaging changes: contribute a command, handler, and context-menu entry in
  `org.archilayout.archi`; distribution verification is separate.
- The chooser supplies the selected graph computation to the same host mapping and command
  application. No routing control is exposed.

## 7. Archi Integration Impact

- Editor or selection behavior: obtain the active `IDiagramModelEditor` and GEF selection.
- Diagram mapping and coordinates: use parent-relative bounds and figure measurements for automatic
  sizes; require a verified content area for supported nested selections.
- Undo/redo behavior: submit one command to the editor's GEF command stack.
- Error handling: reject stale or unsupported input before writing; propagate host failures and
  report them through the applicable plugin or host mechanism.

## 8. Test Strategy

- Unit or pure layout tests: verify four directions and graph behavior in the existing ELK tests.
- Adapter tests: use real Archi objects for identity, selection, validation, and stale snapshots.
- OSGi or host integration tests: exercise the command stack, normal undo/redo, pre-write rejection,
  and application error reporting. Host recovery is not an acceptance requirement.
- Installed-host tests: verify menu, dialog, measurement, selection, and undo in Archi 5.12.1.
- Coverage: 90% branch and method coverage per Java source file.

## 9. Risks

- 🔴 **R-01** — The installed Archi host and plugin distribution have not been verified; run the
  installed-host checks before claiming the complete plugin works.
  - Status: **Open**
- 🔴 **R-04** — A failed host undo/redo can lose command history; do not require plugin history
  repair.
  - Status: **Accepted host limitation** — See
    [ADR 0005](../../adr/0005-delegate-undo-history-and-host-failure-recovery-to-archi.md); #10 is
    not a delivery gate.
- 🔴 **R-05** — SWT dialog tests require a graphical display; verify the Linux virtual display and
  supported macOS test threading in CI.
  - Status: **Open**
- 🟡 **R-02** — A host exception may leave partial diagram changes; do not claim guaranteed
  recovery.
  - Status: **Accepted host limitation** — See ADR 0005; compensation remains optional.

## 10. Open Questions

- 🟡 **Q-01** — How will general nesting and optional routing preserve boundary edges and unrelated
  connections? Define and verify that policy in the nesting and routing feature.
  - Status: **Open**

## Review Record

- Date: 2027-01-02
- Reviewer: Copilot
- Scope: Shared undo and host-failure contract only.
- Baseline: Commit `c486b3680cc2f49e4484251240ceacdb9601b2aa` plus this dated contract revision.
- Outcome: User approved ADR 0005 and the documentation alignment. The affected 2027-01-01 plan
  approvals are stale for this contract; the scoped alignment does not approve all remaining
  verification or change In Progress status.
