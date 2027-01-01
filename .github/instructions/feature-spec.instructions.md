---
description:
  Feature specification rules for Java layout, Archi integration and Maven/Tycho packaging work.
applyTo: "docs/specs/**"
---

# Feature Spec Guidelines

A reviewed feature spec defines behavior without requiring further clarification. Implementation
readiness also requires the plans and approvals in the
[feature lifecycle](../../docs/specs/README.md#lifecycle).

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

Acceptance criteria must cover success and error paths and be independently verifiable. Give new
criteria stable IDs; preserve existing IDs and use unambiguous references for older unnumbered
criteria. Keep the spec grounded in the actual module layout and Maven/Tycho build. State
requirements and constraints in the spec; keep detailed implementation slices and test evidence in
their respective plans.

Use the lifecycle and synchronization rules in the roadmap, including the Intent exception before a
spec exists. Use stable risk and open-question IDs and the shared severity scale.
