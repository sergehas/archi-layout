package org.archilayout.archi.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.archilayout.archi.ArchiGraphAdapter;
import org.archilayout.archi.LayeredDiagramLayout;
import org.archilayout.core.Direction;
import org.archilayout.core.Edge;
import org.archilayout.core.Graph;
import org.archilayout.core.Node;
import org.archilayout.elk.ElkLayout;
import org.junit.jupiter.api.Test;

import com.archimatetool.model.IArchimateFactory;

/**
 * Exercises the adapter against the release-matched Archi model bundles.
 */
class ArchiGraphAdapterTest {
    @Test
    void rejectsNonemptySelectionThatIsNotAVisualInstance() {
        var diagram = IArchimateFactory.eINSTANCE.createArchimateDiagramModel();
        var object = IArchimateFactory.eINSTANCE.createDiagramModelArchimateObject();
        object.setId("object");
        object.setBounds(0, 0, 80, 40);
        diagram.getChildren().add(object);

        assertThrows(IllegalArgumentException.class, () -> new LayeredDiagramLayout()
                .createCommand(diagram, List.of("not an object"), Direction.LEFT_TO_RIGHT));
        assertEquals(0, object.getBounds().getX());
    }

    /**
     * The layout identifier belongs to the visual instance, not its semantic
     * element.
     */
    @Test
    void mapsVisualInstanceAndMeasuredDimensions() {
        var object = IArchimateFactory.eINSTANCE.createDiagramModelArchimateObject();
        object.setId("view-instance");

        assertEquals(new Node("view-instance", 100, 50),
                new ArchiGraphAdapter().toNode(object, 100, 50));
    }

    /**
     * The Archi model and ELK bundles can cooperate in the same OSGi runtime.
     */
    @Test
    void laysOutMappedArchiInstances() {
        var first = IArchimateFactory.eINSTANCE.createDiagramModelArchimateObject();
        var second = IArchimateFactory.eINSTANCE.createDiagramModelArchimateObject();
        first.setId("first");
        second.setId("second");
        var adapter = new ArchiGraphAdapter();
        var graph = new Graph(
                List.of(adapter.toNode(first, 80, 40), adapter.toNode(second, 80, 40)),
                List.of(new Edge("first", "second")));

        var positions = new ElkLayout().layout(graph, Direction.LEFT_TO_RIGHT);

        assertTrue(positions.get("first").x() + 80 <= positions.get("second").x());
    }
}
