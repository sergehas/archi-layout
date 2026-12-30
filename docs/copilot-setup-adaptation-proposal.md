# Copilot Setup Adaptation

## Scope

This proposal covers only uncommitted additions under `.github`, including staged, unstaged and
untracked files, viewed against the current project documentation. It recommends adapting the setup
in place rather than replacing it wholesale. No setup files are changed by this report.

## Tasks

- **Root instructions:** Keep one concise entry point. Replace unresolved toolchain statements and
  unrelated VS Code/TypeScript assumptions with the documented Java 21, Maven/Tycho, Archi 5.12.1
  and ELK context. Remove the stale issue-tracker pointer; retain and align pointers to conventions,
  glossaries, ADRs and specialist agents as those structures are established. Refer to “the project”
  or “this project,” not a fixed project name.
- **Architecture and coding guidance:** Adapt the best-practice and design-principle material to the
  actual module boundaries: reusable core, ELK integration, Archi adapter and tests. Preserve
  general guidance on clear ownership, small interfaces and avoiding speculative abstractions.
  Remove webview, VS Code, `.ganttee` and TypeScript-specific rules. Scope instructions to the
  relevant Java source paths rather than a generic `src/**`. Replace mandatory JavaDoc on every
  member with guidance for documenting public APIs and non-obvious contracts.
- **Tests and TDD:** Keep the red/green discipline and behavior-focused testing. Replace Mocha,
  Node, TypeScript and VS Code test commands/examples with the documented Maven verification, JUnit
  and applicable Tycho/OSGi test practices. Retain the locally documented 90% per-Java-file branch
  and method coverage requirement; use the verification command in the README as the canonical entry
  point.
- **Feature-spec material:** The planned `docs/` organization includes a feature-spec roadmap and
  status lifecycle. Keep specification support, adapting the template to the project’s module
  boundaries, Archi integration, validation and risks. Remove unrelated application data models,
  webview protocol and browser UX sections. Retain status badges, roadmap synchronization and agent
  handoffs, and keep the router aligned with the adopted workflow.
- **Formatting:** Replace the Java formatting requirement for Prettier with Maven Spotless, using
  the configured Eclipse Java profile and its existing `spotless:check` / `spotless:apply` commands.
  Extend Spotless to format Markdown as well. Keep Markdown rules brief and avoid requiring a Node
  toolchain solely for Java or Markdown formatting.
- **Automation and repository rules:** Retain Maven and GitHub Actions Dependabot updates. The added
  CI workflow uses the documented verification script, so preserve that direction and confirm its
  runner matrix and successful GitHub execution. Before applying the branch rulesets, align required
  status-check names with checks actually emitted by that workflow; the current listed names
  describe a different stack and workflow.
- **Adoption order:** First align root instructions and Java/test guidance with verified commands
  and module boundaries. Then adapt the spec skills and router to the planned lifecycle. Enable CI
  and branch rules only after their checks are verified; add further agent workflows as the project
  establishes them.

## Basis

The recommendations follow the module and toolchain descriptions in the [README](../README.md),
[design report](./archi-layout-design-report.md) and
[technology setup report](./archi-layout-tech-setup-report.md), plus the existing Maven
configuration in [pom.xml](../pom.xml). The writing approach follows the
[writing-for-agents skill](../.github/skills/writing-for-agents/SKILL.md).
