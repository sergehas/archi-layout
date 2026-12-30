---
Status: Draft
Owner: project contributors
Last updated: 2026-12-30
Related ADRs: 0001, 0002, 0003
---

# Feature: Nested containers and connection routing

![Status: Draft](https://img.shields.io/badge/status-Draft-6C757D?style=for-the-badge)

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
- Connections between selected and unselected objects require an explicit boundary policy; do not
  move an unselected endpoint.
- Diagram router choice and handling of connection-to-connection endpoints must be resolved before
  this spec becomes Ready.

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
