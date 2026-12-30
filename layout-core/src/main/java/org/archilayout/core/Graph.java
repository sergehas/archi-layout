package org.archilayout.core;

import java.util.List;

/**
 * A snapshot of the nodes and connections to lay out.
 *
 * @param nodes
 *            visual instances to arrange
 * @param edges
 *            connections between the supplied instances
 */
public record Graph(List<Node> nodes, List<Edge> edges) {
}
