---
Status: Blocked
Owner: project contributors
Last updated: 2026-12-30
Related ADRs: 0001, 0002, 0004
---

# Feature: Nested containers and connection routing

![Status: Blocked](https://img.shields.io/badge/status-Blocked-DC3545?style=for-the-badge)

## 1. Summary

Preserve diagram containment while arranging visual instances, resize containers when needed, and
provide optional connection routing for every layout. Default behavior preserves stored bendpoints.

## 2. Goals and Non-goals

### Goals

- Correctly translate coordinates between a visual instance and its containing diagram.
- Include container resizing and optional route changes in the same undoable operation.
- Offer routing with layered, tree, grid, star, and cluster layouts.
- Avoid silently changing unrelated diagram objects or connections.

### Non-goals

- Changing semantic model elements, connections, or containment relationships.
- Automatically replacing the user's diagram-wide connection router without an explicit policy.

## 3. Epic

A diagram author can safely arrange nested content and optionally recompute its connection routes.

## 4. User Stories and Acceptance Criteria

- As a diagram author, I want nested content to remain in its container.
  - Given a container and nested visual instances, When layout succeeds, Then their containment is
    unchanged and child coordinates are relative to the correct parent.
  - Given nested content that needs more room, When layout succeeds, Then the required container
    resizing is part of the same undoable operation.
  - Given a selected container and selected descendant, When layout succeeds, Then the descendant is
    not moved twice.
- As a diagram author, I want routing to be optional and reversible.
  - Given routing is off, When any layout is applied, Then stored bendpoints remain unchanged.
  - Given routing is on and a supported diagram router, When any layout is applied, Then the
    affected connection routes are recalculated and applied with the node positions.
  - Given a successful operation, When it is undone and redone, Then affected bounds, container
    sizes, routing state, and bendpoints are restored exactly.
  - Given a route or geometry that cannot be safely represented, When layout is requested, Then an
    actionable error is shown and no partial changes are applied.

## 5. Business Rules

- Use visual-instance IDs and preserve all semantic relationships and connection endpoints.
- A selected container moves its unselected descendants as part of the container, without
  independently rearranging them.
- The current explicit-selection slice permits this only when all measured subtree dimensions are
  positive, every child rectangle fits its parent, and no descendant is locked. Automatic dimensions
  remain `-1` and require stable measurements through execution, undo, and redo. It maps connections
  between selected subtrees to their selected roots. It does not arrange those children or resize
  containers.
- Connections between selected and unselected objects require an explicit boundary policy; do not
  move an unselected endpoint.
- Diagram router choice and handling of connection-to-connection endpoints must be resolved before
  optional route recomputation is implemented.

### Host feasibility observations

- Archi's `DiagramModelUtils` adds ancestor bounds to convert a child to diagram coordinates and
  provides the inverse conversion. Its bendpoint helpers support object-to-object connections, not
  connection-to-connection endpoints.
- `AbstractContainerFigure` computes automatic container dimensions from the child extents plus
  padding and the figure's own minimum. Verify actual figure insets and labels before specifying
  explicit resize calculations.
- `SetConstraintObjectCommand` rejects negative child-local coordinates. Its simple bounds
  constructor does not adjust descendants automatically; explicitly compute each intended change and
  include it in the same compound operation.
- In bendpoint-router mode, the host helper can create relative bendpoints from absolute points
  after endpoint positions are known. Manhattan mode ignores stored bendpoints, so this alone does
  not establish a safe all-layout routing policy.
- In Manhattan mode, Archi installs one native router on the diagram's connection layer. A possible
  policy is to delegate recomputation to that router without changing stored bendpoints or the
  diagram-wide router; verify actual rerouting and undo behavior in the installed host first.
- A standalone Draw2D prototype produced orthogonal points between two rectangles, but produced a
  degenerate path for a self-loop using coincident default anchors. It does not establish a safe
  routing implementation; self-loops and actual Archi anchors need separate verification.
- Draw2D's graph `ShortestPathRouter` routed a prototype around a rectangular obstacle, but returned
  diagonal segments. It does not by itself satisfy the candidate orthogonal routing policy, and
  self-loops, parallel edges, boundary endpoints, and host anchor conversion remain unverified.
- The host-independent orthogonal router finds shortest paths around rectangle interiors, with
  caller-supplied obstacle clearance. It rejects coincident endpoints and routing grids over 262,144
  points. Tests include 100 seeded comparisons against an independent unit-grid search. This is a
  geometry component, not connection routing in Archi: anchor selection, conversion to relative
  bendpoints, affected-connection policy, undo/redo, and installed-host rendering remain unverified.
- Rectangular routing candidates now use side midpoints and perpendicular exit segments, expand
  obstacles by a specified clearance, and reject overlapping nodes or unsupported geometry. A
  detached Draw2D test converted one computed obstacle-avoiding route to Archi relative bendpoints
  at 50%, 100%, and 200% zoom. This does not verify actual Archi figure types, arbitrary anchor
  shapes, installed-host rendering, or atomic integration with a layout command.
- In an OSGi test with detached Draw2D rectangular figures, Archi's relative-bendpoint helper
  reproduced two planned bendpoints at 50%, 100%, and 200% zoom. Anchor coordinates varied by up to
  two diagram units; at 200% the endpoints differed by one unit from the adjoining horizontal
  segments. This test is not an installed-host rendering test and does not establish exact
  orthogonality under zoom.
- In a Windows host-test probe, a validated group label exposed text fragments through `TextFlow`.
  The figure's layout-validity check is protected, so the presence of fragments alone does not prove
  that their coordinates are current. A detached-figure pixel comparison passed for one top-label
  case, but stale styling, zoom, and geometry changes during application remain unverified. Labeled
  groups remain unsupported until a safe freshness and coordinate policy is verified.
- In detached Windows host tests of the uncommitted routing prototype, a listener failure during
  undo or redo restored the previous diagram state but caused GEF's command stack to lose the
  affected history entry. The stack removes the undo entry before invoking the command and does not
  restore it when the invocation throws. Issue #10 tracks a safe recovery and reporting policy.

### Candidate nested-layout policy

The following policy needs implementation tests and installed-host verification before it is
accepted:

- With an empty selection, arrange each sibling group from the innermost container outward.
- With a nonempty selection, arrange selected siblings within their existing parent. If both an
  ancestor and its descendant are selected, move the ancestor with its subtree instead of applying a
  second independent move to the descendant.
- Expand explicitly sized containing objects only when required, without moving them as part of the
  resize. Preserve automatic dimensions (`-1`); Archi may grow or shrink them as content changes.
  Reject a required resize when the container is locked or its new geometry is invalid.
- For a sibling group, use connections between the group's represented subtrees for layout. Keep all
  connections and unselected instance bounds unchanged, except for necessary container resizing.

### Candidate routing policy

The following policy needs a geometry prototype and installed-host verification before it is
accepted:

- With routing disabled, preserve stored bendpoints and the diagram-wide router exactly.
- In bendpoint-router mode, compute orthogonal routes for connections affected by the operation and
  convert the route points to host-relative bendpoints using the planned endpoint positions. Do not
  modify unaffected connections.
- In Manhattan-router mode, retain the native router and its stored bendpoints; verify that the host
  recomputes visible routes when endpoints move.
- Reject unsupported connection-to-connection routing before applying any changes rather than
  silently leaving an affected route unchanged. Preserve such connections when routing is disabled.

## 6. Domain and Module Impact

- Core types: represent hierarchy and route geometry without host model objects as needed.
- ELK changes: provide or coordinate routing for every supported layout mode.
- Archi adapter changes: map nested bounds and supported connection routes to and from host types.
- OSGi or packaging changes: include any required routing dependencies and notices.

## 7. Archi Integration Impact

- Editor or selection behavior: apply the shared selection-or-active-diagram policy.
- Diagram mapping and coordinates: handle parent-relative bounds and connection anchor coordinates.
- Undo/redo behavior: all affected node, container, bendpoint, and router-state changes form one
  operation.
- Error handling: reject unsafe geometry and unsupported routing combinations before applying.

## 8. Test Strategy

- Unit or pure layout tests: containment, geometry, route points, invalid inputs, and every layout.
- Adapter tests: nested coordinate mapping, crossings of selection boundaries, connection endpoints,
  and preservation of existing bendpoints.
- OSGi or host integration tests: resizing, routing on/off, undo/redo, and stale snapshots.
- Installed-host tests: verify visible routes and unchanged unrelated connections in Archi 5.12.1.
- Coverage: 90% branch and method coverage per Java source file.

## 9. Risks

- 🔴 **R-04** — A host listener failure during undo or redo can remove the command history entry
  even when diagram rollback succeeds; resolve the recovery and reporting policy in issue #10 before
  exposing route recomputation.
  - Status: **Open**
- 🔴 **R-03** — Safe child placement after resizing container shapes and labels is not established
  from the inspected host APIs; define and verify a conservative policy before enabling general
  nesting and container resizing.
  - Status: **Open**
- 🔴 **R-01** — Archi's Manhattan router ignores stored bendpoints and the router setting is
  diagram-wide; define and test a policy that does not silently alter unrelated connections.
  - Status: **Open**
- 🔴 **R-02** — Archi's absolute-bendpoint helper does not support connection-to-connection
  endpoints; determine supported geometry or reject it explicitly without partial updates.
  - Status: **Open**

## 10. Open Questions

- 🔴 **Q-01** — How can requested routes be made visible in Manhattan mode without changing
  unrelated connections? Verify host behavior and record the policy.
  - Status: **Open**
- 🟡 **Q-02** — How should boundary-crossing connections be routed while unselected endpoints stay
  fixed? Define measurable behavior using host coordinates.
  - Status: **Open**
