package org.archilayout.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.archilayout.core.Direction;
import org.archilayout.core.Edge;
import org.archilayout.core.Graph;
import org.archilayout.core.GridLayout;
import org.archilayout.core.Node;
import org.archilayout.core.Position;
import org.junit.jupiter.api.Test;

/**
 * Exercises the host-independent grid arrangement.
 */
class GridLayoutTest {
    @Test
    void placesVisualInstancesInIdentifierOrder() {
        var graph = new Graph(List.of(new Node("b", 10, 20), new Node("a", 20, 10)), List.of());

        assertEquals(Map.of("a", new Position(0, 0), "b", new Position(50, 0)),
                new GridLayout().layout(graph, Direction.LEFT_TO_RIGHT, 30));
    }

    @Test
    void fillsRowsAndColumnsInEveryDirectionWithoutOverlappingDifferentSizes() {
        var graph = new Graph(List.of(new Node("e", 15, 12), new Node("c", 30, 15),
                new Node("a", 20, 10), new Node("d", 40, 25), new Node("b", 10, 20)),
                List.of(new Edge("a", "b")));
        var layout = new GridLayout();

        assertEquals(
                Map.of("a", new Position(0, 0), "b", new Position(45, 0), "c", new Position(65, 0),
                        "d", new Position(0, 25), "e", new Position(45, 25)),
                layout.layout(graph, Direction.LEFT_TO_RIGHT, 5));
        assertEquals(
                Map.of("a", new Position(75, 0), "b", new Position(40, 0), "c", new Position(0, 0),
                        "d", new Position(55, 25), "e", new Position(35, 25)),
                layout.layout(graph, Direction.RIGHT_TO_LEFT, 5));
        assertEquals(
                Map.of("a", new Position(0, 0), "b", new Position(0, 30), "c", new Position(0, 55),
                        "d", new Position(35, 0), "e", new Position(35, 30)),
                layout.layout(graph, Direction.TOP_TO_BOTTOM, 5));
        assertEquals(
                Map.of("a", new Position(0, 60), "b", new Position(0, 20), "c", new Position(0, 0),
                        "d", new Position(35, 45), "e", new Position(35, 28)),
                layout.layout(graph, Direction.BOTTOM_TO_TOP, 5));
    }

    @Test
    void returnsNoPositionsForAnEmptyGraph() {
        assertEquals(Map.of(), new GridLayout().layout(new Graph(List.of(), List.of()),
                Direction.LEFT_TO_RIGHT, 5));
    }

    @Test
    void rejectsMissingGraphPartsAndDirection() {
        var layout = new GridLayout();
        var empty = new Graph(List.of(), List.of());

        assertThrows(IllegalArgumentException.class,
                () -> layout.layout(null, Direction.LEFT_TO_RIGHT, 5));
        assertThrows(IllegalArgumentException.class,
                () -> layout.layout(new Graph(null, List.of()), Direction.LEFT_TO_RIGHT, 5));
        assertThrows(IllegalArgumentException.class,
                () -> layout.layout(new Graph(List.of(), null), Direction.LEFT_TO_RIGHT, 5));
        assertThrows(IllegalArgumentException.class, () -> layout.layout(empty, null, 5));
    }

    @Test
    void rejectsInvalidSpacing() {
        var graph = new Graph(List.of(), List.of());
        var layout = new GridLayout();

        for (double spacing : new double[]{0, -1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class,
                    () -> layout.layout(graph, Direction.LEFT_TO_RIGHT, spacing));
        }
    }

    @Test
    void rejectsNullOrDuplicateNodesAndMissingEdgeEndpoints() {
        var layout = new GridLayout();
        var node = new Node("a", 10, 10);
        assertThrows(IllegalArgumentException.class,
                () -> layout.layout(new Graph(Arrays.asList((Node) null), List.of()),
                        Direction.LEFT_TO_RIGHT, 5));
        assertThrows(IllegalArgumentException.class, () -> layout
                .layout(new Graph(List.of(node, node), List.of()), Direction.LEFT_TO_RIGHT, 5));
        assertThrows(IllegalArgumentException.class,
                () -> layout.layout(new Graph(List.of(node), Arrays.asList((Edge) null)),
                        Direction.LEFT_TO_RIGHT, 5));
        assertThrows(IllegalArgumentException.class,
                () -> layout.layout(new Graph(List.of(node), List.of(new Edge(null, "a"))),
                        Direction.LEFT_TO_RIGHT, 5));
        assertThrows(IllegalArgumentException.class,
                () -> layout.layout(new Graph(List.of(node), List.of(new Edge("a", "missing"))),
                        Direction.LEFT_TO_RIGHT, 5));
    }

    @Test
    void rejectsGridDimensionsThatOverflow() {
        var layout = new GridLayout();
        var wide = new Graph(
                List.of(new Node("a", Double.MAX_VALUE, 1), new Node("b", Double.MAX_VALUE, 1)),
                List.of());
        var tall = new Graph(
                List.of(new Node("a", 1, Double.MAX_VALUE), new Node("b", 1, Double.MAX_VALUE)),
                List.of());

        assertThrows(IllegalArgumentException.class,
                () -> layout.layout(wide, Direction.LEFT_TO_RIGHT, 5));
        assertThrows(IllegalArgumentException.class,
                () -> layout.layout(tall, Direction.TOP_TO_BOTTOM, 5));
    }
}
