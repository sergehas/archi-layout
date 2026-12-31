---
Status: Done
Owner: project contributors
Last updated: 2026-12-31
Related ADRs: 0001, 0002, 0004
---

# Feature: Installable Archi plugin distribution

![Status: Done](https://img.shields.io/badge/status-Done-28A745?style=for-the-badge)

## 1. Summary

Build a locally installable Archi 5.12.1 plugin, document its installation and removal, and verify
its runtime dependencies and behavior. Completion requires an installed-host test on Windows and
build and integration checks on Windows, macOS, and Linux. Installed-host behavior on macOS and
Linux remains unverified. The audited candidate shows no specific license incompatibility; the
archive intended for any future public distribution needs a manual notice check.

## 2. Goals and Non-goals

### Goals

- Produce one `.archiplugin` archive from the project build.
- Include the required runtime bundles, notices, and source-access information.
- Verify installation, layout execution, undo/redo, upgrade, and removal in Archi 5.12.1.
- Document prerequisites and installation steps, and identify unverified installed-host platforms.

### Non-goals

- Publishing a release without separate authorization.
- Changing the project license based on an unverified compatibility assumption.
- Claiming installed-host verification on macOS or Linux without testing it.

## 3. Epic

An Archi user can install the layout plugin and use it without manually assembling dependencies.

## 4. User Stories and Acceptance Criteria

- As a diagram author, I want a local installation archive.
  - Given a supported build environment and verified dependencies, When packaging succeeds, Then it
    produces an `.archiplugin` containing all required runtime bundles, notices, and source-access
    information.
  - Given a build failure, When CI runs the build, Then the failure is reported.
- As a diagram author, I want to install and remove the plugin.
  - Given a clean Windows Archi 5.12.1 installation, When I install the archive and restart, Then
    the layout command is available and resolves its runtime dependencies.
  - Given an installed plugin on Windows, When I upgrade or uninstall it as documented, Then the
    expected version is active or removed after restart. The documentation warns that compatibility
    with other plugins has not been verified.
- As a maintainer, I want verifiable platform support.
  - Given Windows, macOS, and Linux build environments, When the build and integration checks run,
    Then each platform's result is recorded.
  - Given an installed Windows Archi 5.12.1 host, When installed-host checks run, Then installation,
    layout, undo, redo, upgrade, and removal are verified and the result is recorded.
  - Given an unavailable platform or failed check, When results are reported, Then the gap is
    explicit and the affected check is not reported as verified.

## 5. Business Rules

- Never include the local-only sample model in archives, commits, CI uploads, or diagnostics.
- Before public distribution, manually check the intended archive's bundled third-party versions,
  applicable license texts and notices, and links to the corresponding source versions. Preserve
  upstream notices in bundled JARs.
- The archive must contain an `archi-plugin` entry at its root, as required by the Archi installer.
- Do not rely on absolute paths or a developer's existing Eclipse or Maven configuration.
- Do not infer installed-host verification for one operating system from another.

## 6. Domain and Module Impact

- Core types: no behavior changes are required.
- ELK changes: include the runtime dependencies without changing layout behavior.
- Archi adapter changes: package the active editor contribution and its dependencies.
- OSGi or packaging changes: maintain Maven/Tycho packaging for the requirements above.

## 7. Archi Integration Impact

- Editor or selection behavior: verify that the installed command opens for a supported diagram.
- Diagram mapping and coordinates: use a representative approved sample in installed-host tests.
- Undo/redo behavior: verify one-command undo and redo in the installed application.
- Error handling: report failed dependency resolution, installation, or host verification
  explicitly.
- Archi's dropins installer requires the root `archi-plugin` entry and copies archive entries into
  its installation dropins directory. Verify upgrade and removal for the actual archive contents.
- The [installation notes](../../../README.md#installation) state the unverified platform and plugin
  compatibility limitations and link to the test evidence.

### Current verification evidence

- The user reports installing a locally built `--distribution-only` archive in a clean Archi 5.12.1
  installation on Windows and verifying the command, layout on an approved demo diagram, one-command
  undo and redo, upgrade to a different version, and removal. The upgraded version was confirmed
  after restart.
- [CI run 52983700920](https://github.com/sergehas/archi-layout/actions/runs/52983700920) passed
  build and integration checks on Windows, macOS, and Linux and a Linux startup smoke test. The
  smoke test staged archive contents in dropins; it did not use the plugin installer or exercise
  layout or the plugin lifecycle.
- This evidence does not establish installed-host behavior on macOS or Linux, or complete the notice
  check for an archive intended for public distribution.

### Preliminary dependency inventory

These five bundles were added to the isolated Windows resolver probe. They are candidates for the
plugin archive, not a confirmed final archive inventory.

| OSGi bundle                   | Version                 | Declared license | Matching source bundle                                                                                                                    |
| ----------------------------- | ----------------------- | ---------------- | ----------------------------------------------------------------------------------------------------------------------------------------- |
| `org.eclipse.elk.graph`       | `0.12.2`                | EPL-2.0          | [Source](https://download.eclipse.org/elk/updates/releases/0.12.2/plugins/org.eclipse.elk.graph.source_0.12.2.jar)                        |
| `org.eclipse.elk.core`        | `0.12.2`                | EPL-2.0          | [Source](https://download.eclipse.org/elk/updates/releases/0.12.2/plugins/org.eclipse.elk.core.source_0.12.2.jar)                         |
| `org.eclipse.elk.alg.common`  | `0.12.2`                | EPL-2.0          | [Source](https://download.eclipse.org/elk/updates/releases/0.12.2/plugins/org.eclipse.elk.alg.common.source_0.12.2.jar)                   |
| `org.eclipse.elk.alg.layered` | `0.12.2`                | EPL-2.0          | [Source](https://download.eclipse.org/elk/updates/releases/0.12.2/plugins/org.eclipse.elk.alg.layered.source_0.12.2.jar)                  |
| `org.eclipse.xtext.xbase.lib` | `2.44.0.v20260824-1228` | EPL-2.0          | [Source](https://download.eclipse.org/releases/2026-09/202609091000/plugins/org.eclipse.xtext.xbase.lib.source_2.44.0.v20260824-1228.jar) |

Each source bundle's manifest identifies the corresponding binary bundle and version. The Xbase
binary also references its
[source commit](https://github.com/eclipse-xtext/xtext/tree/40eeb0c0ffe059641f3b7ccfa1d4a8a2f3991d0d/org.eclipse.xtext.xbase.lib).
This evidence applies to the dependency versions identified in the probe.

- ELK layered requires the other three ELK bundles, Guava, EMF, and Xbase.
- The
  [ELK 0.12.2 project notice](https://raw.githubusercontent.com/eclipse-elk/elk/v0.12.2/NOTICE.md)
  also identifies GPL-3.0 as a conditional secondary license. The archived bundle manifests
  themselves declare EPL-2.0.
- The cached Xbase library requires Guava in the range `[33.6.0,34.0.0)`. The inspected official
  Windows host contains `com.google.guava_33.7.1.jre.jar`, whose version is within that range.
- [EPL-2.0 section 3](https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html) requires source
  availability and preservation of existing notices when distributing covered object code. Include
  the applicable license text and source links for the exact distributed versions.
- An isolated Equinox resolver loaded the official Windows host's installed bundle files, the three
  locally built project bundles, and those five cached dependencies. All eight added bundles
  resolved. Omitting any one of the five dependencies caused resolution to fail.
- This resolver probe did not start the plugin or test installation. It does not prove runtime
  behavior, complete packaging requirements, or resolution on the other platforms.
- A separate Windows probe started the portable host with those bundles manually staged in isolated
  dropins. The host recorded the project bundles, but the menu and layout were not exercised; no
  archive was installed. This does not establish an installable distribution.

### License audit of a candidate archive

A local audit candidate was assembled and checked against its actual contents. Its SHA-256 is
`a287e4a2de7f5299f7841adee7f08c001a703ba54c894fd8a63a5c20ac92fa41`. It contains:

- The three project bundles, licensed under MIT.
- The five EPL-2.0 bundles and exact versions listed above. Their original about notices remain in
  their unchanged JARs. The ELK source headers also declare a conditional GPL secondary license.
- Copies of MIT and EPL-2.0, a third-party notice identifying each EPL bundle and its source URL,
  and a report with binary and source SHA-256 values.

The archive's entry list and bytes were checked against the audited inputs; no bundle contains a
nested JAR. All five source downloads matched their cached source bundles byte for byte, and each
source manifest identified its corresponding binary and version. The source-header scan found
EPL-2.0 or EPL-2.0/GPL-3.0-or-later declarations in all 550 Java and Xtend source files examined.
Guava and EMF were supplied by the Windows host in the resolver probe; they are not in this archive.

This is an audit candidate, not an installed-host test or a release. Before public distribution,
manually check notices and source links against the archive intended for distribution.

## 8. Test Strategy

- Unit or pure layout tests: retain the existing graph and algorithm tests.
- Adapter tests: retain the host mapping and error-path tests.
- OSGi or host integration tests: run build and integration checks on Windows, macOS, and Linux;
  verify runtime resolution and exercise the installed plugin on Windows.
- Distribution checks: build the archive in CI and distinguish those checks from installed-host
  checks. Before public distribution, manually check the bundled notices and source links.
- Coverage: 90% branch and method coverage per Java source file.

## 9. Risks

- 🔴 **R-01** — The candidate audit identified no specific license incompatibility. Review the
  bundled dependencies and their notices before public distribution.
  - Status: **Resolved for the audited candidate**
- 🔴 **R-02** — An archive intended for public distribution may have incomplete notices or source
  links; manually check them against the bundled third-party versions before distribution.
  - Status: **Open** — A public distribution is not part of this feature.
- 🟡 **R-03** — Shared runtime dependencies can affect other plugins during upgrade or removal;
  document that compatibility with other plugins has not been verified.
  - Status: **Closed — risk accepted**. Compatibility has not been established for all other
    plugins.
- 🟡 **R-04** — Installed-host behavior on macOS and Linux is unverified; state this limitation in
  distribution documentation until those hosts are tested.
  - Status: **Closed — risk accepted**. These platforms have not passed installed-host tests.

## 10. Open Questions

- 🔴 **Q-01** — Are the required notices and source links present for every dependency in the
  archive?
  - Status: **Resolved for the audited candidate** — Check the archive intended for public
    distribution separately.
- 🔴 **Q-02** — Are installed-host checks required on all three platforms for completion?
  - Status: **Resolved** — The user requires an installed-host check on Windows and build and
    integration checks on Windows, macOS, and Linux. Do not claim installed-host verification on
    macOS or Linux without evidence.

## 11. Review and lifecycle

- Review date: 2026-12-31. Reviewer: Copilot, with scope decisions by the user.
- Outcome: reviewed with the Windows-only installed-host completion scope above. Remaining
  verification is implementation work, not a blocker to continuing.
- Review baseline: commit `d4f7b870fb8dc4a2a31fada282fcae24377d0c6e` plus this review's uncommitted
  changes. The reviewed scope is an archive with the same required entries and versions for
  identical inputs, dependency and notice checks, a Windows installation and lifecycle check,
  three-platform build and integration checks, and explicit unverified-platform reporting.
- The earlier Blocked record did not identify a preceding status. The user selected In Progress as
  the resumed status. Prepare and approve current test and implementation plans for the remaining
  work without resetting that status.
- Renewed review: 2026-12-31, by Copilot with user-approved risk decisions. R-03 and R-04 are closed
  as accepted risks, not as verified compatibility. The user replaced the blanket unrelated-plugin
  safety criterion with a documentation warning; the status remains In Progress.
- Superseded baseline snapshot: the archive must contain the required bundles, notices,
  source-access information, and root marker; identical inputs must produce the same required
  entries and versions; invalid or incomplete packaging must fail explicitly. Windows installed-host
  checks cover installation, layout, undo, redo, upgrade, and removal. Build and integration checks
  cover Windows, macOS, and Linux. Documentation must state the unverified platform and plugin
  compatibility limitations. The business rules in section 5 remain in force.
- Renewed review: 2026-12-31, by Copilot with user-approved simplification. Remove reproducibility
  and exhaustive packaging-failure requirements. Retain the CI build, Windows installed-host checks,
  three-platform build and integration checks, and explicit compatibility warnings. Before public
  distribution, manually check bundled third-party versions, applicable license texts and notices,
  and source links. No additional validation framework is required. This snapshot supersedes the
  earlier review baselines; status remains In Progress.
- Completion: the user approved Done on 2026-12-31. The [test plan](./TEST-PLAN.md) and
  [issue #3](https://github.com/sergehas/archi-layout/issues/3) record the evidence. Public
  distribution remains out of scope.
