---
description:
  Feature specification rules for Java layout, Archi integration and Maven/Tycho packaging work.
applyTo: "docs/specs/**"
---

# Feature Spec Guidelines

A feature spec is implementation-ready when an engineer can build and test it without further
clarification.

## Required Sections

1. Summary
2. Goals and non-goals
3. Epic
4. User stories and Given/When/Then acceptance criteria
5. Business rules
6. Domain and module impact
7. Archi and OSGi integration impact
8. Test and verification strategy
9. Risks
10. Open questions

Acceptance criteria must cover success and error paths and be independently verifiable. Keep the
spec grounded in the actual module layout and Maven/Tycho build.

Use the status lifecycle established in `docs/specs/README.md`. Keep front matter status, the status
badge and the roadmap status synchronized. Use stable risk and open-question IDs and the shared
severity scale.
