# Separate the layout core from host adapters

Keep the graph and layout contracts independent of Archi APIs, translate host-specific diagram
objects at an adapter boundary, and isolate ELK-specific computation in its own integration. This
preserves reuse across diagram sources and avoids coupling core layout concepts to one host, at the
cost of maintaining adapter mappings.
