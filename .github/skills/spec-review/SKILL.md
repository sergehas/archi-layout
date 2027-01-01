---
name: spec-review
description:
  Review a Draft feature spec, resolve blocking questions, or renew an invalidated review.
argument-hint: "<feature or spec path>"
---

# Spec Review

1. Read the [lifecycle](../../../docs/specs/README.md#lifecycle), the spec and linked issue,
   applicable glossary and ADRs, and relevant project and host evidence. Confirm the requested
   review scope, including any changed requirements.
2. Review every criterion for observable success and error behavior, consistency with goals and
   non-goals, and traceability. Check domain and module boundaries, Archi version and API
   assumptions, undo and error behavior, OSGi packaging, dependencies, risks, and open questions
   where applicable. Identify unsupported assumptions rather than treating proposals as facts.
3. Report findings with locations, concrete actions, and a verdict using the
   [reporting standard](../../instructions/reporting-standard.instructions.md). Use `grilling` for
   unresolved decisions when appropriate. Keep the spec in its current state while blockers remain.
4. Agree on and apply approved corrections. Record the review scope, outcome, spec baseline,
   reviewer, and date in the linked issue or spec; obtain permission before changing an issue.
5. For a Draft, request approval to transition to Reviewed only after blockers are resolved, then
   synchronize the lifecycle records. For a renewed review of a Reviewed, Ready, or In Progress
   feature, retain its status, record the renewed outcome, and apply the lifecycle's stale-plan
   rules. Recommend planning as the next handoff.
