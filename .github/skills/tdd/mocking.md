# Mocking

Mock external system boundaries such as file systems or clock and randomness services. Prefer real
implementations for project-owned classes and collaborators.

Pass replaceable dependencies through constructors or parameters. Test the observable behavior of
the public interface, not mock call counts or private implementation details.
