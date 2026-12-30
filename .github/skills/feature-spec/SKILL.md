---
name: feature-spec
description:
  Scaffold and complete a feature specification for layout algorithms, Archi integration or Maven
  and OSGi packaging. Use when starting a feature or defining acceptance criteria.
argument-hint: "<feature name or short description>"
---

# Feature Spec

Create an implementation-ready specification for a feature in this project.

## Procedure

1. Create `docs/specs/<feature-slug>/SPEC.md` from the spec template.
2. Fill every required section.
3. Ground module, package and type references in the actual core, ELK and Archi modules.
4. Write Given/When/Then criteria for success and error paths.
5. Include pure layout, adapter and host integration tests where applicable.
6. Retain the 90% per-Java-file branch and method coverage requirement.
7. Keep status, badge and roadmap entries synchronized.
8. Record risks and open questions with stable IDs and the shared severity order.
