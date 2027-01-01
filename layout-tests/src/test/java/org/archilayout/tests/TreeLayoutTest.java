package org.archilayout.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.archilayout.core.Direction;
import org.archilayout.core.Edge;
import org.archilayout.core.Graph;
import org.archilayout.core.Node;
import org.archilayout.elk.TreeLayout;
import org.junit.jupiter.api.Test;

/**
 * Exercises tree layout through the public ELK-backed adapter.
 */
class TreeLayoutTest {
    @Test
    void placesACycleAsADeterministicSpanningTreeWithoutChangingItsConnections() {
        var edges = List.of(new Edge("a", "b"), new Edge("b", "c"), new Edge("c", "a"));
        var graph = new Graph(
                List.of(new Node("a", 30, 20), new Node("b", 30, 20), new Node("c", 30, 20)),
                edges);

        var positions = new TreeLayout().layout(graph, Direction.LEFT_TO_RIGHT);

        assertTrue(positions.get("a").x() + 30 <= positions.get("b").x());
        assertTrue(positions.get("b").x() + 30 <= positions.get("c").x());
        assertEquals(edges, graph.edges());
    }

    @Test
    void placesParentsBeforeChildrenInEveryDirectionWithRequestedSpacing() {
        var graph = new Graph(List.of(new Node("a", 30, 20), new Node("b", 30, 20)),
                List.of(new Edge("a", "b")));
        var layout = new TreeLayout();

        var right = layout.layout(graph, Direction.LEFT_TO_RIGHT, 50);
        var left = layout.layout(graph, Direction.RIGHT_TO_LEFT, 50);
        var down = layout.layout(graph, Direction.TOP_TO_BOTTOM, 50);
        var up = layout.layout(graph, Direction.BOTTOM_TO_TOP, 50);

        assertTrue(right.get("a").x() + 80 <= right.get("b").x());
        assertTrue(left.get("b").x() + 80 <= left.get("a").x());
        assertTrue(down.get("a").y() + 70 <= down.get("b").y());
        assertTrue(up.get("b").y() + 70 <= up.get("a").y());
    }

    @Test
    void choosesTheSameForestRegardlessOfInputOrder() {
        var first = new Graph(
                List.of(new Node("a", 30, 20), new Node("b", 30, 20), new Node("c", 30, 20),
                        new Node("d", 30, 20), new Node("isolated", 30, 20)),
                List.of(new Edge("a", "b"), new Edge("a", "c"), new Edge("b", "d"),
                        new Edge("c", "d"), new Edge("a", "b"), new Edge("d", "d")));
        var second = new Graph(
                List.of(new Node("isolated", 30, 20), new Node("d", 30, 20), new Node("c", 30, 20),
                        new Node("b", 30, 20), new Node("a", 30, 20)),
                List.of(new Edge("d", "d"), new Edge("a", "b"), new Edge("c", "d"),
                        new Edge("b", "d"), new Edge("a", "c"), new Edge("a", "b")));
        var layout = new TreeLayout();

        assertEquals(layout.layout(first, Direction.LEFT_TO_RIGHT),
                layout.layout(second, Direction.LEFT_TO_RIGHT));
        assertEquals(5, layout.layout(first, Direction.LEFT_TO_RIGHT).size());
    }

    @Test
    void returnsNoPositionsForAnEmptyGraph() {
        assertEquals(0, new TreeLayout()
                .layout(new Graph(List.of(), List.of()), Direction.LEFT_TO_RIGHT).size());
    }

    @Test
    void rejectsInvalidInput() {
        var layout = new TreeLayout();
        var graph = new Graph(List.of(new Node("a", 30, 20)), List.of());

        assertThrows(IllegalArgumentException.class,
                () -> layout.layout(null, Direction.LEFT_TO_RIGHT));
        assertThrows(IllegalArgumentException.class, () -> layout.layout(graph, null));
        assertThrows(IllegalArgumentException.class,
                () -> layout.layout(graph, Direction.LEFT_TO_RIGHT, 0));
        assertThrows(IllegalArgumentException.class,
                () -> layout.layout(graph, Direction.LEFT_TO_RIGHT, Double.NaN));
        assertThrows(IllegalArgumentException.class,
                () -> layout.layout(new Graph(graph.nodes(), List.of(new Edge("a", "missing"))),
                        Direction.LEFT_TO_RIGHT));
    }
}
