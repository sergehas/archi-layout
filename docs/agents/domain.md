# Domain Docs

Engineering skills consume the repository's domain documentation before exploration and
implementation.

## Before exploring

- Read `GLOSSARY.md` at the repository root when it exists.
- Read ADRs that relate to the area under work in `docs/adr/`.
- If a glossary or ADR file does not exist, proceed without stopping or reporting the absence.

## Layout

This is a single-context repository:

```text
/
├── GLOSSARY.md
├── docs/adr/
└── src/
```

The `/domain-modeling` skill creates or updates domain documentation lazily when terminology or
architecture decisions are resolved.

## Vocabulary

Use glossary terms when an issue, refactor proposal, hypothesis, test name, or implementation names
a domain concept. Do not silently replace a term with a synonym that the glossary avoids. If the
needed term is missing, reconsider whether the term is needed or note the gap for
`/domain-modeling`.

## ADR conflicts

If a proposed change contradicts an existing ADR, state the conflict explicitly and describe why the
change should reopen or supersede that decision.
