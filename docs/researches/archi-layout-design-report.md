# Archi diagram layout plugin: research and design proposal

## Executive summary

The requested feature is an Archi diagram action that lays out selected elements, or the whole
diagram when nothing is selected, with four selectable directions and a reusable layout core.[^1] A
practical starting design is an Archi-specific adapter around a standalone Java layout API, with an
ELK-backed implementation and explicit policies for selection, nesting, edges and undo. Tree,
force-directed and grid layouts are useful additional candidates; ELK itself is a framework/backend,
not a single layout style.

**Evidence limitation:** The requested research was restricted to the current local repository and
forbidden from using the web. The current directory is an empty scratch directory, not a repository;
independent local investigations therefore found no source code or documentation to cite.[^2] The
rest of this document is a **design proposal, not a verified description of Archi, ELK or the
exchange format**. Exact APIs, version compatibility, plugin extension points, packaging and format
capabilities require verification before implementation.

## Requirements and assumptions

The user requests a button available when a diagram is open; layout applies to the selected
elements, or the entire diagram if there is no selection. Layout choices should include ELK and a
tree/organization chart, all supporting left-to-right, right-to-left, top-to-bottom and
bottom-to-top. A separate reusable JAR is desirable for other sources, such as a future command-line
tool that reads and writes Open Group ArchiMate Model Exchange File Format XML.[^1]

Design assumptions to confirm during implementation:

- Layout changes diagram presentation, not semantic model relationships.
- Layout is an explicit, undoable operation; opening a diagram alone does not reorganize it.
- The default scope is the current diagram, not all diagrams in the model.
- Reuse means sharing layout logic and data structures; Archi integration and XML handling remain
  separate adapters.

## Proposed architecture

```mermaid
flowchart LR
    U[Archi diagram action] --> A[Archi adapter]
    A --> S[Layout service]
    C[Optional CLI] --> X[Exchange XML adapter]
    X --> S
    S --> E[ELK backend]
    S --> T[Tree backend or configuration]
    S --> O[Other layout backends]
    A --> M[Apply changes using Archi's undo mechanism]
    X --> F[Write exchange XML]
```

| Component                  | Responsibility                                                                                                                                                 |
| -------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Archi plugin               | Contribute the diagram action and options UI; determine editor and selection; translate diagram objects to and from core types; apply changes transactionally. |
| Layout core JAR            | Define diagram-independent input, options, output, validation and layout backend interface. No UI, Archi model or XML parser dependencies.                     |
| Layout backend             | Compute coordinates, and optionally connection routes, from the core graph representation.                                                                     |
| Exchange adapter, optional | Read relevant diagram information from exchange XML into the core model and update the corresponding XML while preserving unrelated content.                   |
| CLI, optional              | Expose input/output paths and layout options, report validation failures, and use the exchange adapter and core.                                               |

These are proposed components, not identified repositories. No local repository or integration
example was available to verify.[^2]

### Illustrative core API

The following is an **illustrative interface**, not an existing API or a complete implementation:

```java
public interface LayoutEngine {
    LayoutResult layout(LayoutGraph graph, LayoutOptions options);
}

public enum Direction {
    LEFT_TO_RIGHT, RIGHT_TO_LEFT, TOP_TO_BOTTOM, BOTTOM_TO_TOP
}

public record LayoutOptions(
    String algorithm,
    Direction direction,
    double nodeSpacing,
    double layerSpacing
) {}
```

Define `LayoutGraph` and `LayoutResult` with stable, adapter-provided identifiers. Input needs node
positions and sizes, parent/container identity, relevant connection endpoints and, where supported,
port and label geometry. Output needs new bounds and optionally connection bendpoints, plus
diagnostics. Keep source-model objects out of the core. Validate duplicate identifiers, missing
endpoints, invalid dimensions and non-finite coordinates before applying results. Choose Java
language level only after checking the target Archi runtime; the example's `record` syntax is not a
compatibility recommendation.

### Layout menu

Expose a **Layout** action when a diagram editor is active, with algorithm and direction controls.
Remembering the last choice and adding preview are optional refinements. Offer spacing controls only
if supported consistently; do not expose options that a selected backend silently ignores. A clear
error should identify unsupported combinations or explain why an operation cannot be applied.

## Layout choices and direction

| Choice                    | Suggested use                                                            | Key trade-off                                                                                                                      |
| ------------------------- | ------------------------------------------------------------------------ | ---------------------------------------------------------------------------------------------------------------------------------- |
| Layered                   | General dependency or flow diagrams; proposed default.                   | Cycles, crossings and dense relationships can make results difficult to read.                                                      |
| Tree / organization chart | Hierarchical structures with a clear parent-child interpretation.        | A general graph may have cycles, multiple parents or disconnected components; define a policy rather than silently dropping edges. |
| Force-directed            | Exploratory, highly interconnected diagrams.                             | A directional concept may be weak; support direction only if the chosen backend gives it meaningful semantics.                     |
| Grid / packing            | Diagrams with sparse or no relevant connections, or disconnected groups. | Visually regular but may communicate little about relationships.                                                                   |

Treat ELK as a candidate backend providing one or more algorithms; verify the exact algorithms and
options in the version actually bundled. An organization-chart mode may be a tree algorithm or a
configuration of an appropriate backend, subject to verification. For non-tree input, either reject
tree mode with a useful diagnostic or explicitly document a deterministic spanning-forest policy and
how non-tree edges are retained.

All four requested directions must have a defined and tested meaning for **every layout offered**.
Prefer native backend direction settings where available. For algorithms where direction is not
meaningful, either design and validate a meaningful directional interpretation or do not offer that
algorithm until the requirement can be met; relabeling arbitrary rotations as meaningful direction
is not sufficient. If transforming geometry, transform node bounds, ports and edge points
consistently, including node width and height, and test nested coordinate systems.

## Diagram semantics and edge cases

### Selection

1. With no selection, build input from all eligible objects in the active diagram.
2. With a selection, include the selected eligible nodes and identify their connecting edges. Define
   what to do when selection contains only connections, labels or unsupported objects; report an
   actionable message rather than unexpectedly rearranging everything.
3. Keep unselected objects fixed. Explicitly decide whether they act as obstacles and how
   connections between selected and unselected nodes are treated; without obstacle handling,
   selected nodes could overlap stationary objects.
4. Preserve stable object identity and handle repeated visual instances of the same semantic element
   as distinct diagram nodes.

### Containers, coordinates and edges

- Model nested visual objects as a hierarchy and translate coordinates between local and diagram
  space as required by the actual editor. Avoid applying a parent move twice to selected
  descendants.
- Decide whether containers are fixed, resized to fit children, or laid out as units. An initial
  version can restrict unsupported nested combinations with an explicit diagnostic.
- Preserve connection endpoints and semantic relationships. Define whether to preserve existing
  bendpoints, clear them, or replace them with computed routes; account for edges crossing the
  selected boundary.
- Account for labels, ports, groups, notes and other diagram objects only after examining the
  editor's actual representation. Do not silently drop unsupported objects.
- Define handling of disconnected components, cycles, self-loops, parallel edges, locked objects and
  hidden objects.

### Safe application

Capture a stable snapshot before computation, then check whether the diagram changed before applying
the result. Apply the result through the editor's actual command/transaction mechanism as one
undoable operation, after verifying the appropriate APIs. If the editor closes, the model changes,
layout fails, or a required object cannot be updated, abort without leaving a partial update. For
large diagrams, consider computing away from the UI thread while restricting model and UI access to
the threading rules of the actual application.

## Packaging and interoperability

- Keep the core JAR independent of Eclipse UI and Archi. Use a separate Archi adapter for
  application types and commands.
- Investigate how the target Archi release loads third-party plugins and whether the core and
  backend dependencies must be OSGi bundles, embedded libraries or packaged another way. Verify Java
  version, dependency versions, update/distribution mechanism and licenses; none was available
  locally.[^2]
- Keep the exchange format adapter separate from the layout algorithm. Before promising a round
  trip, inspect the applicable schema and examples to verify how views, bounds, references, nesting
  and connection geometry are represented. Preserve content that the adapter does not understand.
- For CLI writes, validate input, write to a separate output or temporary file, and only replace the
  destination after successful serialization. Use a securely configured XML parser and report
  unsupported or ambiguous input rather than silently discarding data.

## Implementation sequence

1. Obtain the target Archi source or development documentation and identify its supported plugin
   extension, editor selection, model types, undo/redo and packaging APIs. Pin the target
   application and Java versions.
2. Build the core graph and result contracts with a deterministic test backend. Prove selection and
   hierarchy mapping independently of any UI.
3. Integrate and verify one layered backend and its four native or correctly transformed directions.
   Verify dependency notices and source access before packaging; see the
   [distribution specification](../specs/distribution/SPEC.md).
4. Add the Archi action, snapshot/mapping adapter and atomic undoable apply. Exercise selected-only
   and whole-diagram cases on realistic diagrams.
5. Add tree mode with an explicit non-tree policy, then consider other algorithms only when all
   direction requirements are satisfied.
6. Add the exchange adapter and CLI after validating the actual exchange schema and round-trip
   behavior.

## Validation plan

- **Core:** empty graphs, single nodes, disconnected components, cycles, multiple parents,
  self-loops, varied node sizes, missing endpoints and deterministic results where promised.
- **Direction:** for each offered layout, verify all four directions on an asymmetric graph and
  check actual geometry and edge routing, not just selected option names.
- **Selection:** no selection means all eligible objects; a nonempty selection changes only
  permitted objects; connection-only selection does not trigger a whole-diagram layout.
- **Nested objects:** selected parent, selected child, both selected, unselected neighbors and mixed
  nesting; check coordinate conversion and no double moves.
- **Editor behavior:** a successful layout is one undo step; redo restores it; failure or
  cancellation causes no partial update; stale snapshots cannot overwrite subsequent user edits.
- **Exchange adapter:** round-trip representative files, validate against the applicable schema,
  compare unrelated model content before/after, and verify view geometry and endpoint identity. Test
  safe handling of malformed XML.
- **Distribution:** install the packaged plugin into each explicitly supported Archi release and
  exercise an actual diagram, including dependency resolution and startup.

## Open verification items

No evidence was available locally for exact action contributions, editor classes, diagram object
types, command-stack APIs, ELK option names, dependency versions, exchange format schema or real
integration code.[^2] These must be researched from the relevant versioned source and documentation
before implementation; this report deliberately does not invent API signatures or repository
citations.

## Confidence assessment

- **High:** The stated feature requirements and optional reuse goal come directly from the
  request.[^1]
- **High:** The delegated local investigations reported that the current directory was empty and not
  a Git repository; consequently no implementation evidence was available.[^2]
- **Conditional:** The proposed architecture, options, policies and testing strategy are engineering
  recommendations, not source-verified claims. Their feasibility and exact integration details
  depend on the target versions and source review.

## Footnotes

[^1]:
    User-provided research request, including the Archi product URL:
    <https://www.archimatetool.com/>

[^2]:
    Three delegated local-only investigations of the current directory, covering Archi integration,
    layout options and reusable-core/exchange integration; each reported an empty directory and no
    Git repository. No source files or line citations were available.
