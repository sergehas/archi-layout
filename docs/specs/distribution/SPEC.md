---
Status: Blocked
Owner: project contributors
Last updated: 2026-12-30
Related ADRs: 0001, 0002, 0004
---

# Feature: Installable Archi plugin distribution

![Status: Blocked](https://img.shields.io/badge/status-Blocked-DC3545?style=for-the-badge)

## 1. Summary

Build a locally installable Archi 5.12.1 plugin, document its installation and removal, and verify
its runtime dependencies and behavior on supported platforms. The audited candidate shows no
specific license incompatibility; final archive contents and installed-host behavior still need
verification.

## 2. Goals and Non-goals

### Goals

- Produce one reproducible `.archiplugin` archive from the project build.
- Include the required runtime bundles, notices, and source-access information.
- Verify installation, layout execution, undo/redo, upgrade, and removal in Archi 5.12.1.
- Document Windows, macOS, and Linux prerequisites and installation steps.

### Non-goals

- Publishing a release without separate authorization.
- Changing the project license based on an unverified compatibility assumption.

## 3. Epic

An Archi user can install the layout plugin and use it without manually assembling dependencies.

## 4. User Stories and Acceptance Criteria

- As a diagram author, I want a local installation archive.
  - Given a supported build environment and verified dependencies, When packaging succeeds, Then it
    produces an `.archiplugin` containing all required runtime bundles, notices, and source-access
    information.
  - Given a missing bundle, unresolved dependency, invalid archive, or missing required notice or
    source-access information, When packaging is attempted, Then it fails with an actionable
    diagnostic and does not claim that an installable artifact was produced.
- As a diagram author, I want to install and remove the plugin.
  - Given a clean Archi 5.12.1 installation, When I install the archive and restart, Then the layout
    command is available and resolves its runtime dependencies.
  - Given an installed plugin, When I upgrade or uninstall it as documented, Then the expected
    version is active or removed after restart without damaging unrelated plugins.
- As a maintainer, I want verifiable platform support.
  - Given each supported operating system, When installed-host checks run, Then layout, undo, and
    redo are verified and the exact platform and result are recorded.
  - Given an unavailable platform or failed host check, When results are reported, Then the gap is
    explicit and the platform is not reported as verified.

## 5. Business Rules

- Never include the local-only sample model in archives, commits, CI uploads, or diagnostics.
- Resolve and inventory the actual runtime dependency closure and retain applicable notices.
- Do not publicly distribute an archive until its final dependency closure, notices, and source
  access have been verified.
- The archive must contain an `archi-plugin` entry at its root, as required by the Archi installer.
- Do not rely on absolute paths or a developer's existing Eclipse or Maven configuration.

## 6. Domain and Module Impact

- Core types: no behavior changes are required.
- ELK changes: include the verified runtime dependency closure without changing layout behavior.
- Archi adapter changes: package the active editor contribution and its dependencies.
- OSGi or packaging changes: add reproducible Maven/Tycho packaging and archive validation for the
  requirements above.

## 7. Archi Integration Impact

- Editor or selection behavior: verify that the installed command opens for a supported diagram.
- Diagram mapping and coordinates: use a representative approved sample in installed-host tests.
- Undo/redo behavior: verify one-command undo and redo in the installed application.
- Error handling: report failed dependency resolution, installation, or host verification
  explicitly.
- Archi's dropins installer requires the root `archi-plugin` entry and copies archive entries into
  its installation dropins directory. Verify upgrade and removal for the actual archive contents.
- The [installation notes](../../../README.md#installation) describe the source-verified menu path,
  but they are not evidence of an installed-host test.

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
This evidence does not establish a reproducible binary build.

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

This is an audit candidate, not an installed-host test or a release. Repeat the dependency, notice,
and source checks for every archive whose contents differ before public distribution.

## 8. Test Strategy

- Unit or pure layout tests: retain the existing graph and algorithm tests.
- Adapter tests: retain the host mapping and error-path tests.
- OSGi or host integration tests: verify runtime resolution and archive contents, then exercise the
  installed plugin on Windows, macOS, and Linux.
- Distribution tests: check the dependency inventory, notices, source access, archive structure, and
  missing-input failures; distinguish archive tests from installed-host checks.
- Coverage: 90% branch and method coverage per Java source file.

## 9. Risks

- 🔴 **R-01** — The candidate audit identified no specific license incompatibility. Reassess if the
  final dependency closure differs.
  - Status: **Resolved for the audited candidate**
- 🔴 **R-02** — The real host dependency closure and installed-host behavior are unverified;
  validate resolution and installation on each supported platform.
  - Status: **Open**
- 🟡 **R-03** — Shared runtime dependencies can affect other plugins during upgrade or removal; test
  the complete lifecycle with unrelated plugins present.
  - Status: **Open**

## 10. Open Questions

- 🔴 **Q-01** — Are the required notices and source links present for every dependency in the
  archive?
  - Status: **Resolved for the audited candidate** — Repeat the audit if its contents change.
- 🔴 **Q-02** — Can the existing CI runners perform genuine installed-host checks on all three
  platforms? Demonstrate the checks or record the unavailable environments.
  - Status: **Open**
