# Diagram Layout

This context covers arranging objects in Archi diagrams while preserving the meaning of their
underlying model.

## Language

**Diagram layout**: The arrangement of visual instances and their connections in a diagram. It
changes presentation, not semantic model relationships.

**Visual instance**: One appearance of a model element in a diagram. Multiple appearances of the same
model element are distinct visual instances. _Avoid_: semantic element, when referring to a specific
appearance.

**Connection**: A directed relationship shown between two visual instances in a diagram.

**Layout graph**: The visual instances and connections supplied together for one layout operation.

**Cluster**: A group of visual instances linked by paths of connections in a layout graph, ignoring
connection direction. An isolated visual instance is a cluster of one.

**Layout direction**: The preferred flow of connections through a layout: left-to-right,
right-to-left, top-to-bottom, or bottom-to-top.
