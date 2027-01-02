---
Status: Blocked
Owner: project contributors
Last updated: 2027-01-02
Related ADRs: 0001, 0002, 0004, 0005
---

# Feature: Nested containers and connection routing

![Status: Blocked](https://img.shields.io/badge/status-Blocked-DC3545?style=for-the-badge)

## 1. Summary

Offer independent layout, routing, and resize choices in the existing dialog. Repair supported
nested geometry bottom-up, resize containers to fit their content, and optionally recompute
diagram-wide connection routes. Unsupported items are preserved and reported while independent
supported repairs proceed.

## 2. Goals and Non-goals

### Goals

- Correctly translate coordinates between a visual instance and its containing diagram.
- Include container resizing and optional route changes in the same undoable operation.
- Offer routing with layered, tree, grid, star, and cluster layouts.
- Repair invalid but supported nested coordinates, sizes, and routes that users cannot correct
  through the Archi GUI.
- Report unsupported items without preventing independent supported repairs.

### Non-goals

- Changing semantic model elements, connections, or containment relationships.
- Guaranteeing repair of shapes, coordinates, or connection types whose geometry cannot be measured
  and represented reliably by the adapter.
- Repairing host command history or guaranteeing recovery after host exceptions
  ([ADR 0005](../../adr/0005-delegate-undo-history-and-host-failure-recovery-to-archi.md)).

## 3. Epic

A diagram author can safely arrange nested content and optionally recompute its connection routes.

## 4. User Stories and Acceptance Criteria

- As a diagram author, I want nested content to remain in its container.
  - Given a container and nested visual instances, When layout succeeds, Then their containment is
    unchanged and child coordinates are relative to the correct parent.
  - Given Resize is enabled and nested content needs more room, When layout succeeds, Then the
    required container resizing is part of the same undoable operation.
  - Given a selected container and selected descendant, When layout succeeds, Then the descendant is
    not moved twice.
- As a diagram author, I want routing to be optional and reversible.
  - Given routing is off, When any layout is applied, Then stored bendpoints remain unchanged.
  - Given automatic routing is on, When the operation succeeds, Then the diagram router is set to
    bendpoint routing and every supported connection in the active diagram is routed, including
    connections outside the selected layout scope.
  - Given a connection cannot be routed safely, When the operation succeeds for other items, Then
    that connection's existing bendpoints remain unchanged and a warning identifies it.
  - Given a successful operation, When it is undone and redone, Then affected bounds, container
    sizes, router setting, and bendpoints are restored exactly.
- As a diagram author, I want to choose layout, routing, and resizing independently.
  - **NR-01** — Given the dialog opens, When its controls are shown, Then the layout picker offers
    None and the five existing algorithms, defaulting to Layered; Routing has radio options None and
    Automatic Routing, defaulting to Automatic Routing; and Resize has radio options None and
    Resize, defaulting to Resize, with a margin input beside Resize set to 3 diagram units.
  - **NR-02** — Given I select None for layout, When the operation succeeds, Then node positions are
    not rearranged; enabled routing still applies and enabled resizing fits containers around their
    current child positions.
  - **NR-03** — Given Resize is selected, When nested children are in the operation scope, Then they
    are rearranged bottom-up using the selected layout algorithm before each container is resized to
    fit them plus the margin on all four sides.
  - **NR-04** — Given I enter a margin that is not a non-negative integer, When I confirm the
    dialog, Then an actionable validation error is shown and no operation runs.
  - **NR-05** — Given supported and unsupported items occur together, When the operation succeeds,
    Then it repairs supported items, preserves unsupported items, and reports each skipped item's
    identity and reason.
  - **NR-06** — Given an application failure occurs after planning, When the command runs, Then the
    failure is reported through the applicable plugin or host error mechanism without claiming
    success or guaranteed restoration of the diagram.

## 5. Business Rules

- Use visual-instance IDs and preserve all semantic relationships and connection endpoints.
- With Resize None, preserve the existing selected-container behavior: move the container with its
  unselected descendants, and do not move a selected descendant twice. With Resize enabled, arrange
  in-scope nested children bottom-up instead.
- Locked objects and geometry that cannot be measured or represented are unsupported items; skip the
  smallest affected subtree or connection, preserve it, and report it while continuing independent
  supported repairs. Automatic dimensions remain `-1` and require stable measurements through
  execution, undo, and redo.
- Connections crossing the selected layout boundary keep their endpoint positions fixed. When
  automatic routing is enabled, they are recomputed with other supported diagram connections.
- Layout scope follows the existing selection policy. With an empty selection, arrange eligible
  sibling groups from the innermost container outward. With a nonempty selection, arrange the
  selected scope; a selected ancestor and descendant are not independently moved twice. When Resize
  is selected, nested child groups in that scope are rearranged using the selected layout algorithm.
- Layout None disables node rearrangement. If Resize is enabled with layout None, fit containers
  around their current child positions without moving the children.
- Resize proceeds bottom-up. For each supported container, arrange its in-scope children, then
  resize the container to contain their bounds plus the same non-negative integer margin on the
  left, top, right, and bottom. Explicit dimensions may grow or shrink to fit; automatic dimensions
  remain `-1` and are managed by Archi.
- Repairable defects in supported geometry, including negative child-local positions, children
  outside their container, undersized containers, and overlaps, are normalized rather than treated
  as automatic reasons to skip the item. With automatic routing enabled, replace stored bendpoints
  when a supported connection is recomputed.
- Use current host measurements to prove figure bounds and content areas. Geometry that cannot be
  measured freshly, has non-positive dimensions, or cannot be represented within host coordinate
  limits is unsupported, not guessed. Skip the smallest affected container subtree or connection,
  preserve its bounds and bendpoints, report its identity and reason, and continue independent
  repairs.
- When automatic routing is enabled, set the active diagram's router to bendpoint routing and
  recompute supported routes for every connection in the active diagram, regardless of layout
  selection. Replace old bendpoints for connections that are successfully routed. Preserve
  bendpoints for skipped connections; changing the diagram-wide router may make those bends visible.
- Routing and resizing are independent of node layout. Routing None preserves the diagram router and
  all stored bendpoints. Resize None does not change container sizes or rearrange nested children.
- Plan all changes before applying them. A successful operation applies supported repairs and
  warnings as one undoable host operation under the
  [shared undo and host-failure contract](../../adr/0005-delegate-undo-history-and-host-failure-recovery-to-archi.md).
  Reject invalid or stale plans before writing; recovery after a host exception is not required.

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
  shapes, installed-host rendering, or integration as one undoable layout command.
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
  restore it when the invocation throws. This is historical characterization evidence, not a
  recovery guarantee. Issue #10 documents the accepted host limitation under ADR 0005.

### Candidate nested-layout policy

The following user-approved policy still needs implementation tests and installed-host verification:

- With an empty selection, arrange eligible sibling groups from the innermost container outward.
- With a nonempty selection, arrange the selected scope. If both an ancestor and its descendant are
  selected, process the descendant only as part of the ancestor's nested operation.
- With Resize enabled, use live host measurements, arrange child groups bottom-up, and fit each
  container to its children plus the requested margin. Explicit dimensions may grow or shrink;
  automatic dimensions remain `-1`.
- With layout None and Resize enabled, preserve child positions and fit containers around their
  existing child bounds.
- Skip and report the smallest subtree whose figure/content geometry cannot be measured or whose
  results cannot be represented; do not guess its safe area. Continue independent supported groups.
- For a sibling group, use connections between the group's represented subtrees for layout. Keep all
  unselected instance bounds and semantic relationships unchanged, except for necessary container
  resizing. When automatic routing is enabled, recompute supported connection routes throughout the
  active diagram as specified above.

### Candidate routing policy

The following user-approved policy still needs implementation tests and installed-host verification:

- With routing disabled, preserve stored bendpoints and the diagram-wide router exactly.
- With automatic routing enabled, change the diagram-wide router to bendpoint routing and compute
  orthogonal routes for every supported connection in the active diagram using planned endpoint
  positions. Replace old bendpoints only after a replacement route is available.
- Preserve existing bendpoints for unsupported connections and report them. The diagram-wide router
  change may make their stored bendpoints visible; this is an accepted limitation of best-effort
  routing.
- Apply the router setting and supported bendpoint changes in the same undoable command as layout
  and resize. Undo and redo restore the exact prior and resulting router settings and bendpoints.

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
- Error handling: distinguish repairable geometry from unsupported geometry; report skipped items,
  reject invalid plans before writing, and propagate/report host failures without recovery claims.

## 8. Test Strategy

- Unit or pure layout tests: containment repair, geometry normalization, route points, invalid
  inputs, partial supported-item planning, and every layout.
- Adapter tests: nested coordinate mapping, selection boundaries, connection endpoints, content-area
  measurement, and preservation of skipped items.
- OSGi or host integration tests: dialog defaults and validation, resize margins, routing and resize
  on/off, partial-repair warnings, normal router-state undo/redo, pre-write stale-snapshot
  rejection, and shared failure reporting. Host-history recovery is not a required check.
- Installed-host tests: verify visible routes, unchanged unselected bounds and semantic
  relationships, and the documented behavior of skipped connections in Archi 5.12.1.
- Coverage: 90% branch and method coverage per Java source file.

## 9. Risks

- 🔴 **R-01** — Archi's router setting is diagram-wide; verify that changing it to bendpoint
  routing, recomputing supported connections, and preserving skipped routes produces acceptable
  visible results for the whole diagram.
  - Status: **Open**
- 🔴 **R-02** — Archi's absolute-bendpoint helper does not support connection-to-connection
  endpoints; verify the best-effort skip-and-warn behavior for unsupported endpoints, self-loops,
  parallel connections, and other unsupported geometry.
  - Status: **Open**
- 🔴 **R-03** — Safe child placement after resizing all supported container shapes and labels is not
  established from the inspected host APIs; verify live content-area measurement and skip behavior
  before enabling general nesting and container resizing.
  - Status: **Open**
- 🔴 **R-04** — Host failures may leave partial state or lost undo/redo history; do not require
  plugin recovery.
  - Status: **Accepted host limitation** — See
    [ADR 0005](../../adr/0005-delegate-undo-history-and-host-failure-recovery-to-archi.md); #10 is
    not a routing-delivery gate.

## 10. Open Questions

- 🔴 **Q-01** — Does switching the diagram-wide router and replacing supported routes preserve the
  expected visible routes for supported and skipped connections in installed Archi 5.12.1? Verify
  rendering and undo/redo.
  - Status: **Open**
- 🔴 **Q-02** — Can live content-area measurements safely support bottom-up repair after resizing
  each supported container shape, including labels and automatic dimensions? Verify in installed
  Archi 5.12.1; skip shapes whose geometry cannot be established.
  - Status: **Open**

## Review Record

- Date: 2027-01-01
- Reviewer: Copilot
- Scope: Renewed review of dialog choices, defaults, nested repair, diagram-wide routing,
  unsupported-item handling, and error behavior.
- Outcome: User-approved requirements are incorporated. The feature remains Blocked because the host
  geometry, route rendering, and undo/redo risks above are not verified.
- Spec baseline: This dated revision records Layered / automatic routing / Resize defaults; a shared
  margin of 3 diagram units; diagram-wide bendpoint routing; bottom-up repair; and
  skip-preserve-warn handling for unsupported items. No implementation or issue status was changed.

### Shared contract review

- Date: 2027-01-02
- Reviewer: Copilot
- Scope: NR-06 and the shared undo/host-failure responsibility boundary only.
- Baseline: Commit `c486b3680cc2f49e4484251240ceacdb9601b2aa` plus the 2027-01-01 uncommitted
  requirements recorded above and this dated contract revision.
- Outcome: User approved ADR 0005 and documentation alignment. R-04 is an accepted external
  limitation, not a host-recovery prerequisite. Geometry and route-rendering blockers remain;
  Blocked status and the previously approved dialog/repair policies are unchanged.
- Plans: TEST-PLAN.md and IMPLEMENT.md do not yet exist for this feature. This scoped change does
  not create or approve full-feature plans.
