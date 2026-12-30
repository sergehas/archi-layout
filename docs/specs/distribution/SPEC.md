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
its runtime dependencies and behavior on supported platforms. Packaging and distribution remain
blocked pending a qualified review of the actual dependency licenses.

## 2. Goals and Non-goals

### Goals

- Produce one reproducible `.archiplugin` archive from the project build.
- Include the required runtime bundles and appropriate license notices.
- Verify installation, layout execution, undo/redo, upgrade, and removal in Archi 5.12.1.
- Document Windows, macOS, and Linux prerequisites and installation steps.

### Non-goals

- Publishing a release without separate authorization.
- Changing the project license based on an unverified compatibility assumption.

## 3. Epic

An Archi user can install the layout plugin and use it without manually assembling dependencies.

## 4. User Stories and Acceptance Criteria

- As a diagram author, I want a local installation archive.
  - Given a supported build environment and reviewed dependency licenses, When the packaging command
    succeeds, Then it produces an `.archiplugin` containing all required runtime bundles and
    notices.
  - Given a missing bundle, unresolved dependency, invalid archive, or unapproved license decision,
    When packaging is attempted, Then it fails with an actionable diagnostic and does not claim that
    an installable artifact was produced.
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
- Do not distribute dependencies or change licensing until the compatibility decision is recorded.
- The archive must contain an `archi-plugin` entry at its root, as required by the Archi installer.
- Do not rely on absolute paths or a developer's existing Eclipse or Maven configuration.

## 6. Domain and Module Impact

- Core types: no behavior changes are required.
- ELK changes: include the verified runtime dependency closure without changing layout behavior.
- Archi adapter changes: package the active editor contribution and its dependencies.
- OSGi or packaging changes: add reproducible Maven/Tycho packaging and archive validation after the
  license decision.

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

- The cached ELK graph, core, common algorithms, and layered algorithms bundles are version `0.12.2`
  and declare EPL-2.0. Layered requires the other three bundles, Guava, EMF, and Xbase.
- The cached Xbase library is `2.44.0.v20260824-1228`, declares EPL-2.0, and requires Guava in the
  range `[33.6.0,34.0.0)`. The inspected official Windows host contains
  `com.google.guava_33.7.1.jre.jar`, whose version is within that range.
- An isolated Equinox resolver loaded the official Windows host's installed bundle files, the three
  locally built project bundles, and those five cached dependencies. All eight added bundles
  resolved. Omitting any one of the five dependencies caused resolution to fail.
- This resolver probe did not start the plugin or test installation. It does not prove runtime
  behavior, complete packaging requirements, license compatibility, or resolution on the other
  platforms. Verify those before packaging.
- A separate Windows probe started the portable host with those bundles manually staged in isolated
  dropins. The host recorded the project bundles, but the menu and layout were not exercised; no
  archive was installed. This does not establish an installable distribution.

## 8. Test Strategy

- Unit or pure layout tests: retain the existing graph and algorithm tests.
- Adapter tests: retain the host mapping and error-path tests.
- OSGi or host integration tests: verify runtime resolution and archive contents, then exercise the
  installed plugin on Windows, macOS, and Linux.
- Distribution tests: check the dependency inventory, notices, archive structure, and missing-input
  failures; distinguish synthetic archive tests from installed-host checks.
- Coverage: 90% branch and method coverage per Java source file.

## 9. Risks

- 🔴 **R-01** — The AGPL-3.0 project and the actual ELK/Xbase EPL-2.0 dependency combination need
  qualified compatibility review; resolve it before distributing dependencies.
  - Status: **Open**
- 🔴 **R-02** — The real host dependency closure and installed-host behavior are unverified;
  validate resolution and installation on each supported platform.
  - Status: **Open**
- 🟡 **R-03** — Shared runtime dependencies can affect other plugins during upgrade or removal; test
  the complete lifecycle with unrelated plugins present.
  - Status: **Open**

## 10. Open Questions

- 🔴 **Q-01** — What distribution and notice obligations apply to the exact dependency set? Obtain a
  qualified decision and record its scope before packaging.
  - Status: **Open**
- 🔴 **Q-02** — Can the existing CI runners perform genuine installed-host checks on all three
  platforms? Demonstrate the checks or record the unavailable environments.
  - Status: **Open**
