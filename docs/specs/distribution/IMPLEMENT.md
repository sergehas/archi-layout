# Implementation Plan: Installable Archi plugin distribution

- Spec: [SPEC.md](./SPEC.md)
- Test plan: [TEST-PLAN.md](./TEST-PLAN.md), approved on 2026-12-31.
- Reviewed baseline: 2026-12-31 review in the spec. The dated snapshot below records the reviewed
  criteria and constraints, including the uncommitted spec changes.
- Approval: Approved by @SHASSOUN_CGEMU on 2026-12-31 for the approach and delivery slices below.

## Reviewed baseline snapshot

- Build a local `.archiplugin` containing required runtime bundles, notices, source information, and
  the root `archi-plugin` marker. CI reports build failures.
- Record build and integration results for Windows, macOS, and Linux. Verify installation, layout,
  undo, redo, upgrade, and removal in Archi 5.12.1 on Windows; record the result.
- Document installation, upgrade, and removal, including warnings that other-plugin compatibility
  and installed-host behavior on macOS and Linux are unverified.
- Exclude the local-only sample model and do not depend on developer-specific paths or
  configuration. Preserve upstream notices in bundled JARs.
- Public distribution is out of scope and requires separate authorization. Before it, manually check
  bundled third-party versions, applicable license texts and notices, and corresponding source
  links.
- Do not add reproducibility checks, exhaustive packaging-failure tests, or an archive validation
  framework. R-03 and R-04 are accepted risks, not verified compatibility.

## Technical approach

- Reuse the existing Maven/Tycho packaging, CI checks, Linux startup smoke test, and reported
  Windows installed-host test. Do not equate the smoke test with installation through Archi.
- Use the Archi 5.12.1 plugin manager behavior and existing installation notes to document
  maintenance. Verify the actual upgrade and removal steps before documenting them.
- Map the existing archive, CI, and Windows evidence to each applicable criterion. Check whether the
  evidence applies to the relevant implementation; verify any remaining gaps without repeating
  checks solely to create new records.
- CI run [52983700920](https://github.com/sergehas/archi-layout/actions/runs/52983700920) passed the
  three-platform checks. A later run was not successful; do not treat the earlier run as evidence
  for subsequent changes without checking its relevance.
- Keep core, ELK, and Archi adapter behavior unchanged unless verification identifies a defect
  within this distribution scope. Apply diagram changes through the existing host undo mechanism.

## Delivery slices

| Slice                         | Spec criteria                                                                                                     | Modules and changes                                                                                              | Dependencies                                                         | Verification handoff                                                                                    |
| ----------------------------- | ----------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------- |
| Maintenance documentation     | Windows installation and upgrade/removal; compatibility warnings                                                  | Update the root README with verified upgrade and removal steps; retain existing warnings.                        | Confirm Archi 5.12.1 plugin manager behavior.                        | `test-planner`: review documentation against host behavior and recorded Windows result.                 |
| Evidence and remaining checks | Archive contents, CI failure reporting, three-platform checks, Windows installed-host behavior, and explicit gaps | Use existing build, CI, and host evidence; address only gaps identified against the spec.                        | Approved plans; evidence must apply to the relevant implementation.  | `test-planner`: map every criterion and constraint to evidence; record any remaining checks.            |
| Completion                    | All criteria and lifecycle records                                                                                | Record results, align issue #3 with the agreed scope when permitted, and synchronize status only after approval. | All required checks pass; issue update permission and Done approval. | `test-planner`: record results and evidence; retain In Progress if evidence or permissions are missing. |
