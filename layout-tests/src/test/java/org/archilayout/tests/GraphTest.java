package org.archilayout.tests;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.archilayout.core.Edge;
import org.archilayout.core.Graph;
import org.archilayout.core.Node;
import org.junit.jupiter.api.Test;

/**
 * Exercises validation shared by layout implementations.
 */
class GraphTest {
    @Test
    void rejectsConnectionsToMissingVisualInstances() {
        var graph = new Graph(List.of(new Node("first", 10, 10)),
                List.of(new Edge("first", "missing")));

        assertThrows(IllegalArgumentException.class, graph::validate);
    }
}
