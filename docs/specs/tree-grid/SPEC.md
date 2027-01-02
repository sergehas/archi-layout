---
Status: In Progress
Owner: project contributors
Last updated: 2027-01-02
Related ADRs: 0001, 0002, 0004, 0005
---

# Feature: Tree and grid layouts

![Status: In Progress](https://img.shields.io/badge/status-In%20Progress-007BFF?style=for-the-badge)

## 1. Summary

Add deterministic tree and grid arrangements for visual instances in an Archi diagram. These modes
use the shared integration, nesting, routing, and undo contracts.

## 2. Goals and Non-goals

### Goals

- Arrange any valid directed graph as a spanning forest without removing connections.
- Arrange visual instances in a regular, nonoverlapping grid.
- Give all four directions a defined, testable meaning.
- Support nested containers and the shared optional routing behavior.

### Non-goals

- Altering semantic model elements or their relationships.
- Automatically changing connections into a tree in the model.
- Repairing host command history or guaranteeing recovery after host exceptions
  ([ADR 0005](../../adr/0005-delegate-undo-history-and-host-failure-recovery-to-archi.md)).

## 3. Epic

A diagram author can choose a tree or grid arrangement without manually moving each visual instance.

## 4. User Stories and Acceptance Criteria

- As a diagram author, I want a hierarchy to flow in my chosen direction.
  - Given a directed graph, When tree layout is applied, Then each forest child is placed after its
    parent in the chosen direction and node bounds do not overlap.
  - Given a cycle, multiple parents, self-loops, or parallel connections, When tree layout is
    applied, Then a deterministic forest is used for positions and every original connection remains
    in the diagram.
  - Given disconnected visual instances, When tree layout is applied, Then each is arranged in a
    nonoverlapping tree or singleton component.
- As a diagram author, I want a regular grid when relationship order is not important.
  - Given valid visual instances of unequal sizes, When grid layout is applied, Then every instance
    occurs exactly once and their bounds do not overlap.
  - Given the same graph and options twice, When either layout is computed, Then the positions are
    identical.
  - Given each of the four directions, When grid layout is applied, Then items fill each row or
    column in the selected direction before continuing to the next row or column.
- As a diagram author, I want errors to leave my diagram unchanged.
  - Given invalid graph input, When either layout is requested, Then it is rejected before writing,
    an actionable error is reported, and no diagram change is applied.
  - Given an empty input graph, When either pure layout is computed, Then it returns no positions.

## 5. Business Rules

- Sort visual-instance IDs for deterministic tie-breaking; do not identify nodes by semantic model
  element.
- Build the spanning forest breadth-first, visiting outgoing neighbors by ID. Start with zero
  incoming-degree roots ordered by ID; start another tree at the smallest unvisited ID when a cycle
  has no remaining root. Count self-loops in incoming degree when selecting roots.
- Ignore self-loops and repeated edges when choosing forest parents, but preserve all connections in
  the model and in routing.
- Grid order is by visual-instance ID. The number of cells along the fill axis is the ceiling of the
  square root of the number of instances. Cell dimensions and spacing must accommodate the largest
  instance in the corresponding row or column.
- The configuration supplies positive spacing. Direction changes the primary layout axis and
  ordering; it must not rotate visual instances or change their dimensions.
- Layout eligible sibling instances within their parent; nested coordinate and resize policies are
  governed by the host integration and nesting/routing specifications.
- All plugin-owned commands follow the
  [shared undo and host-failure contract](../../adr/0005-delegate-undo-history-and-host-failure-recovery-to-archi.md).
  Normal successful undo/redo is required; host recovery is not.

## 6. Domain and Module Impact

- Core types: reuse `Graph`, `Node`, `Edge`, `Direction`, and `Position`, extending shared contracts
  only when required by reviewed integration specs.
- ELK changes: use the existing layered adapter for the directed spanning forest.
- Archi adapter changes: expose both modes through the shared layout dialog and undoable host
  command.
- OSGi or packaging changes: include any new verified runtime dependencies in the distribution.

## 7. Archi Integration Impact

- Editor or selection behavior: use the shared selection-or-active-diagram policy.
- Diagram mapping and coordinates: use stable visual-instance IDs and parent-local coordinates.
- Undo/redo behavior: all geometry changes, including container resizing and optional routes, form
  one operation.
- Error handling: reject invalid input before applying any diagram changes. Propagate host failures
  and report them through the applicable plugin or host mechanism.

## 8. Test Strategy

- Unit or pure layout tests: exact deterministic order, unequal sizes, all directions, disconnected
  graphs, cycles, multiple parents, self-loops, duplicate IDs, and missing endpoints.
- Adapter tests: repeated semantic elements, selection and nested container coordinates.
- OSGi or host integration tests: select each mode, apply it, undo, redo, and test routing options.
  Use the shared integration checks for host-failure reporting, not algorithm-specific recovery
  tests.
- Coverage: 90% branch and method coverage per Java source file.

## 9. Risks

- 🟡 **R-01** — Dense or large diagrams may require more space than their current containers; use
  the shared resize policy and verify bounds before applying.
  - Status: **Open**

## 10. Open Questions

- 🟡 **Q-01** — Which backend provides the specified deterministic output without unnecessary
  runtime dependencies?
  - Status: **Resolved** — Use ELK Layered for the spanning forest and a small host-neutral grid
    arrangement, as recorded in [ADR 0004](../../adr/0004-use-specialized-layouts-alongside-elk.md).

## Review Record

- Date: 2027-01-02
- Reviewer: Copilot
- Scope: Shared undo and host-failure contract only.
- Baseline: Commit `c486b3680cc2f49e4484251240ceacdb9601b2aa` plus this dated contract revision.
- Outcome: User approved ADR 0005 and documentation alignment. Affected historical plan baselines
  are stale for this contract; full-feature review and approvals remain pending. Geometry, routing,
  algorithm requirements, and In Progress status are unchanged.
