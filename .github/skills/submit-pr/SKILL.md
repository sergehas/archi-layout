---
name: submit-pr
description: >-
  Prepare, create, or update an Archi Layout pull request using the repository's templates and
  changelog workflow.
argument-hint: "Optional: base branch or existing PR"
---

# Submit Pull Request

## Inspect

1. Resolve the repository and host from the `origin` remote, or confirm an explicitly requested
   alternative. Confirm the current branch and target base. For standard gitflow branches, propose
   `develop` for `feature/*` and `fix/*`, or `main` for `release/*` and `hotfix/*`. Confirm the base
   with the user; ask for it when the branch or target is ambiguous. Stop if the target or base
   cannot be resolved.
2. Check the worktree, remote branch, commits, and diff against the base. Show uncommitted changes
   and get the user's decision before continuing. If there are no commits to propose, stop.
3. Check for an existing open PR for the head branch in the confirmed repository. If one exists,
   report its URL and ask whether to update it instead of creating another.

## Prepare

1. Apply [curate-changelog](../curate-changelog/SKILL.md) to the PR range. If an update is needed,
   it must be committed and on the remote head before the PR is created or updated. When no
   user-visible changes exist, record that no update is needed.
2. Follow the [git workflow](../../instructions/git-workflow.instructions.md) for any requested
   commit or push. Verify that the remote head contains the intended commits. If changes remain
   uncommitted or unpushed, ask the user how to proceed; do not create or update the PR yet.
3. Run the applicable documented checks, including the
   [repository verification](../../../README.md#build-and-test), and record exact commands and
   results. Report failures or checks not run. Obtain the user's decision before proceeding with
   known failures or missing checks; never describe them as passed.

## Draft and confirm

1. Classify the PR by its changed files, not the repository's file counts. Use
   [PR_DOC_TEMPLATE.md](../../PULL_REQUEST_TEMPLATE/PR_DOC_TEMPLATE.md) only for documentation-only
   changes; use [PR_CODE_TEMPLATE.md](../../PULL_REQUEST_TEMPLATE/PR_CODE_TEMPLATE.md) for code,
   configuration, or mixed changes. Ask when classification is unclear.
2. Fill the selected template from the diff and verification evidence. Preserve its headings,
   comments, checklists, and order. Record exact validation commands and outcomes; leave unchecked
   items that are incomplete or not verified. Do not invent issue links, reviewers, or test results.
3. Show the exact title, target repository, base, head, draft status, filled description, and any
   proposed reviewer requests. Wait for explicit approval; show revisions again until approved.

## Create or update

1. After approval, verify that the remote head and target still match the approved PR. Use `gh` with
   the confirmed host, repository, base, head, title, and body. Preserve draft status when
   requested. Request reviewers only as confirmed.
2. Read back the PR and verify its repository, base, head, title, draft status, and description
   against the approved values. Report the URL and any failed or incomplete action.
