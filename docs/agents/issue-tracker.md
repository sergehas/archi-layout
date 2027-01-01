# Issue Tracker: GitHub

Issues live in GitHub Issues. Feature specifications and the roadmap live in `docs/specs/`.

Repository: `sergehas/archi-layout`

Use the `gh` CLI for issue operations. Run commands from this repository so `gh` resolves the remote
automatically.

## Conventions

- Create an issue: `gh issue create --title "..." --body "..."`
- Read an issue: `gh issue view <number> --json number,title,body,labels,comments`
- List open issues: `gh issue list --state open --json number,title,body,labels,comments`
- Comment on an issue: `gh issue comment <number> --body "..."`
- Apply or remove a label: `gh issue edit <number> --add-label "..."` or
  `gh issue edit <number> --remove-label "..."`
- Close an issue: add an explanation, then `gh issue close <number>`.
- For native blocked-by relationships, use `gh issue edit <child> --add-blocked-by <blocker>` on
  `gh` 2.94 or newer. Otherwise, add `Blocked by: #<n>, #<n>` to the child issue body.

Before the first issue operation in a session, confirm the target with:

```bash
gh repo view --json nameWithOwner,url,isPrivate
```
