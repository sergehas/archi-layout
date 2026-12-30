package org.archilayout.archi.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.draw2d.Bendpoint;
import org.eclipse.draw2d.BendpointConnectionRouter;
import org.eclipse.draw2d.ChopboxAnchor;
import org.eclipse.draw2d.Figure;
import org.eclipse.draw2d.PolylineConnection;
import org.eclipse.draw2d.RelativeBendpoint;
import org.eclipse.draw2d.ScalableFreeformLayeredPane;
import org.eclipse.draw2d.geometry.Dimension;
import org.eclipse.draw2d.geometry.Point;
import org.eclipse.draw2d.geometry.Rectangle;
import org.junit.jupiter.api.Test;

import com.archimatetool.editor.model.DiagramModelUtils;
import com.archimatetool.model.IArchimateFactory;

class ArchiBendpointGeometryTest {
    @Test
    void hostRelativeBendpointsRemainAtTheirPlannedCoordinatesAcrossZoom() {
        var factory = IArchimateFactory.eINSTANCE;
        var source = factory.createDiagramModelArchimateObject();
        var target = factory.createDiagramModelArchimateObject();
        source.setBounds(0, 0, 80, 40);
        target.setBounds(220, 80, 80, 40);
        var model = factory.createDiagramModelConnection();
        model.connect(source, target);
        model.getBendpoints()
                .add(DiagramModelUtils.createBendPointFromAbsolutePosition(model, 140, 20));
        model.getBendpoints()
                .add(DiagramModelUtils.createBendPointFromAbsolutePosition(model, 140, 100));

        var sourceFigure = new Figure();
        sourceFigure.setBounds(new Rectangle(0, 0, 80, 40));
        var targetFigure = new Figure();
        targetFigure.setBounds(new Rectangle(220, 80, 80, 40));
        var connection = new PolylineConnection();
        var pane = new ScalableFreeformLayeredPane();
        pane.add(sourceFigure);
        pane.add(targetFigure);
        pane.add(connection);
        connection.setSourceAnchor(new ChopboxAnchor(sourceFigure));
        connection.setTargetAnchor(new ChopboxAnchor(targetFigure));
        List<Bendpoint> points = new ArrayList<>();
        for (int i = 0; i < model.getBendpoints().size(); i++) {
            var stored = model.getBendpoints().get(i);
            var point = new RelativeBendpoint(connection);
            point.setRelativeDimensions(new Dimension(stored.getStartX(), stored.getStartY()),
                    new Dimension(stored.getEndX(), stored.getEndY()));
            point.setWeight((i + 1) / ((float) model.getBendpoints().size() + 1));
            points.add(point);
        }
        var router = new BendpointConnectionRouter();
        connection.setConnectionRouter(router);
        connection.setRoutingConstraint(points);
        for (double zoom : new double[]{0.5, 1, 2}) {
            pane.setScale(zoom);
            router.route(connection);
            var result = connection.getPoints();
            assertEquals(4, result.size(), "zoom=" + zoom);
            assertEquals(new Point(140, 20), result.getPoint(1), "zoom=" + zoom);
            assertEquals(new Point(140, 100), result.getPoint(2), "zoom=" + zoom);
            assertEquals(80, result.getPoint(0).x, "zoom=" + zoom);
            assertTrue(result.getPoint(0).y >= 19 && result.getPoint(0).y <= 20, "zoom=" + zoom);
            assertTrue(result.getPoint(3).x >= 218 && result.getPoint(3).x <= 220, "zoom=" + zoom);
            assertTrue(result.getPoint(3).y >= 99 && result.getPoint(3).y <= 100, "zoom=" + zoom);
        }
    }
}
