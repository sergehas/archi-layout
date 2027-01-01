package org.archilayout.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.archilayout.core.Direction;
import org.archilayout.core.Edge;
import org.archilayout.core.Graph;
import org.archilayout.core.Node;
import org.archilayout.core.Position;
import org.archilayout.core.StarLayout;
import org.junit.jupiter.api.Test;

/**
 * Exercises star and cluster layouts through their host-neutral interface.
 */
class StarLayoutTest {
    @Test
    void placesTheMostConnectedInstanceAtTheCenter() {
        var graph = new Graph(
                List.of(new Node("a", 20, 20), new Node("b", 20, 20), new Node("c", 20, 20)),
                List.of(new Edge("a", "b"), new Edge("b", "c")));

        var positions = new StarLayout().layout(graph, Direction.LEFT_TO_RIGHT, 10);

        assertTrue(positions.get("a").x() >= positions.get("b").x() + 20);
        assertTrue(positions.get("c").x() + 20 <= positions.get("b").x());
    }

    @Test
    void orientsTheFirstNeighborInEveryDirection() {
        var graph = new Graph(
                List.of(new Node("a", 20, 20), new Node("b", 20, 20), new Node("c", 20, 20)),
                List.of(new Edge("a", "b"), new Edge("b", "c")));
        var layout = new StarLayout();

        var right = layout.layout(graph, Direction.LEFT_TO_RIGHT, 10);
        var left = layout.layout(graph, Direction.RIGHT_TO_LEFT, 10);
        var down = layout.layout(graph, Direction.TOP_TO_BOTTOM, 10);
        var up = layout.layout(graph, Direction.BOTTOM_TO_TOP, 10);

        assertTrue(right.get("a").x() >= right.get("b").x() + 20);
        assertTrue(left.get("a").x() + 20 <= left.get("b").x());
        assertTrue(down.get("a").y() >= down.get("b").y() + 20);
        assertTrue(up.get("a").y() + 20 <= up.get("b").y());
    }

    @Test
    void selectsCentersDeterministicallyAndIncludesDisconnectedNodes() {
        var first = new Graph(
                List.of(new Node("c", 20, 20), new Node("b", 20, 20), new Node("a", 20, 20)),
                List.of(new Edge("a", "b"), new Edge("a", "b"), new Edge("c", "c")));
        var second = new Graph(
                List.of(new Node("a", 20, 20), new Node("b", 20, 20), new Node("c", 20, 20)),
                List.of(new Edge("c", "c"), new Edge("b", "a")));
        var layout = new StarLayout();

        var positions = layout.layout(first, Direction.LEFT_TO_RIGHT, 10);

        assertEquals(positions, layout.layout(second, Direction.LEFT_TO_RIGHT, 10));
        assertTrue(positions.get("b").x() >= positions.get("a").x() + 20);
        assertTrue(positions.get("c").x() + 20 <= positions.get("a").x());
    }

    @Test
    void arrangesAndSeparatesConnectedClustersAndSingletons() {
        var nodes = List.of(new Node("a", 20, 10), new Node("b", 10, 30), new Node("c", 35, 15),
                new Node("d", 15, 20), new Node("z", 10, 10));
        var graph = new Graph(nodes, List.of(new Edge("a", "b"), new Edge("c", "d")));
        var reversed = new Graph(
                List.of(nodes.get(4), nodes.get(3), nodes.get(2), nodes.get(1), nodes.get(0)),
                List.of(new Edge("d", "c"), new Edge("b", "a")));
        var layout = new StarLayout();

        for (Direction direction : Direction.values()) {
            var positions = layout.layoutClusters(graph, direction, 10);
            assertEquals(positions, layout.layoutClusters(reversed, direction, 10));
            assertEquals(5, positions.size());
            assertNoOverlap(nodes, positions);
        }
    }

    @Test
    void separatesDifferentlySizedInstancesInOneStar() {
        var nodes = new ArrayList<Node>();
        var edges = new ArrayList<Edge>();
        nodes.add(new Node("center", 30, 45));
        for (int i = 0; i < 12; i++) {
            String id = "node" + i;
            nodes.add(new Node(id, 10 + i * 7, 15 + i * 3));
            edges.add(new Edge("center", id));
        }

        var positions = new StarLayout().layout(new Graph(nodes, edges), Direction.TOP_TO_BOTTOM,
                12);

        assertEquals(nodes.size(), positions.size());
        assertNoOverlap(nodes, positions);
    }

    @Test
    void separatesVariedInstanceSizesAcrossDirectionsAndComponents() {
        var random = new Random(213);
        var layout = new StarLayout();
        for (int sample = 0; sample < 12; sample++) {
            var nodes = new ArrayList<Node>();
            var edges = new ArrayList<Edge>();
            for (int i = 0; i < 24; i++) {
                String id = "node" + i;
                nodes.add(new Node(id, 1 + random.nextInt(200), 1 + random.nextInt(100)));
                if (i > 0 && i < 18) {
                    edges.add(new Edge("node0", id));
                }
            }
            var graph = new Graph(nodes, edges);
            for (Direction direction : Direction.values()) {
                assertNoOverlap(nodes, layout.layout(graph, direction, 5));
                assertNoOverlap(nodes, layout.layoutClusters(graph, direction, 5));
            }
        }
    }

    @Test
    void handlesEmptyAndSingletonGraphs() {
        var layout = new StarLayout();
        var empty = new Graph(List.of(), List.of());
        var single = new Graph(List.of(new Node("a", 20, 10)), List.of());

        assertEquals(Map.of(), layout.layout(empty, Direction.LEFT_TO_RIGHT, 5));
        assertEquals(Map.of(), layout.layoutClusters(empty, Direction.LEFT_TO_RIGHT, 5));
        assertEquals(Map.of("a", new Position(0, 0)),
                layout.layout(single, Direction.RIGHT_TO_LEFT, 5));
        assertEquals(Map.of("a", new Position(0, 0)),
                layout.layoutClusters(single, Direction.TOP_TO_BOTTOM, 5));
    }

    @Test
    void rejectsInvalidInputAndOverflowingGeometry() {
        var layout = new StarLayout();
        var graph = new Graph(List.of(new Node("a", 10, 10)), List.of());

        assertThrows(IllegalArgumentException.class,
                () -> layout.layout(null, Direction.LEFT_TO_RIGHT, 5));
        assertThrows(IllegalArgumentException.class, () -> layout.layout(graph, null, 5));
        assertThrows(IllegalArgumentException.class,
                () -> layout.layout(graph, Direction.LEFT_TO_RIGHT, 0));
        assertThrows(IllegalArgumentException.class,
                () -> layout.layoutClusters(graph, Direction.LEFT_TO_RIGHT, Double.NaN));
        assertThrows(IllegalArgumentException.class,
                () -> layout.layout(new Graph(graph.nodes(), List.of(new Edge("a", "missing"))),
                        Direction.LEFT_TO_RIGHT, 5));
        var wide = new Graph(List.of(new Node("a", 1e308, 1), new Node("b", 1e308, 1)), List.of());
        var tall = new Graph(List.of(new Node("a", 1, 1e308), new Node("b", 1, 1e308)), List.of());
        assertThrows(IllegalArgumentException.class,
                () -> layout.layout(wide, Direction.LEFT_TO_RIGHT, 5));
        assertThrows(IllegalArgumentException.class,
                () -> layout.layout(tall, Direction.TOP_TO_BOTTOM, 5));
    }

    private void assertNoOverlap(List<Node> nodes, Map<String, Position> positions) {
        for (int i = 0; i < nodes.size(); i++) {
            Node first = nodes.get(i);
            Position a = positions.get(first.id());
            for (int j = i + 1; j < nodes.size(); j++) {
                Node second = nodes.get(j);
                Position b = positions.get(second.id());
                assertTrue(a.x() + first.width() <= b.x() || b.x() + second.width() <= a.x()
                        || a.y() + first.height() <= b.y() || b.y() + second.height() <= a.y(),
                        first.id() + " overlaps " + second.id());
            }
        }
    }
}
