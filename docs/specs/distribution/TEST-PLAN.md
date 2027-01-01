# Test Plan: Installable Archi plugin distribution

- Spec: [SPEC.md](./SPEC.md)
- Implementation plan: [IMPLEMENT.md](./IMPLEMENT.md), approved on 2026-12-31.
- Reviewed baseline: the 2026-12-31 spec review and the dated snapshot in the implementation plan.
  The approved approach reuses existing CI and Windows evidence, documents maintenance, and checks
  only remaining gaps. The spec and implementation plan include uncommitted changes.
- Approval: Approved by @SHASSOUN_CGEMU on 2026-12-31 for the scenarios and verification below.

## Acceptance-criterion coverage

The criteria below refer to the unnumbered acceptance criteria in spec section 4.

| Criterion                                       | Scenario and expected result                                                                                                             | Level and test location                                                   | Command or manual procedure                                                                                                             | Result and evidence                                                                                                                                                                                                                                 |
| ----------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Local archive: packaging succeeds               | The build produces an `.archiplugin` with the required runtime bundles, notices, and source information.                                 | Build and archive inspection; `layout-archi/src/assembly/archiplugin.xml` | Run `bash scripts/verify-archi.sh --distribution-only` if a relevant archive is not already available; inspect its entries and notices. | The existing local archive contains the expected entries and lists the five third-party versions and source links. See execution evidence below.                                                                                                    |
| Local archive: build failure is reported        | A failed build causes the CI verification and required-check jobs to report failure.                                                     | CI configuration and existing failed run; `.github/workflows/checks.yml`  | Inspect the verification and required-check outcomes; use existing failure evidence.                                                    | The script propagates Maven failures and the workflow fails required checks when verification fails. [Run 52980400650](https://github.com/sergehas/archi-layout/actions/runs/52980400650) demonstrates a failed Verify step and required-check job. |
| Install: clean Windows host                     | Installing the archive and restarting Archi 5.12.1 makes the command available with dependencies resolved.                               | Manual installed Archi on Windows                                         | Use the documented installation procedure and existing Windows result; do not treat OSGi tests as installed-host evidence.              | The user confirmed successful installation and command use on a clean Windows Archi 5.12.1 host.                                                                                                                                                    |
| Install: upgrade or uninstall                   | The expected plugin version is active or removed after restart; documentation warns that compatibility with other plugins is unverified. | Manual installed Archi on Windows and documentation review                | Use the reported upgrade/removal result; verify the documented steps against Archi 5.12.1.                                              | The user confirmed upgrade to a different version, the expected version after restart, and removal. Maintenance instructions are based on the pinned Archi source.                                                                                  |
| Platform support: build and integration checks  | Windows, macOS, and Linux checks pass and their results are recorded.                                                                    | CI build and integration tests                                            | Review the matrix results for the relevant implementation and run checks only if needed.                                                | [Run 52983700920](https://github.com/sergehas/archi-layout/actions/runs/52983700920) passed all three platforms. Product code and verification scripts are unchanged since that run; workflow configuration changed afterward.                      |
| Platform support: Windows installed-host checks | Installation, layout, undo, redo, upgrade, and removal work in Archi 5.12.1 on Windows.                                                  | Manual installed Archi on Windows                                         | Use the existing user-reported result and the maintenance documentation.                                                                | The user confirmed all actions, including layout on an approved demo diagram and one-command undo and redo.                                                                                                                                         |
| Platform support: unavailable or failed check   | Reports identify any missing or failed check without presenting it as verified.                                                          | CI result and documentation review                                        | Inspect the recorded results and platform warnings, including a failed or unavailable check.                                            | [Run 52990396991](https://github.com/sergehas/archi-layout/actions/runs/52990396991) records a cancelled macOS job and failed required checks. The README warns that macOS and Linux installed-host behavior is unverified.                         |

## Verification

- Execution evidence: `bash scripts/verify-archi.sh` passed on Windows with Java 21 in an isolated
  copy of the tracked source, using the existing pinned Archi source and target platform. It ran 38
  pure-layout tests and 97 host OSGi tests with no failures or skips; the per-file coverage checks
  passed. The working tree's existing build artifacts were not replaced.
- A one-off local Python `zipfile` inspection of the existing `.archiplugin` confirmed the root
  marker, all eight expected bundles, license and notice files, and five third-party version/source
  link entries. It found no unexpected or duplicate archive entries and no `.archimate` or
  `.archimate.zip` files inside bundled JARs. It did not establish source-link availability or
  installed-host behavior.
- The pinned Archi 5.12.1 source uses its dropins plugin manager. Its install operation accepts an
  archive and schedules older matching files for deletion; its uninstall operation acts on selected
  entries and schedules removal at shutdown. The README's maintenance instructions reflect these
  source-verified operations.
- Focused distribution check: use an existing relevant archive or run
  `bash scripts/verify-archi.sh --distribution-only`, then inspect its contents and root marker.
  Confirm the local-only sample model is excluded without copying it into diagnostics or reports.
- Repository verification and coverage gate: `bash scripts/verify-archi.sh` from the repository
  root; on headless Linux use `xvfb-run -a bash scripts/verify-archi.sh`. The script runs the
  project checks and enforces 90% branch and method coverage per Java source file. The isolated
  Windows run above passed; its scope excludes uncommitted documentation and instruction changes.
- Windows installed-host checks: the user confirmed the clean host, approved demo diagram, and
  one-command undo and redo. No repeat is required solely for recordkeeping.
- Configuration and documentation: confirm the build does not depend on developer-specific paths or
  configuration, and check the installation, upgrade, removal, and compatibility warnings.
- Public distribution is out of scope. Before any future public distribution, manually check the
  intended archive's bundled third-party versions, license texts and notices, and corresponding
  source links. No automated notice audit or reproducibility test is required.

## Gaps and decisions

- The local archive inspection did not establish whether source links are reachable; check them
  against the intended archive before any future public distribution.
- The successful three-platform run applies to the unchanged product code and verification scripts.
  Workflow configuration changed afterward; the later cancelled macOS job is not a pass.
- The user approved Done, and issue #3 was updated with the agreed scope and evidence, then closed
  at the user's request.
