---
name: curate-changelog
description: >-
  Maintain the changelog when preparing a pull request, preparing a release, or recording a
  user-visible change.
argument-hint: "Optional: PR range or planned release version and date"
---

# Curate Changelog

Maintain [docs/CHANGELOG.md](../../../docs/CHANGELOG.md) using
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## Pull request

1. Compare the branch with its target base and inspect relevant commits and changes. Identify
   user-visible changes, including changes not described by a commit title.
2. Add concise, factual entries under `## [Unreleased]`, grouped as `Added`, `Changed`,
   `Deprecated`, `Removed`, `Fixed`, or `Security`. Omit empty categories and internal-only work.
   Preserve existing entries and avoid duplicates.
3. Use an issue reference only when supported by the evidence; an entry does not require one. If
   there are no user-visible changes, report that no changelog update is needed.

## Release preparation

1. Confirm the planned version, release date, and target branch with the user. Reconcile
   `Unreleased` with the changes intended for that release. Resolve missing or uncertain entries
   before preparing the release.
2. Move the entries into `## [<version>] - YYYY-MM-DD`, immediately below an empty
   `## [Unreleased]`. Keep older releases in descending order. Do not invent entries for an empty
   release.
3. Prepare a PR and arrange for it to be reviewed and merged into `main` before the release workflow
   runs. The workflow tags its `main` checkout; an unmerged change cannot appear in that tag.
4. Before dispatch, confirm that the merged heading matches the selected release version and actual
   release date, and that no intended changes remain under `Unreleased`. If any differ, correct them
   through a new preparation change before dispatch. Follow the
   [release procedure](../../../README.md#releases) for versioning and publication.

For an already published release, correct the changelog in a subsequent change; do not imply that
the existing tag contains the correction.
