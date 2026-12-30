package org.archilayout.core;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A snapshot of the nodes and connections to lay out.
 *
 * @param nodes
 *            visual instances to arrange
 * @param edges
 *            connections between the supplied instances
 */
public record Graph(List<Node> nodes, List<Edge> edges) {
    /**
     * Checks that visual-instance identifiers are unique and every connection has
     * two endpoints in this graph.
     *
     * @throws IllegalArgumentException
     *             if collections, nodes, or endpoints are missing, or node
     *             identifiers are duplicated
     */
    public void validate() {
        if (nodes == null || edges == null) {
            throw new IllegalArgumentException("Graph nodes and edges are required");
        }
        Set<String> identifiers = new HashSet<>();
        for (Node node : nodes) {
            if (node == null) {
                throw new IllegalArgumentException("Graph nodes must not be null");
            }
            if (!identifiers.add(node.id())) {
                throw new IllegalArgumentException("Duplicate node identifier: " + node.id());
            }
        }
        for (Edge edge : edges) {
            if (edge == null || !identifiers.contains(edge.source())
                    || !identifiers.contains(edge.target())) {
                throw new IllegalArgumentException("Edge endpoint is missing: " + edge);
            }
        }
    }
}
