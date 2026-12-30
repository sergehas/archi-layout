---
description:
  Java and OSGi best practices for Archi integration, layout modules and tests. Reference when
  writing or reviewing code.
applyTo: "{layout-core/**,layout-elk/**,layout-archi/**,layout-tests/**,layout-archi-tests/**}"
---

# Best Practices

## Module Boundaries

- Keep layout graph types and algorithms independent of Eclipse and Archi APIs.
- Put ELK-specific types and configuration in the ELK module.
- Put Archi model, editor and command-stack integration in the Archi adapter module.
- Keep host-independent behavior in small, testable classes.

## Archi Integration

- Perform one layout operation as one undoable editor transaction.
- Preserve unrelated diagram state and unselected objects.
- Account for nested coordinates, locked objects, repeated model elements and connection endpoints.
- Abort atomically when the editor closes or a model update cannot complete.

## Error Handling

- Validate graph inputs before invoking an algorithm.
- Return diagnostics or throw typed exceptions with stable, actionable context.
- Surface actionable failures through the host integration.
- Do not swallow exceptions or silently drop unsupported diagram objects.
