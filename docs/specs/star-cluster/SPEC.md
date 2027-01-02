---
Status: In Progress
Owner: project contributors
Last updated: 2027-01-02
Related ADRs: 0001, 0002, 0004, 0005
---

# Feature: Star and cluster layouts

![Status: In Progress](https://img.shields.io/badge/status-In%20Progress-007BFF?style=for-the-badge)

## 1. Summary

Provide a single-center star and an automatic multi-cluster arrangement for diagram visual
instances. Both modes use connectivity to choose centers and share the host integration, routing,
and undo contracts.

## 2. Goals and Non-goals

### Goals

- Arrange all eligible visual instances around a deterministic, automatically selected center in
  star mode.
- Arrange each weakly connected component around its own center in cluster mode.
- Define all four direction settings for the radial arrangement.
- Support nested containers and shared optional routing.

### Non-goals

- Changing semantic model elements, connections, or their direction.
- Requiring users to manually select a center.
- Repairing host command history or guaranteeing recovery after host exceptions
  ([ADR 0005](../../adr/0005-delegate-undo-history-and-host-failure-recovery-to-archi.md)).

## 3. Epic

A diagram author can highlight highly connected visual instances and their surrounding context.

## 4. User Stories and Acceptance Criteria

- As a diagram author, I want one center selected automatically.
  - Given a graph with one highest-connectivity visual instance, When star layout is requested, Then
    that instance is the center and every other instance is placed around it without overlap.
  - Given equally connected candidates, When star layout is repeated, Then the same center and
    positions are selected each time.
  - Given disconnected instances, When star layout is applied, Then every instance is included
    exactly once.
- As a diagram author, I want separate clusters for disconnected components.
  - Given multiple weakly connected components, When cluster layout is applied, Then each component
    has its own center and its bounds do not overlap other component bounds.
  - Given isolated instances, When cluster layout is applied, Then each is retained as a singleton
    component.
- As a diagram author, I want direction and failure behavior to be predictable.
  - Given any supported direction and a star or cluster with at least one non-center instance, When
    either mode is applied, Then the first non-center visual rectangle center lies on the requested
    cardinal side of the selected center's rectangle center and remaining positions follow a
    deterministic order. For an empty input or a star or cluster containing only its center, radial
    direction does not apply because there is no non-center position.
  - Given invalid graph input, When layout is requested, Then it is rejected before writing, an
    actionable error is reported, and no diagram changes are applied.
  - Given an empty input graph, When either pure layout is computed, Then no positions are returned.

## 5. Business Rules

- Connectivity counts unique adjacent visual instances without regard to connection direction.
  Self-loops and repeated connections do not increase connectivity.
- Choose the highest-connectivity visual instance as center; break ties by visual-instance ID.
- Sort the remaining visual instances by graph distance from the center and then by ID. Place
  disconnected instances after reachable instances in single-center star mode.
- Cluster membership uses weak connectivity. Sort components deterministically by their center ID.
- Use visual rectangle centers for radial geometry, with the selected center's rectangle center as
  the radial origin. Direction controls the starting cardinal side of the radial ordering; visual
  instances retain their original dimensions and orientation.
- Positive spacing, nonoverlap, nested coordinates, optional routing, and one undoable host
  operation follow the shared layout contracts.
- All plugin-owned commands follow the
  [shared undo and host-failure contract](../../adr/0005-delegate-undo-history-and-host-failure-recovery-to-archi.md).
  Normal successful undo/redo is required; host recovery is not.

## 6. Domain and Module Impact

- Core types: reuse host-independent graph, direction, and position types where sufficient.
- ELK changes: none are required for host-independent radial arrangements.
- Archi adapter changes: expose both modes through the shared dialog and undoable command.
- OSGi or packaging changes: include any new verified runtime dependencies in the distribution.

## 7. Archi Integration Impact

- Editor or selection behavior: use the shared selection-or-active-diagram policy.
- Diagram mapping and coordinates: use stable visual-instance IDs and parent-local coordinates.
- Undo/redo behavior: node, container, and optional route changes form one operation.
- Error handling: reject invalid or unsupported input before changing the diagram. Propagate host
  failures and report them through the applicable plugin or host mechanism.

## 8. Test Strategy

- Unit or pure layout tests: center selection, deterministic ties, components, disconnected nodes,
  unequal sizes, nonoverlap, all directions, cycles, and invalid graphs.
- Adapter tests: visual-instance identity and nested coordinates.
- OSGi or host integration tests: apply both modes with both route settings, then undo and redo. Use
  the shared integration checks for host-failure reporting, not algorithm-specific recovery tests.
- Coverage: 90% branch and method coverage per Java source file.

## 9. Risks

- 🟡 **R-01** — Large clusters with differently sized instances may overlap if placement uses only
  center points; calculate and test rectangle bounds.
  - Status: **Open**

## 10. Open Questions

- 🟡 **Q-01** — Which algorithm satisfies deterministic radial ordering and nonoverlap without
  unnecessary dependencies?
  - Status: **Resolved** — Use a host-independent radial arrangement with conservative size-aware
    separation, as allowed by [ADR 0004](../../adr/0004-use-specialized-layouts-alongside-elk.md).

## Review Record

- Date: 2027-01-02
- Reviewer: Copilot
- Scope: Shared undo and host-failure contract only.
- Baseline: Commit `c486b3680cc2f49e4484251240ceacdb9601b2aa` plus this dated contract revision.
- Outcome: User approved ADR 0005 and documentation alignment. Affected historical plan baselines
  are stale for this contract; full-feature review and approvals remain pending. Geometry, routing,
  algorithm requirements, and In Progress status are unchanged.
