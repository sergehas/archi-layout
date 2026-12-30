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

| Work package              | Issue                                                   | Specification                      | Status      | Dependency |
| ------------------------- | ------------------------------------------------------- | ---------------------------------- | ----------- | ---------- |
| Lifecycle and feasibility | [#8](https://github.com/sergehas/archi-layout/issues/8) | This roadmap                       | In Progress | None       |
| Core and host integration | [#9](https://github.com/sergehas/archi-layout/issues/9) | [Spec](./host-integration/SPEC.md) | In Progress | #8         |
| Layered layout and dialog | [#5](https://github.com/sergehas/archi-layout/issues/5) | [Spec](./layered/SPEC.md)          | In Progress | #9         |
| Tree and grid             | [#6](https://github.com/sergehas/archi-layout/issues/6) | [Spec](./tree-grid/SPEC.md)        | In Progress | #5         |
| Star and clusters         | [#4](https://github.com/sergehas/archi-layout/issues/4) | [Spec](./star-cluster/SPEC.md)     | In Progress | #5         |
| Nesting and routing       | [#7](https://github.com/sergehas/archi-layout/issues/7) | [Spec](./nesting-routing/SPEC.md)  | Draft       | #9         |
| Distribution              | [#3](https://github.com/sergehas/archi-layout/issues/3) | To be drafted                      | Blocked     | #8         |

## Current milestone

Complete the flat-diagram host slice and its coverage, then connect the remaining layout modes and
support nesting and routing. The private model is ignored; the two approved demo files remain
untracked.

Distribution is blocked pending a qualified review of the project license and the actual ELK/Xbase
dependency combination. The available evidence identifies a compatibility question, not a proven
prohibition. Do not distribute dependencies or change the project license without a decision. Pure
tree, grid, star, and cluster calculations can be developed independently; their host integration
remains dependent on the layered vertical slice.

## Verification evidence

- `pwsh -NoProfile -File scripts\verify-archi.ps1` passed locally with JDK 21 after putting the
  directory containing both Node.js and npm first on `PATH`: 28 pure-layout and 45 host OSGi tests
  passed, along with the 90% branch and method coverage checks per Java source file.
- Focused grid, tree, star, and cluster OSGi tests passed; the core and ELK coverage checks pass
  against the current local execution data. These layout modes are not yet exposed in Archi.
- The flat layered host slice includes an approved demo model rejection test; these OSGi tests are
  not installed-host tests.
- Current CI runs OSGi tests on Windows, macOS, and Linux; it does not yet verify an installed Archi
  application.
- Archi 5.12.1 source contains diagram editor context-menu contributions, a GEF command stack,
  nested-bounds and bendpoint helpers, and an `.archiplugin` installer. Runtime dependency closure
  and installed-host behavior remain unverified.
- The official portable Windows host archive was downloaded locally and its SHA-256 matched the
  release metadata. The host has not been launched or used to install the plugin.
- Connection router mode is diagram-wide. Manhattan routing ignores stored bendpoints, so the
  optional routing policy must avoid silently changing the appearance of unrelated connections.
