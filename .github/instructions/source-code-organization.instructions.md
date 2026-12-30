---
description:
  Java module organization and dependency boundaries for the layout core, ELK adapter and Archi
  integration.
applyTo: "{layout-core/**,layout-elk/**,layout-archi/**,layout-tests/**,layout-archi-tests/**}"
---

# Source Code Organization

## Module Layout

| Module               | Responsibility                                            | May depend on                     |
| -------------------- | --------------------------------------------------------- | --------------------------------- |
| `layout-core`        | Host-independent graph, layout options and layout results | Java standard library only        |
| `layout-elk`         | ELK graph conversion and layout adapter                   | `layout-core`, ELK APIs           |
| `layout-archi`       | Archi model, editor and command integration               | `layout-core`, Archi/Eclipse APIs |
| `layout-tests`       | Core and ELK unit and OSGi tests                          | Core and ELK modules              |
| `layout-archi-tests` | Archi adapter integration tests                           | Archi adapter and Archi APIs      |

## Dependency Boundaries

- Core code must not import Eclipse, Archi or ELK types.
- ELK code must not import Archi model or editor types.
- Archi integration must translate host objects into core types and apply core results through the
  supported command mechanism.
- Test code may use the public APIs and host APIs required to exercise integration behavior.
- Add a module dependency only when the implementation directly uses the dependency.

## Change Placement

- Add graph or layout contracts to `layout-core/src/main/`.
- Add ELK conversion or algorithm behavior to `layout-elk/src/main/`.
- Add Archi command, editor or model behavior to `layout-archi/src/main/`.
- Add focused behavior tests beside existing tests in `layout-tests/src/test/` or
  `layout-archi-tests/src/test/`.
