---
description: Java test placement, coverage and verification rules for Maven and Tycho modules.
applyTo: "{layout-core/src/test/**,layout-elk/src/test/**,layout-archi/src/test/**,layout-tests/src/test/**,layout-archi-tests/src/test/**}"
---

# Writing Tests

## Coverage

- Keep branch and method coverage at or above 90% per Java source file.
- Use JaCoCo and the repository verification script as the coverage gate.
- Test behavior through public interfaces, not private implementation details.
- Write focused JUnit Jupiter tests; do not add a new test runner.

## Placement

- Put pure layout tests in `layout-core/src/test/` or `layout-tests/src/test/`.
- Put ELK conversion and layout tests in `layout-elk/src/test/` or `layout-tests/src/test/`.
- Put Archi model and editor integration tests in `layout-archi-tests/src/test/`.

## Test Style

- Name tests after observable behavior.
- Use one known-good result rather than recomputing the expected value in the assertion.
- Use real data and public interfaces at integration seams.
- Inject external collaborators only at system boundaries.
- Cover all four directions, empty graphs, disconnected graphs, invalid inputs and nested
  coordinates when those behaviors apply.

## Verification

- Run `bash scripts/verify-archi.sh` from the repository root. Use Git Bash on Windows.
- On headless Linux, use `xvfb-run -a bash scripts/verify-archi.sh`.
- Run the smallest relevant Maven module test command during iteration, then run full verification
  before completion.
