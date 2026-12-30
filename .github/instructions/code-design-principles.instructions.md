---
description:
  Java code design principles for the layout core, ELK adapter and Archi integration. Reference when
  writing or reviewing non-trivial code.
applyTo: "{layout-core/**,layout-elk/**,layout-archi/**,layout-tests/**,layout-archi-tests/**}"
---

# Code Design Principles

Apply DRY and SOLID pragmatically. Prefer the smallest implementation that satisfies a verified
requirement.

## Module Ownership

- `layout-core` owns host-independent graph types and layout contracts.
- `layout-elk` owns ELK graph conversion and layout configuration.
- `layout-archi` owns Archi model and editor adaptation.
- Test modules verify pure behavior and OSGi integration separately.

## Abstraction

- Extract shared logic after a demonstrated need, not from anticipated use.
- Keep layout algorithms replaceable through small interfaces.
- Inject collaborators instead of accessing global services.
- Model distinct invariants with distinct types.
- Avoid boolean parameter pairs and parallel arrays that can drift.

## SOLID

- Single responsibility: keep conversion, computation and host application in separate units.
- Open/closed: add algorithms or adapters through existing interfaces without changing callers.
- Liskov substitution: implementations must honor their interface contracts.
- Interface segregation: prefer purpose-specific contracts over large service interfaces.
- Dependency inversion: core code depends on abstractions, not Eclipse or Archi types.
