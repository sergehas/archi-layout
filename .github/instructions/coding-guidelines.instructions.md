---
description: Java naming, formatting, documentation and quality rules for this project.
applyTo: "{layout-core/**,layout-elk/**,layout-archi/**,layout-tests/**,layout-archi-tests/**}"
---

# Coding Guidelines

## Mandatory Requirements

- Format Java with the Maven Spotless Eclipse Java profile.
- Keep branch and method coverage at or above 90% per Java source file.
- Compile and test with Java 21.
- Keep module boundaries independent as described by the source organization instructions.

## Indentation and Naming

- Use spaces, not tabs.
- Use four spaces in Java source unless an existing Eclipse profile specifies otherwise.
- Use PascalCase for types and enum values.
- Use camelCase for methods, fields and variables.
- Use full words for identifiers unless the abbreviation is standard, such as `id`, `URL` or `API`.

## Documentation

- Document public classes, interfaces, methods and fields with meaningful Javadoc.
- Document package-visible or private contracts when behavior is not clear from the implementation.
- Explain purpose, constraints and non-obvious behavior, not signature restatements.
- Keep inline comments limited to genuine workarounds or ordering constraints.

## Quality

- Prefer named domain types over anonymous or loosely typed structures.
- Do not add boolean flag parameters to public methods; express intent in a named method or enum.
- Fail at boundaries with clear exceptions or diagnostics.
- Use dependency injection for replaceable collaborators.
- Avoid unnecessary abstractions and speculative extensibility.
