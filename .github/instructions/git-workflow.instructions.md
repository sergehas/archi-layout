---
description: Git workflow — Conventional Commits messages and gitflow branch names.
---

# Git Workflow

Use Conventional Commits for commit messages and gitflow for branch names.

## Commit Messages

```text
<type>(<scope>): <subject>
```

- Keep the full title at 72 characters or fewer.
- Use lowercase type and scope.
- Use the imperative mood and no trailing period.
- Use one logical change per commit.

Allowed types are `feat`, `fix`, `docs`, `style`, `refactor`, `perf`, `test`, `build`, `ci`, `chore`
and `revert`.

Prefer scopes such as `core`, `elk`, `archi`, `tests`, `build`, `deps` or `docs`.

## Branch Names

- `main` and `develop`
- `feature/<issue-id>-<kebab-summary>`
- `fix/<issue-id>-<kebab-summary>`
- `release/<version>`
- `hotfix/<version>`

Do not invent an issue ID for a feature or fix branch.

## Boundaries

- Do not commit secrets or credentials.
- Do not stage or commit unless the user explicitly requests it.
- Never run force-push, hard reset, shared-branch rebase, branch deletion or commit amendment unless
  the user explicitly approves it.
- Never bump versions or publish releases by hand.
