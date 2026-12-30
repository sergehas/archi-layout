---
status: accepted
---

# Use specialized layouts alongside ELK

Keep ELK Layered for directed graph layouts. Implement specialized, host-independent arrangements
when their required semantics differ from the existing layered adapter, such as a deterministic
row-and-column grid. This avoids adding layout-engine dependencies merely to produce simple
arrangements, at the cost of maintaining and testing that arrangement logic.

This decision supersedes [ADR 0003](./0003-use-elk-layered-for-layout.md), which prescribed ELK
Layered for all graph arrangement.
