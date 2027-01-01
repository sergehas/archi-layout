---
status: superseded by ADR-0004
---

# Use ELK Layered for layout

Use ELK's Layered algorithm through its recursive graph engine to delegate graph arrangement rather
than maintain an in-house algorithm, accepting ELK's runtime dependencies and output semantics.

Superseded by [ADR 0004](./0004-use-specialized-layouts-alongside-elk.md), which retains ELK Layered
for directed layouts and permits specialized arrangements with different semantics.
