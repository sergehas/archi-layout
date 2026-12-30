---
Status: In Progress
Owner: project contributors
Last updated: 2026-12-30
Related ADRs: 0001, 0002, 0003
---

# Feature: Host-neutral layout and Archi diagram integration

![Status: In Progress](https://img.shields.io/badge/status-In%20Progress-007EC6?style=for-the-badge)

## 1. Summary

Allow an Archi user to arrange visual instances in the active diagram through a host-independent
layout service and apply the result as one undoable operation. The first layered slice is limited to
flat diagrams and selections, with explicit rejection of unsupported geometry. Full nesting and
routing support remains outside that slice and requires verification.

## 2. Goals and Non-goals

### Goals

- Preserve visual-instance identity, diagram semantics, containment, and unselected objects.
- Define host-neutral input, options, output, and validation contracts as needed by the layouts.
- Support the active diagram, selected objects, nested containers, and atomic undo/redo.
- Surface invalid input, stale snapshots, unsupported objects, and application failures.

### Non-goals

- Exchange-format XML import/export or a command-line interface.
- Publishing a release.

## 3. Epic

An Archi user can apply a validated diagram layout without changing semantic model relationships.

## 4. User Stories and Acceptance Criteria

- As a diagram author, I want my selection laid out so that I can reorganize part of a diagram.
  - Given eligible selected visual instances, When layout succeeds, Then only the selected instances
    and explicitly permitted containing geometry change.
  - Given a nonempty selection with no eligible visual instances, When layout is requested, Then an
    actionable error is shown and the whole diagram is not laid out.
- As a diagram author, I want an empty selection to mean the active diagram.
  - Given no selection, When layout succeeds, Then eligible visual instances in the active diagram
    are arranged without changing other diagrams.
- As a diagram author, I want layout changes to be reversible.
  - Given a successful layout, When I undo once, Then all affected bounds and connection geometry
    return to their prior values.
  - Given an undone layout, When I redo once, Then all layout changes are restored.
  - Given an invalid result or a changed diagram snapshot, When layout is applied, Then an error is
    reported and no partial change is left behind.
- As a diagram author, I want nested objects handled correctly.
  - Given nested visual instances, When layout succeeds, Then containment is preserved and any
    needed container resizing is part of the same undoable operation.

## 5. Business Rules

- A layout node identifies a visual instance, not its semantic element.
- Selection is scoped to the current diagram and does not change model relationships.
- Node dimensions and result coordinates must be finite and valid; duplicate IDs and invalid edge
  endpoints are rejected.
- Existing connection bendpoints are preserved by default. Optional routing is specified and
  verified for every layout by the nesting and routing feature.
- The initial layered slice rejects selected-boundary edges, bent or locked connections, nested
  objects, and proposed overlaps with stationary objects. It never switches the diagram-wide router.
- A nonempty selection containing any unsupported item is rejected, not replaced by the diagram.

## 6. Domain and Module Impact

- Core types: extend `org.archilayout.core` graph, options, and result contracts as needed.
- ELK changes: adapt the existing `org.archilayout.elk.ElkLayout` to the verified contracts.
- Archi adapter changes: extend `org.archilayout.archi.ArchiGraphAdapter` and add host integration.
- OSGi or packaging changes: verify the exact bundle and extension requirements against Archi
  5.12.1.

## 7. Archi Integration Impact

- Editor or selection behavior: resolve the active editor and selection using supported host APIs.
- Diagram mapping and coordinates: map visual instances and nested local coordinates without moving
  descendants twice.
- Undo/redo behavior: apply bounds, container resizing, and applicable routing as one host command.
- Error handling: reject invalid or stale input and expose actionable errors without partial
  changes.
- Verified against Archi 5.12.1 source: `IDiagramModelEditor` exposes the model and GEF viewer;
  `SetConstraintObjectCommand` sets object bounds; the editor exposes its GEF `CommandStack`. Archi
  stores child bounds relative to their container. The initial slice rejects nesting instead of
  translating those coordinates.

## 8. Test Strategy

- Unit or pure layout tests: graph/result validation, identity, hierarchy, and selection boundaries.
- Adapter tests: model mapping, repeated semantic elements, coordinate conversion, and invalid
  input.
- OSGi or host integration tests: active editor, selection, commands, undo/redo, and error paths.
- Installed-host tests: exercise the plugin with a representative approved sample model.
- Coverage: 90% branch and method coverage per Java source file.

## 9. Risks

- 🔴 **R-01** — Full nested-coordinate and routing behavior is not verified; implement and prove
  those policies before accepting nested layouts.
  - Status: **Open**
- 🔴 **R-02** — The existing OSGi test runtime is not an installed Archi application; add an
  installed-host verification path.
  - Status: **Open**

## 10. Open Questions

- 🔴 **Q-01** — How should nested coordinates, resizing, and connection geometry be represented in a
  future full-featured layout? Define and test the policy against an installed Archi host.
  - Status: **Open**
- 🔴 **Q-02** — How should boundary connections and stationary obstacles be routed in a future
  layout? The initial slice rejects unsafe cases; define the expanded behavior before enabling it.
  - Status: **Open**
