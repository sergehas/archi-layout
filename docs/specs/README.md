# Feature lifecycle and roadmap

This roadmap tracks the work required by
[the plugin delivery issue](https://github.com/sergehas/archi-layout/issues/2). GitHub issues record
discussion, dependencies, and verification evidence. Feature specifications define behavior before
implementation.

## Lifecycle

1. **Draft**: Write the feature spec, including independently testable success and error criteria.
2. **Reviewed**: Review the spec against the host APIs, dependencies, risks, and acceptance
   criteria.
3. **Ready**: Resolve blocking questions and confirm the prerequisites for implementation.
4. **In Progress**: Implement and verify the feature against its spec.
5. **Done**: Record passing verification and completed acceptance criteria in the issue.
6. **Blocked**: Record the blocker, its impact, and the next action. Resume the preceding state when
   it is resolved.

Keep the spec front matter, badge, and roadmap status synchronized. Update the roadmap and linked
issues at milestones and when blocked. Do not mark a feature Done without evidence; distinguish OSGi
tests from tests in an installed Archi application.

## Roadmap

| Work package              | Issue                                                   | Specification                      | Status      | Badge                                                                                                | Dependency |
| ------------------------- | ------------------------------------------------------- | ---------------------------------- | ----------- | ---------------------------------------------------------------------------------------------------- | ---------- |
| Lifecycle and feasibility | [#8](https://github.com/sergehas/archi-layout/issues/8) | This roadmap                       | In Progress | ![Status: In Progress](https://img.shields.io/badge/status-In%20Progress-007EC6?style=for-the-badge) | None       |
| Core and host integration | [#9](https://github.com/sergehas/archi-layout/issues/9) | [Spec](./host-integration/SPEC.md) | In Progress | ![Status: In Progress](https://img.shields.io/badge/status-In%20Progress-007EC6?style=for-the-badge) | #8         |
| Layered layout and dialog | [#5](https://github.com/sergehas/archi-layout/issues/5) | [Spec](./layered/SPEC.md)          | In Progress | ![Status: In Progress](https://img.shields.io/badge/status-In%20Progress-007EC6?style=for-the-badge) | #9         |
| Tree and grid             | [#6](https://github.com/sergehas/archi-layout/issues/6) | [Spec](./tree-grid/SPEC.md)        | In Progress | ![Status: In Progress](https://img.shields.io/badge/status-In%20Progress-007BFF?style=for-the-badge) | #5         |
| Star and clusters         | [#4](https://github.com/sergehas/archi-layout/issues/4) | [Spec](./star-cluster/SPEC.md)     | In Progress | ![Status: In Progress](https://img.shields.io/badge/status-In%20Progress-007BFF?style=for-the-badge) | #5         |
| Nesting and routing       | [#7](https://github.com/sergehas/archi-layout/issues/7) | [Spec](./nesting-routing/SPEC.md)  | Blocked     | ![Status: Blocked](https://img.shields.io/badge/status-Blocked-DC3545?style=for-the-badge)           | #9         |
| Distribution              | [#3](https://github.com/sergehas/archi-layout/issues/3) | [Spec](./distribution/SPEC.md)     | Blocked     | ![Status: Blocked](https://img.shields.io/badge/status-Blocked-DC3545?style=for-the-badge)           | #8         |

## Current milestone

Complete and verify the flat-diagram integration for all five modes, then support nesting and
routing. The private model is ignored; the two approved demo files are tracked.

General nested layout is blocked on a supported way to determine safe child placement for each
container shape and its labels. Selected siblings in a fixed-size, unlabeled rectangular group have
limited support without container resizing. Existing connections are preserved without recomputing
routes. Explicitly selected containers can also move with their bounded, unlocked subtrees; their
descendants are not independently arranged. Automatic dimensions require stable figure measurements
and remain automatic.

Distribution is blocked pending a qualified review of the project license and the actual ELK/Xbase
dependency combination. The available evidence identifies a compatibility question, not a proven
prohibition. Do not distribute dependencies or change the project license without a decision. Pure
tree, grid, star, and cluster calculations and the flat host slice can be developed independently.

## Verification evidence

- `pwsh -NoProfile -File scripts\verify-archi.ps1` passed locally with JDK 21 after putting the
  directory containing both Node.js and npm first on `PATH`: 38 pure-layout and 87 host OSGi tests
  passed, along with the 90% branch and method coverage checks per Java source file.
- The all-mode configuration dialog was tested in the host OSGi runtime, not an installed Archi
  application.
- The host tests include connection preservation, limited nested sibling selection, and movement of
  explicitly selected bounded containers with their descendants.
- The flat layered host slice includes an approved demo model rejection test; these OSGi tests are
  not installed-host tests.
- CI for the initial host slice passed on Windows and Linux but failed on macOS with an SWT
  `Invalid thread access` error during UI test setup. The same setup error occurred on
  `macos-latest` in
  [run 52765795035](https://github.com/sergehas/archi-layout/actions/runs/52765795035). CI does not
  verify an installed Archi application.
- Archi 5.12.1 source contains diagram editor context-menu contributions, a GEF command stack,
  nested-bounds and bendpoint helpers, and an `.archiplugin` installer. Runtime dependency closure
  and installed-host behavior remain unverified.
- The official portable Windows host archive was downloaded locally and its SHA-256 matched the
  release metadata. With bundles manually staged in isolated dropins, the host started and recorded
  the three project bundles. An initial run reported ignored extensions because the integration
  bundle was not a singleton; the manifest was corrected and an OSGi registry test now verifies the
  command, handler, and menu declarations. The fixed host startup did not repeat that warning. The
  menu and layout were not exercised in the host, and no archive was installed.
- An isolated OSGi resolver resolved the project bundles against the Windows host bundles plus five
  missing dependencies; removing any one of the five caused resolution to fail. This was not an
  installed-host or runtime-behavior test.
- Connection router mode is diagram-wide. Manhattan routing ignores stored bendpoints, so the
  optional routing policy must avoid silently changing the appearance of unrelated connections.
- A host-independent orthogonal geometry component is tested, but is not yet connected to the Archi
  command or exposed in the dialog.
