---
status: accepted
---

# Delegate undo history and host-failure recovery to Archi

Use Archi's supported command infrastructure for every plugin-owned undoable action. The plugin owns
valid planned changes, their normal inverse, and explicit failure reporting; Archi owns command
history and invocation of execute, undo, and redo. This keeps the adapter responsible for diagram
changes rather than rebuilding host recovery infrastructure.

## Shared contract

- Plan and validate changes before modifying the diagram. Invalid input, cancellation, and stale
  input detected before execution leave the diagram unchanged.
- Submit all planned changes as one undoable host operation. When host operations complete
  successfully, undo restores the prior affected geometry and redo reapplies the result.
- Propagate host failures and report them through the applicable plugin or host error mechanism. Do
  not report success or claim that the diagram is unchanged after a failed host operation.
- Recovery from throwing host setters or listeners, failed undo/redo, and command-history loss is
  outside the plugin's supported scope. Automatic retry, compensating transactions, and history
  reconstruction are not required.

This contract applies to all plugin-owned undoable actions, not Archi's unrelated actions. It does
not excuse plugin defects or remove input validation, correct inverse operations, or preservation of
geometry outside the planned scope.

## Considered options

Custom command-history recovery and guaranteed compensating rollback were rejected: restoration
calls the same host infrastructure that failed, and restoring diagram values does not restore a lost
GEF history entry. One command is not a failure-atomic transaction.

## Consequences

A host exception after writes begin may leave partial diagram changes or lost undo/redo history.
That is an accepted host limitation, not a feature-delivery requirement to repair the host. Normal
undo/redo and honest error handling remain required. Existing compensation may remain as stronger
implementation behavior; this decision does not authorize removing it without focused regression
verification.

The user approved this boundary on 2027-01-02. No Java behavior is changed by this decision.
