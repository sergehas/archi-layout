---
Status: In Progress
Owner: project contributors
Last updated: 2026-12-30
Related ADRs: 0001, 0002, 0003
---

# Feature: Initial Archi layered layout

![Status: In Progress](https://img.shields.io/badge/status-In%20Progress-007EC6?style=for-the-badge)

## 1. Summary

Arrange flat visual instances in the active Archi diagram with ELK Layered and one undoable command.
This first slice rejects geometry it cannot safely preserve.

## 2. Goals and Non-goals

### Goals

- Offer the action in the diagram context menu and a four-direction configuration dialog.
- Preserve semantic elements, unrelated instances, and the diagram's connection router.
- Detect invalid selections, unsupported geometry, and stale snapshots.

### Non-goals

- Nesting, container resizing, bendpoint routing, or routing across the selection boundary.
- Changing the diagram-wide router or distributing an installed plugin.

## 3. Epic

A diagram author can apply a reversible layered layout to a supported flat diagram.

## 4. User Stories and Acceptance Criteria

- As an author, I want a direction choice.
  - Given a supported diagram, When I choose any of the four directions, Then connected objects are
    arranged in that direction.
  - Given I cancel the dialog, When it closes, Then the diagram is unchanged.
- As an author, I want a selection respected.
  - Given an empty selection, When layout succeeds, Then it applies to the diagram's objects.
  - Given a nonempty selection, When it contains a non-object or an unsupported object, Then layout
    reports an error and does not fall back to the whole diagram.
  - Given a supported selection, When layout succeeds, Then unselected bounds and semantic elements
    are unchanged.
- As an author, I want changes to be reversible.
  - Given a successful layout, When I undo or redo once, Then all affected bounds are restored or
    reapplied together.
  - Given a stale snapshot or invalid geometry, When application is attempted, Then no layout
    changes are made and an error is reported.
  - Given a host failure during application, When rollback succeeds, Then original bounds are
    restored; if rollback itself fails, the error identifies that failure.
- As an author, I want unsupported cases to be explicit.
  - Given nesting, a locked object or connection, a bent connection, a boundary connection, an
    unsafe coordinate extent, or a proposed overlap, When layout is requested, Then it is rejected.

## 5. Business Rules

- Nodes represent visual instance IDs, not semantic element IDs.
- Bounds use the host's measured figure size for automatically sized objects; stored size remains
  unchanged.
- Connections between selected objects supply ELK edges; connections crossing the selection are
  rejected. Stored bendpoints and the diagram-wide router are not changed.
- Only top-level objects are supported. Results must be finite, have integer-safe extents, and not
  overlap selected or stationary objects after rounding.

## 6. Domain and Module Impact

- Core types: use the existing graph, node, edge, position, and direction contracts.
- ELK changes: use the existing `ElkLayout` layered implementation.
- Archi adapter changes: map visual instances and execute an atomic bounds command.
- OSGi or packaging changes: contribute a command, handler, and context-menu entry in
  `org.archilayout.archi`; distribution verification is separate.
- A future algorithm chooser can select a graph-to-positions function and options before reusing the
  host mapping and command application. Grid is not exposed by this layered-only dialog.

## 7. Archi Integration Impact

- Editor or selection behavior: obtain the active `IDiagramModelEditor` and GEF selection.
- Diagram mapping and coordinates: use top-level bounds and figure measurements for automatic sizes.
- Undo/redo behavior: submit one command to the editor's GEF command stack.
- Error handling: reject stale or unsupported input before writing; roll back failing applications.

## 8. Test Strategy

- Unit or pure layout tests: verify four directions and graph behavior in the existing ELK tests.
- Adapter tests: use real Archi objects for identity, selection, validation, and stale snapshots.
- OSGi or host integration tests: exercise the command stack, undo, redo, and failure rollback.
- Installed-host tests: verify menu, dialog, measurement, selection, and undo in Archi 5.12.1.
- Coverage: 90% branch and method coverage per Java source file.

## 9. Risks

- 🔴 **R-01** — The installed Archi host and plugin distribution have not been verified; run the
  installed-host checks before claiming the complete plugin works.
  - Status: **Open**
- 🔴 **R-04** — GEF removes an undo or redo command from its stack before invoking it; a host
  exception during that operation can lose history even when bounds rollback succeeds.
  - Status: **Open**
- 🔴 **R-05** — SWT dialog tests require a graphical display; verify the Linux virtual display and
  supported macOS test threading in CI.
  - Status: **Open**
- 🟡 **R-02** — A host listener can also fail during rollback; report the failure and inspect the
  diagram rather than claim atomic recovery.
  - Status: **Open**

## 10. Open Questions

- 🟡 **Q-01** — How will future nesting and routing support preserve boundary edges and unrelated
  connections? Define that policy in the nesting and routing feature.
  - Status: **Open**
