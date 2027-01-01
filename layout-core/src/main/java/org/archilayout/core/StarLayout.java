package org.archilayout.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Arranges visual instances around connectivity-based centers.
 */
public final class StarLayout {
    /**
     * Arranges every visual instance around one automatically selected center.
     *
     * @param graph
     *            graph containing the visual instances and their connections
     * @param direction
     *            side on which the first surrounding instance is placed
     * @param spacing
     *            finite positive minimum separation between instances
     * @return upper-left positions indexed by visual-instance identifier
     * @throws IllegalArgumentException
     *             if the input or resulting geometry is invalid
     */
    public Map<String, Position> layout(Graph graph, Direction direction, double spacing) {
        validate(graph, direction, spacing);
        Map<String, Node> nodes = nodesById(graph);
        if (nodes.isEmpty()) {
            return Map.of();
        }
        return arrange(nodes.keySet(), nodes, adjacency(graph, nodes), direction, spacing)
                .positions();
    }

    /**
     * Arranges each weakly connected component around its own center and packs the
     * resulting clusters into a grid.
     *
     * @param graph
     *            graph containing the visual instances and their connections
     * @param direction
     *            starting side of each cluster and direction of cluster packing
     * @param spacing
     *            finite positive minimum separation between instances and clusters
     * @return upper-left positions indexed by visual-instance identifier
     * @throws IllegalArgumentException
     *             if the input or resulting geometry is invalid
     */
    public Map<String, Position> layoutClusters(Graph graph, Direction direction, double spacing) {
        validate(graph, direction, spacing);
        Map<String, Node> nodes = nodesById(graph);
        if (nodes.isEmpty()) {
            return Map.of();
        }
        Map<String, SortedSet<String>> adjacent = adjacency(graph, nodes);
        Map<String, RadialLayout> clusters = new TreeMap<>();
        Set<String> visited = new HashSet<>();
        for (String id : nodes.keySet()) {
            if (!visited.contains(id)) {
                Set<String> component = distances(id, adjacent).keySet();
                visited.addAll(component);
                RadialLayout cluster = arrange(component, nodes, adjacent, direction, spacing);
                clusters.put(cluster.center(), cluster);
            }
        }

        List<Node> rectangles = new ArrayList<>();
        for (RadialLayout cluster : clusters.values()) {
            rectangles.add(new Node(cluster.center(), cluster.width(), cluster.height()));
        }
        Map<String, Position> origins = new GridLayout().layout(new Graph(rectangles, List.of()),
                direction, spacing);
        Map<String, Position> positions = new LinkedHashMap<>();
        for (var entry : clusters.entrySet()) {
            Position origin = origins.get(entry.getKey());
            for (var item : entry.getValue().positions().entrySet()) {
                double x = origin.x() + item.getValue().x();
                double y = origin.y() + item.getValue().y();
                requireFinite(x, y);
                positions.put(item.getKey(), new Position(x, y));
            }
        }
        return positions;
    }

    private void validate(Graph graph, Direction direction, double spacing) {
        if (graph == null || direction == null) {
            throw new IllegalArgumentException("Graph and direction are required");
        }
        graph.validate();
        if (!Double.isFinite(spacing) || spacing <= 0) {
            throw new IllegalArgumentException("Layout spacing must be finite and positive");
        }
    }

    private Map<String, Node> nodesById(Graph graph) {
        Map<String, Node> nodes = new TreeMap<>();
        for (Node node : graph.nodes()) {
            nodes.put(node.id(), node);
        }
        return nodes;
    }

    private Map<String, SortedSet<String>> adjacency(Graph graph, Map<String, Node> nodes) {
        Map<String, SortedSet<String>> adjacent = new TreeMap<>();
        for (String id : nodes.keySet()) {
            adjacent.put(id, new TreeSet<>());
        }
        for (Edge edge : graph.edges()) {
            if (!edge.source().equals(edge.target())) {
                adjacent.get(edge.source()).add(edge.target());
                adjacent.get(edge.target()).add(edge.source());
            }
        }
        return adjacent;
    }

    private Map<String, Integer> distances(String center, Map<String, SortedSet<String>> adjacent) {
        Map<String, Integer> distance = new HashMap<>();
        Queue<String> pending = new ArrayDeque<>();
        distance.put(center, 0);
        pending.add(center);
        while (!pending.isEmpty()) {
            String source = pending.remove();
            for (String target : adjacent.get(source)) {
                if (!distance.containsKey(target)) {
                    distance.put(target, distance.get(source) + 1);
                    pending.add(target);
                }
            }
        }
        return distance;
    }

    private RadialLayout arrange(Set<String> ids, Map<String, Node> nodes,
            Map<String, SortedSet<String>> adjacent, Direction direction, double spacing) {
        String center = ids.stream()
                .min(Comparator.<String>comparingInt(id -> -adjacent.get(id).size())
                        .thenComparing(Comparator.naturalOrder()))
                .orElseThrow();
        Map<String, Integer> distance = distances(center, adjacent);
        List<String> others = new ArrayList<>(ids);
        others.remove(center);
        others.sort(
                Comparator.<String>comparingInt(id -> distance.getOrDefault(id, Integer.MAX_VALUE))
                        .thenComparing(Comparator.naturalOrder()));

        Map<String, Position> raw = new LinkedHashMap<>();
        Node central = nodes.get(center);
        raw.put(center, new Position(-central.width() / 2, -central.height() / 2));
        if (!others.isEmpty()) {
            double outerRadius = 0;
            for (String id : others) {
                Node node = nodes.get(id);
                outerRadius = Math.max(outerRadius,
                        StrictMath.hypot(node.width() / 2, node.height() / 2));
            }
            double centralRadius = StrictMath.hypot(central.width() / 2, central.height() / 2);
            double radius = centralRadius + outerRadius + spacing;
            if (others.size() > 1) {
                double angularRadius = (2 * outerRadius + spacing)
                        / (2 * StrictMath.sin(Math.PI / others.size()));
                radius = Math.max(radius, angularRadius);
            }
            requireFinite(radius, radius);
            double start = switch (direction) {
                case LEFT_TO_RIGHT -> 0;
                case RIGHT_TO_LEFT -> Math.PI;
                case TOP_TO_BOTTOM -> Math.PI / 2;
                case BOTTOM_TO_TOP -> -Math.PI / 2;
            };
            for (int i = 0; i < others.size(); i++) {
                Node node = nodes.get(others.get(i));
                double angle = start + 2 * Math.PI * i / others.size();
                double x = radius * StrictMath.cos(angle) - node.width() / 2;
                double y = radius * StrictMath.sin(angle) - node.height() / 2;
                requireFinite(x, y);
                raw.put(node.id(), new Position(x, y));
            }
        }
        return normalize(center, raw, nodes);
    }

    private RadialLayout normalize(String center, Map<String, Position> raw,
            Map<String, Node> nodes) {
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        for (var entry : raw.entrySet()) {
            Position position = entry.getValue();
            Node node = nodes.get(entry.getKey());
            minX = Math.min(minX, position.x());
            minY = Math.min(minY, position.y());
            maxX = Math.max(maxX, position.x() + node.width());
            maxY = Math.max(maxY, position.y() + node.height());
        }
        double width = maxX - minX;
        double height = maxY - minY;
        requireFinite(width, height);
        Map<String, Position> positions = new LinkedHashMap<>();
        for (var entry : raw.entrySet()) {
            double x = entry.getValue().x() - minX;
            double y = entry.getValue().y() - minY;
            requireFinite(x, y);
            positions.put(entry.getKey(), new Position(x, y));
        }
        return new RadialLayout(center, positions, width, height);
    }

    private void requireFinite(double x, double y) {
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("Layout dimensions exceed finite coordinates");
        }
    }

    private record RadialLayout(String center, Map<String, Position> positions, double width,
            double height) {
    }
}
