---
Status: In Progress
Owner: project contributors
Last updated: 2026-12-30
Related ADRs: 0001, 0002, 0004, 0004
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
  - Given a stale snapshot or invalid geometry, When application is attempted, Then no layout
    changes are made and an error is reported.
  - Given a host failure during application, When rollback succeeds, Then original bounds are
    restored; if rollback itself fails, the error identifies that failure.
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

## 6. Domain and Module Impact

- Core types: use the existing graph contracts, `GridLayout`, and `StarLayout`.
- ELK changes: use the existing `ElkLayout` and `TreeLayout` implementations.
- Archi adapter changes: map visual instances and execute an atomic bounds command.
- OSGi or packaging changes: contribute a command, handler, and context-menu entry in
  `org.archilayout.archi`; distribution verification is separate.
- The chooser supplies the selected graph computation to the same host mapping and command
  application. No routing control is exposed.

## 7. Archi Integration Impact

- Editor or selection behavior: obtain the active `IDiagramModelEditor` and GEF selection.
- Diagram mapping and coordinates: use parent-relative bounds and figure measurements for automatic
  sizes; require a verified content area for supported nested selections.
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

- 🟡 **Q-01** — How will general nesting and optional routing preserve boundary edges and unrelated
  connections? Define and verify that policy in the nesting and routing feature.
  - Status: **Open**
