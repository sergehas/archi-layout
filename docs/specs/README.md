# Feature lifecycle and roadmap

This roadmap tracks the work required by
[the plugin delivery issue](https://github.com/sergehas/archi-layout/issues/2). GitHub issues record
discussion, dependencies, and verification evidence. Feature specifications define behavior before
implementation.

## Lifecycle

The roadmap is the status index. The linked GitHub issue records discussion, dependencies,
decisions, and milestone evidence. The user approves each status transition; an explicit request to
make a specific transition counts as approval when its prerequisites are met.

1. **Intent**: Record the problem and intended outcome in a GitHub issue and add a roadmap row
   linked to it. A spec and spec badge do not yet exist; use `—` in the Specification column and an
   Intent badge in the roadmap.
2. **Draft**: Create `SPEC.md` from the issue. Define behavior and independently verifiable success
   and error criteria.
3. **Reviewed**: Review the spec against applicable host APIs, dependencies, risks, and acceptance
   criteria. Record the review outcome and resolve blocking questions before promotion.
4. **Ready**: Approve a current `TEST-PLAN.md` covering every criterion and, for nontrivial work, a
   current `IMPLEMENT.md`. Resolve blocking dependencies and record plan approvals before promotion.
5. **In Progress**: Implement and verify the approved scope. A completed slice does not complete the
   whole feature.
6. **Done**: Complete every acceptance criterion and record passing verification and evidence in the
   test plan and linked issue. Distinguish OSGi tests from tests in an installed Archi application;
   an unverified required check prevents Done.
7. **Blocked**: Record the blocker, impact, next action, and preceding status in the linked issue or
   spec. Resume that status after the blocker is resolved and the user confirms.

For an existing In Progress feature, plan its remaining scope without resetting its status. Existing
evidence may satisfy completed criteria, but remaining work needs a current test plan and, where
applicable, implementation plan. Do not treat missing historical plans as completed or as grounds to
mark the feature Done.

At each approved transition, update the roadmap status and badge and, when `SPEC.md` exists, its
front matter status, badge, and last-updated date. Update the linked issue at milestones and when
blocked; obtain permission before changing a GitHub issue. If the recorded statuses conflict, report
the mismatch and ask which state is authoritative before changing them. For an Intent blocked before
a spec exists, the roadmap and issue are sufficient.

## Lifecycle documents and changes

Store the plans required for Ready in the feature spec directory. Work is nontrivial when it spans
modules, changes Archi/OSGi integration or packaging, requires multiple delivery slices, or has
significant technical decisions or dependencies. If the classification is unclear, ask the user. For
a simple feature, record the technical approach in the spec's impact sections instead.

`SPEC.md` is the source of truth for behavior. `IMPLEMENT.md` describes the technical approach and
slices; `TEST-PLAN.md` maps each criterion to planned checks and their evidence. Record a
retrievable baseline for each plan: the spec commit and any relevant uncommitted changes, or a dated
snapshot of the applicable criteria, constraints, and approach. Record its approval, approver, date,
and scope. Before using an approval, compare the current spec and relevant implementation approach
with that baseline, ignoring status-only changes. Mark affected plans stale when behavior,
acceptance criteria, constraints, or the approach relevant to their coverage changes; revise and
obtain approval again. A new review is required when the change invalidates the spec review. Pause
affected work until the necessary approvals are renewed; do not silently downgrade an In Progress
feature.

Use the [spec-router skill](../../.github/skills/spec-router/SKILL.md) for a lifecycle handoff.

## Roadmap

| Work package              | Issue                                                   | Specification                      | Status      | Badge                                                                                                | Dependency |
| ------------------------- | ------------------------------------------------------- | ---------------------------------- | ----------- | ---------------------------------------------------------------------------------------------------- | ---------- |
| Lifecycle and feasibility | [#8](https://github.com/sergehas/archi-layout/issues/8) | This roadmap                       | Done        | ![Status: Done](https://img.shields.io/badge/status-Done-28A745?style=for-the-badge)                 | None       |
| Core and host integration | [#9](https://github.com/sergehas/archi-layout/issues/9) | [Spec](./host-integration/SPEC.md) | In Progress | ![Status: In Progress](https://img.shields.io/badge/status-In%20Progress-007EC6?style=for-the-badge) | #8         |
| Layered layout and dialog | [#5](https://github.com/sergehas/archi-layout/issues/5) | [Spec](./layered/SPEC.md)          | In Progress | ![Status: In Progress](https://img.shields.io/badge/status-In%20Progress-007EC6?style=for-the-badge) | #9         |
| Tree and grid             | [#6](https://github.com/sergehas/archi-layout/issues/6) | [Spec](./tree-grid/SPEC.md)        | In Progress | ![Status: In Progress](https://img.shields.io/badge/status-In%20Progress-007BFF?style=for-the-badge) | #5, #7     |
| Star and clusters         | [#4](https://github.com/sergehas/archi-layout/issues/4) | [Spec](./star-cluster/SPEC.md)     | In Progress | ![Status: In Progress](https://img.shields.io/badge/status-In%20Progress-007BFF?style=for-the-badge) | #5, #7     |
| Nesting and routing       | [#7](https://github.com/sergehas/archi-layout/issues/7) | [Spec](./nesting-routing/SPEC.md)  | Blocked     | ![Status: Blocked](https://img.shields.io/badge/status-Blocked-DC3545?style=for-the-badge)           | #9         |
| Distribution              | [#3](https://github.com/sergehas/archi-layout/issues/3) | [Spec](./distribution/SPEC.md)     | Done        | ![Status: Done](https://img.shields.io/badge/status-Done-28A745?style=for-the-badge)                 | #8         |

## Current milestone

Complete and verify flat-diagram integration for all five modes, then support nesting and routing.
See the [host integration](./host-integration/SPEC.md) and
[nesting and routing](./nesting-routing/SPEC.md) specifications for the current scope and blocker.

## Verification evidence

Feature-specific coverage and evidence are recorded in the test plans:

- [Host integration](./host-integration/TEST-PLAN.md) — draft; review has blockers.
- [Layered layout and dialog](./layered/TEST-PLAN.md) — approved.
- [Tree and grid](./tree-grid/TEST-PLAN.md) — draft; review has blockers.
- [Star and clusters](./star-cluster/TEST-PLAN.md) — draft; review has blockers.
- [Distribution](./distribution/TEST-PLAN.md) — completion evidence.

The [nesting and routing issue](https://github.com/sergehas/archi-layout/issues/7) records its
blockers and preceding status.
