---
name: tdd
description: Test-first development for Java layout, adapter and integration features.
---

# Test-Driven Development

Use one red-green-refactor cycle at a public or integration seam.

## Procedure

1. Read `GLOSSARY.md` and relevant ADRs when present.
2. Write one JUnit test that verifies observable behavior.
3. Run the smallest relevant Maven or Tycho test command and confirm it fails.
4. Implement only enough code to pass.
5. Run the focused test again.
6. Refactor only after green, then run the relevant verification command.

Test public behavior through public interfaces. Do not test private methods or implementation
details. Use known literals for expected results. Mock only external boundaries; inject
collaborators owned by the project instead of mocking them.
