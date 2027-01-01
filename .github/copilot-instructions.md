# Copilot Instructions

## Project Overview

This project provides diagram layout functionality for Archi, an Eclipse RCP application. The layout
logic should be reusable independently of the Archi plugin where practical. The design report in
`docs/archi-layout-design-report.md` is a proposal. Verify integration details against the target
Archi and Eclipse versions before implementation.

## Agent skills

### Issue tracker

Issues live in GitHub; feature specs live in `docs/specs/`. See `docs/agents/issue-tracker.md`.

### Pull requests

Use the `submit-pr` skill to prepare, create, or update this repository's pull requests.

### Domain docs

Keep domain terms in `GLOSSARY.md` when present and record durable architecture decisions in
`docs/adr/`.

## Tech Stack

- Java 21
- Maven and Tycho
- Eclipse PDE/OSGi packaging
- Archi 5.12.1
- ELK layout library

## Technology and Validation

- The target language is Java 21. Use Maven and Tycho through the project POMs.
- Run the documented verification script before considering a change complete.
- Keep core layout logic independent of the Archi UI and model APIs where practical.
- Preserve existing behavior and use the application's supported undo mechanism for diagram changes.

## Working Practices

- Prefer the simplest solution that meets the requirement; avoid premature abstraction.
- Reuse existing code where appropriate, surface errors, and add focused tests for new behavior.
- Do not stage or commit changes unless requested. Never commit secrets.
- Use the shared [reporting standard](instructions/reporting-standard.instructions.md) when
  reporting findings, risks, or open questions.

## Conventions

- Indent Java with **spaces**. Use the Eclipse Java profile in Spotless. See
  [coding-guidelines](instructions/coding-guidelines.instructions.md).
- After editing Java or Markdown files, run `mvn spotless:apply`. Do not rely on a pre-commit hook
  to catch formatting errors.
- Document public APIs and non-obvious contracts with meaningful Javadoc.
- **Branch and method coverage must stay ≥ 90% per `.java` file** (see
  [writing-tests](instructions/writing-tests.instructions.md)).
- **Code design (DRY/SOLID):** apply the principles in
  [code-design-principles](instructions/code-design-principles.instructions.md) pragmatically — keep
  pure layout logic independent of host APIs, inject dependencies, and avoid premature abstraction.
- **Reporting issues/risks/questions:** when an agent or skill reports issues, findings, risks, or
  open questions, use the shared severity scale in
  [reporting-standard](instructions/reporting-standard.instructions.md) (🟣 critical → 🔵 nice to
  have, in that order). Terminal verdicts are unchanged.

## Model Routing Policy

Route tasks by capability and cost:

- Use a **reasoning-capable model** for planning, trade-off analysis, reviews, architecture
  judgments, and final synthesis.
- Use a **cheap scan-oriented model** for broad repository discovery, file matching,
  symbol/reference hunts, and large grep/search passes.

Enforcement rules for custom agents:

- Broad codebase scanning must be delegated to the **Codebase Scout** agent.
- Reasoning agents may read exact files from scout output for validation and decision-making, but
  should not perform broad discovery scans directly.
- Prefer capability-based routing and tool boundaries over hard-pinned model names so policy remains
  stable as model catalogs change.

## Git Workflow

Commits follow **Conventional Commits** and branches follow **gitflow**.

- Write commits and name branches per
  [git-workflow.instructions.md](instructions/git-workflow.instructions.md), or use the
  `git-workflow` skill to compose them.
- Run `git config commit.template .gitmessage` once per clone to pre-fill the commit format.

## Working With Specs & Quality

Use the customization set in this folder:

- Write feature specs with the `feature-spec` skill and follow
  [feature-spec.instructions.md](instructions/feature-spec.instructions.md).
- For spec lifecycle status, next steps, or roadmap requests, use the `spec-router` skill.

## Language

Use American English and ASD-STE100 where practical.

## Response style

- Be concise
- No filler, pleasantries, repetition, or padding
- State factual information only
- Use short bullet points
