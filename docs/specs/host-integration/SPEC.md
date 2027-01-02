---
Status: In Progress
Owner: project contributors
Last updated: 2027-01-02
Related ADRs: 0001, 0002, 0004, 0004, 0005
---

# Feature: Host-neutral layout and Archi diagram integration

![Status: In Progress](https://img.shields.io/badge/status-In%20Progress-007EC6?style=for-the-badge)

## 1. Summary

Allow an Archi user to arrange visual instances in the active diagram through a host-independent
layout service and apply the result as one undoable operation. The current slice supports flat
diagrams, a narrowly verified nested sibling selection, and explicitly selected bounded containers.
Full nesting and routing support remains outside that slice and requires verification.

## 2. Goals and Non-goals

### Goals

- Preserve visual-instance identity, diagram semantics, containment, and unselected objects.
- Define host-neutral input, options, output, and validation contracts as needed by the layouts.
- Support the active diagram, selected objects, nested containers, and one undoable host operation.
- Surface invalid input, stale snapshots, unsupported objects, and application failures.

### Non-goals

- Exchange-format XML import/export or a command-line interface.
- Publishing a release.
- Repairing host command history or guaranteeing recovery after host exceptions, as defined by
  [ADR 0005](../../adr/0005-delegate-undo-history-and-host-failure-recovery-to-archi.md).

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
  - Given an invalid result or a changed diagram snapshot detected before execution, When layout is
    requested, Then an error is reported and no diagram change is applied.
- As a diagram author, I want nested objects handled correctly.
  - Given nested visual instances, When layout succeeds, Then containment is preserved and any
    needed container resizing is part of the same undoable operation.
  - Given an automatically sized container, When its children move, Then each automatic dimension
    stays `-1` even if its displayed size grows or shrinks.
  - Given a container with an explicit dimension, When layout succeeds, Then that dimension never
    becomes smaller.
  - Given selected siblings in a supported rectangular group, When their layout fits its verified
    content area, Then their parent bounds stay unchanged.
  - Given an explicitly selected container with an eligible bounded subtree, When layout succeeds,
    Then its descendants move with it without changing their local bounds, including when a
    descendant is also selected.
  - Given nested geometry that cannot be verified or would need resizing, When layout is requested,
    Then it is rejected without changing the diagram.

## 5. Business Rules

- A layout node identifies a visual instance, not its semantic element.
- Selection is scoped to the current diagram and does not change model relationships.
- Node dimensions and result coordinates must be finite and valid; duplicate IDs and invalid edge
  endpoints are rejected.
- Existing connection bendpoints are preserved by default. Optional routing is specified and
  verified for every layout by the nesting and routing feature.
- The current slice preserves connections, endpoints, stored bendpoints, and the diagram-wide
  router, including boundary and connection-to-connection links. Connections between selected
  objects or their represented subtrees become layout edges. It rejects proposed overlaps with
  stationary objects.
- A nested selection is supported only for siblings directly inside a top-level Archi `GroupFigure`
  with a rectangle border type, no label or image, and positive explicit dimensions. Require the
  live figure and content pane to match the model bounds with no insets. For solid, dashed, or
  dotted outlines of width 1–3, reserve an inset of line width plus one on all sides; a
  host-resolved default style is allowed when it resolves to a supported style. Keep all selected
  and stationary child rectangles inside that area; never resize the parent. Reject other nested
  selections and whole-diagram layouts containing nested objects.
- An explicitly selected container may move with its descendants when all dimensions are positive
  after measurement, every child rectangle fits its parent, and no descendant is locked.
  Automatically sized dimensions remain `-1` and their measurements must stay unchanged through
  execution, undo, and redo. Selected descendants of a selected ancestor are not moved
  independently. Connections within one selected subtree are not used as layout edges; links between
  selected subtrees are mapped to their selected roots.
- For future nested layout, preserve `-1` width and height independently. Allow Archi to grow or
  shrink automatic dimensions as child bounds change. When arranging a parent group, reserve at
  least the container's previous measured size for each automatic dimension. Explicit dimensions may
  expand when required but must never shrink.
- Determine safe child placement from the actual container content pane and figure geometry; do not
  assume a common label region for all shapes. Reject geometry when the required safe area cannot be
  established reliably.
- Selected connections are ignored when eligible visual instances are also selected. A nonempty
  selection without visual instances is rejected, not replaced by the diagram. Unsafe, locked, or
  foreign visual instances and other unsupported selections are rejected.
- One dialog selects layered, tree, grid, single-center star, or clusters, a direction, and finite
  positive spacing. It does not offer a routing control.
- All plugin-owned undoable actions follow the
  [shared undo and host-failure contract](../../adr/0005-delegate-undo-history-and-host-failure-recovery-to-archi.md).
  Normal successful undo/redo is required; recovery after host exceptions is not.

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
- Error handling: reject invalid or stale input before writing. Propagate application failures and
  expose actionable errors without claiming success or guaranteed recovery after a host exception.
- Verified against Archi 5.12.1 source: `IDiagramModelEditor` exposes the model and GEF viewer;
  `SetConstraintObjectCommand` sets object bounds; the editor exposes its GEF `CommandStack`. Archi
  stores child bounds relative to their container. The supported nested selection retains those
  coordinates and does not resize its parent.
- Eclipse requires the integration bundle to be a singleton for its extension declarations to be
  registered. An OSGi test checks the command, handler, and diagram-menu declarations and creates
  the registered handler. A separate isolated Windows host startup recorded the staged bundles, but
  did not exercise the menu or layout.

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

- 🔴 **Q-01** — How can a safe child-placement area be obtained for each container figure, including
  its shape and label after resizing? Establish a supported geometry policy and test it against an
  installed Archi host before expanding nested-layout support.
  - Status: **Open**
- 🔴 **Q-02** — How should boundary connections and stationary obstacles be routed in a future
  layout? The initial slice rejects unsafe cases; define the expanded behavior before enabling it.
  - Status: **Open**

## Review Record

- Date: 2027-01-02
- Reviewer: Copilot
- Scope: Shared undo and host-failure contract only.
- Baseline: Commit `c486b3680cc2f49e4484251240ceacdb9601b2aa` plus this dated contract revision.
- Outcome: User approved ADR 0005 and the documentation alignment. No host recovery is required.
  Independent full-feature review blockers, plan approvals, and In Progress status are unchanged.
