package org.archilayout.tests;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.archilayout.core.Direction;
import org.archilayout.core.Edge;
import org.archilayout.core.Graph;
import org.archilayout.core.Node;
import org.archilayout.elk.ElkLayout;
import org.junit.jupiter.api.Test;

/**
 * Exercises the layout adapter against the real ELK runtime.
 */
class ElkLayoutTest {
    /**
     * Connected nodes follow the requested layout direction.
     */
    @Test
    void positionsConnectedNodesLeftToRight() {
        var graph = new Graph(List.of(new Node("first", 80, 40), new Node("second", 80, 40)),
                List.of(new Edge("first", "second")));

        var result = new ElkLayout().layout(graph, Direction.LEFT_TO_RIGHT);

        assertTrue(result.get("first").x() + 80 <= result.get("second").x());
    }

    /**
     * Duplicate visual instance identifiers cannot be mapped back to the diagram.
     */
    @Test
    void rejectsDuplicateNodeIdentifiers() {
        var graph = new Graph(List.of(new Node("same", 80, 40), new Node("same", 80, 40)),
                List.of());

        assertThrows(IllegalArgumentException.class,
                () -> new ElkLayout().layout(graph, Direction.LEFT_TO_RIGHT));
    }

    /**
     * Edges cannot reference visual instances outside the supplied graph.
     */
    @Test
    void rejectsMissingEdgeEndpoint() {
        var graph = new Graph(List.of(new Node("first", 80, 40)),
                List.of(new Edge("first", "missing")));

        assertThrows(IllegalArgumentException.class,
                () -> new ElkLayout().layout(graph, Direction.LEFT_TO_RIGHT));
        var missingSource = new Graph(List.of(new Node("first", 80, 40)),
                List.of(new Edge("missing", "first")));
        assertThrows(IllegalArgumentException.class,
                () -> new ElkLayout().layout(missingSource, Direction.LEFT_TO_RIGHT));
    }

    /**
     * Layout dimensions must be finite and positive.
     */
    @Test
    void rejectsInvalidNodeDimensions() {
        assertThrows(IllegalArgumentException.class, () -> new Node("first", Double.NaN, 40));
        assertThrows(IllegalArgumentException.class,
                () -> new Node("first", 80, Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> new Node("first", 0, 40));
        assertThrows(IllegalArgumentException.class, () -> new Node("first", 80, 0));
    }

    /**
     * The remaining three directions position connected nodes in the requested
     * order.
     */
    @Test
    void positionsConnectedNodesInEveryDirection() {
        var graph = new Graph(List.of(new Node("first", 80, 40), new Node("second", 80, 40)),
                List.of(new Edge("first", "second")));
        var layout = new ElkLayout();

        var left = layout.layout(graph, Direction.RIGHT_TO_LEFT);
        var down = layout.layout(graph, Direction.TOP_TO_BOTTOM);
        var up = layout.layout(graph, Direction.BOTTOM_TO_TOP);

        assertTrue(left.get("second").x() + 80 <= left.get("first").x());
        assertTrue(down.get("first").y() + 40 <= down.get("second").y());
        assertTrue(up.get("second").y() + 40 <= up.get("first").y());
    }

    /**
     * An identifier must identify a real visual instance.
     */
    @Test
    void rejectsBlankNodeIdentifier() {
        assertThrows(IllegalArgumentException.class, () -> new Node(null, 80, 40));
        assertThrows(IllegalArgumentException.class, () -> new Node(" ", 80, 40));
    }

    @Test
    void rejectsMissingGraphOrDirection() {
        var layout = new ElkLayout();
        assertThrows(IllegalArgumentException.class,
                () -> layout.layout(null, Direction.LEFT_TO_RIGHT));
        assertThrows(IllegalArgumentException.class,
                () -> layout.layout(new Graph(List.of(), List.of()), null));
    }
}
