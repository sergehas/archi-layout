# Good and Bad Tests

Good tests verify observable behavior through public interfaces and use independent known-good
values.

Bad tests verify private methods, mock project-owned collaborators or recompute expected values
through the implementation.

Name JUnit suites and tests after the behavior under test. One test should verify one behavior.
