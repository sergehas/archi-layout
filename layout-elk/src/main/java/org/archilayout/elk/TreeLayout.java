package org.archilayout.elk;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;

import org.archilayout.core.Direction;
import org.archilayout.core.Edge;
import org.archilayout.core.Graph;
import org.archilayout.core.Node;
import org.archilayout.core.Position;

/**
 * Arranges a deterministic directed spanning forest with ELK Layered.
 */
public final class TreeLayout {
    /**
     * Computes tree positions using the layered engine's default spacing.
     *
     * @param graph
     *            graph whose visual instances are to be arranged
     * @param direction
     *            direction from each forest parent to its children
     * @return upper-left positions indexed by visual-instance identifier
     * @throws IllegalArgumentException
     *             if the graph or direction is invalid
     */
    public Map<String, Position> layout(Graph graph, Direction direction) {
        return new ElkLayout().layout(spanningForest(graph), direction);
    }

    /**
     * Computes tree positions using explicit node and layer spacing.
     *
     * @param graph
     *            graph whose visual instances are to be arranged
     * @param direction
     *            direction from each forest parent to its children
     * @param spacing
     *            finite positive space between adjacent nodes and layers
     * @return upper-left positions indexed by visual-instance identifier
     * @throws IllegalArgumentException
     *             if the graph, direction, or spacing is invalid
     */
    public Map<String, Position> layout(Graph graph, Direction direction, double spacing) {
        return new ElkLayout().layout(spanningForest(graph), direction, spacing);
    }

    private Graph spanningForest(Graph graph) {
        if (graph == null) {
            throw new IllegalArgumentException("Graph is required");
        }
        graph.validate();
        Map<String, SortedSet<String>> outgoing = new TreeMap<>();
        Map<String, Integer> incoming = new TreeMap<>();
        for (Node node : graph.nodes()) {
            outgoing.put(node.id(), new TreeSet<>());
            incoming.put(node.id(), 0);
        }
        for (Edge edge : graph.edges()) {
            if (!edge.source().equals(edge.target())
                    && outgoing.get(edge.source()).add(edge.target())) {
                incoming.put(edge.target(), incoming.get(edge.target()) + 1);
            }
        }

        Set<String> visited = new HashSet<>();
        List<Edge> forestEdges = new ArrayList<>();
        for (var entry : incoming.entrySet()) {
            if (entry.getValue() == 0) {
                visitTree(entry.getKey(), outgoing, visited, forestEdges);
            }
        }
        for (String id : outgoing.keySet()) {
            if (!visited.contains(id)) {
                visitTree(id, outgoing, visited, forestEdges);
            }
        }
        List<Node> nodes = new ArrayList<>(graph.nodes());
        nodes.sort(Comparator.comparing(Node::id));
        return new Graph(nodes, forestEdges);
    }

    private void visitTree(String root, Map<String, SortedSet<String>> outgoing,
            Set<String> visited, List<Edge> forestEdges) {
        Queue<String> pending = new ArrayDeque<>();
        visited.add(root);
        pending.add(root);
        while (!pending.isEmpty()) {
            String source = pending.remove();
            for (String target : outgoing.get(source)) {
                if (visited.add(target)) {
                    forestEdges.add(new Edge(source, target));
                    pending.add(target);
                }
            }
        }
    }
}
