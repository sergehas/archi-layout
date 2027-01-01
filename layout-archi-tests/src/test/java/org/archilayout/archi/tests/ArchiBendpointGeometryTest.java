package org.archilayout.archi.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.archilayout.core.OrthogonalRouter;
import org.archilayout.core.OrthogonalRouter.Obstacle;
import org.eclipse.draw2d.Bendpoint;
import org.eclipse.draw2d.BendpointConnectionRouter;
import org.eclipse.draw2d.ChopboxAnchor;
import org.eclipse.draw2d.ConnectionAnchor;
import org.eclipse.draw2d.Figure;
import org.eclipse.draw2d.IFigure;
import org.eclipse.draw2d.PolylineConnection;
import org.eclipse.draw2d.RelativeBendpoint;
import org.eclipse.draw2d.ScalableFreeformLayeredPane;
import org.eclipse.draw2d.geometry.Dimension;
import org.eclipse.draw2d.geometry.Point;
import org.eclipse.draw2d.geometry.Rectangle;
import org.eclipse.swt.widgets.Display;
import org.junit.jupiter.api.Test;

import com.archimatetool.editor.model.DiagramModelUtils;
import com.archimatetool.editor.diagram.figures.diagram.GroupFigure;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IDiagramModelConnection;
import com.archimatetool.model.IDiagramModelGroup;

class ArchiBendpointGeometryTest {
    @Test
    void hostRelativeBendpointsRemainAtTheirPlannedCoordinatesAcrossZoom() {
        var model = model();
        model.getBendpoints()
                .add(DiagramModelUtils.createBendPointFromAbsolutePosition(model, 140, 20));
        model.getBendpoints()
                .add(DiagramModelUtils.createBendPointFromAbsolutePosition(model, 140, 100));

        var fixture = figure(model);
        for (double zoom : new double[]{0.5, 1, 2}) {
            fixture.pane().setScale(zoom);
            fixture.router().route(fixture.connection());
            var result = fixture.connection().getPoints();
            assertEquals(4, result.size(), "zoom=" + zoom);
            assertEquals(new Point(140, 20), result.getPoint(1), "zoom=" + zoom);
            assertEquals(new Point(140, 100), result.getPoint(2), "zoom=" + zoom);
            assertEquals(80, result.getPoint(0).x, "zoom=" + zoom);
            assertTrue(result.getPoint(0).y >= 19 && result.getPoint(0).y <= 20, "zoom=" + zoom);
            assertTrue(result.getPoint(3).x >= 218 && result.getPoint(3).x <= 220, "zoom=" + zoom);
            assertTrue(result.getPoint(3).y >= 99 && result.getPoint(3).y <= 100, "zoom=" + zoom);
        }
    }

    @Test
    void computedPortsAndBendpointsSurviveHostConversion() {
        var model = model();
        var path = new OrthogonalRouter().routeBetween(new Obstacle(0, 0, 80, 40),
                new Obstacle(220, 80, 300, 120), List.of(new Obstacle(120, 0, 170, 75)), 10);
        for (int i = 1; i < path.size() - 1; i++) {
            var point = path.get(i);
            model.getBendpoints().add(DiagramModelUtils.createBendPointFromAbsolutePosition(model,
                    point.x(), point.y()));
        }
        var fixture = figure(model);
        for (double zoom : new double[]{0.5, 1, 2}) {
            fixture.pane().setScale(zoom);
            fixture.router().route(fixture.connection());
            var result = fixture.connection().getPoints();
            assertEquals(path.size(), result.size(), "zoom=" + zoom);
            for (int i = 1; i < path.size() - 1; i++) {
                assertEquals(new Point(path.get(i).x(), path.get(i).y()), result.getPoint(i),
                        "zoom=" + zoom + ", point=" + i);
            }
            assertTrue(Math.abs(result.getPoint(0).x - path.getFirst().x()) <= 2);
            assertTrue(Math.abs(result.getPoint(0).y - path.getFirst().y()) <= 2);
            assertTrue(Math.abs(result.getPoint(path.size() - 1).x - path.getLast().x()) <= 2);
            assertTrue(Math.abs(result.getPoint(path.size() - 1).y - path.getLast().y()) <= 2);
        }
    }

    @Test
    void computedRouteUsesActualRectangularGroupAnchorsAcrossZoom() {
        var display = new Display();
        var factory = IArchimateFactory.eINSTANCE;
        var source = factory.createDiagramModelGroup();
        source.setBorderType(IDiagramModelGroup.BORDER_RECTANGLE);
        source.setBounds(0, 0, 80, 40);
        var target = factory.createDiagramModelGroup();
        target.setBorderType(IDiagramModelGroup.BORDER_RECTANGLE);
        target.setBounds(220, 80, 80, 40);
        var model = factory.createDiagramModelConnection();
        model.connect(source, target);
        var path = new OrthogonalRouter().routeBetween(new Obstacle(0, 0, 80, 40),
                new Obstacle(220, 80, 300, 120), List.of(new Obstacle(120, 0, 170, 75)), 10);
        for (int i = 1; i < path.size() - 1; i++) {
            var point = path.get(i);
            model.getBendpoints().add(DiagramModelUtils.createBendPointFromAbsolutePosition(model,
                    point.x(), point.y()));
        }
        var sourceFigure = new GroupFigure(source);
        var targetFigure = new GroupFigure(target);
        try {
            sourceFigure.setBounds(new Rectangle(0, 0, 80, 40));
            targetFigure.setBounds(new Rectangle(220, 80, 80, 40));
            var fixture = figure(model, sourceFigure, targetFigure,
                    sourceFigure.getDefaultConnectionAnchor(),
                    targetFigure.getDefaultConnectionAnchor());
            for (double zoom : new double[]{0.5, 1, 2}) {
                fixture.pane().setScale(zoom);
                fixture.router().route(fixture.connection());
                var result = fixture.connection().getPoints();
                assertEquals(path.size(), result.size(), "zoom=" + zoom);
                for (int i = 1; i < path.size() - 1; i++) {
                    assertEquals(new Point(path.get(i).x(), path.get(i).y()), result.getPoint(i),
                            "zoom=" + zoom + ", point=" + i);
                }
                assertTrue(Math.abs(result.getPoint(0).x - path.getFirst().x()) <= 2);
                assertTrue(Math.abs(result.getPoint(0).y - path.getFirst().y()) <= 2);
                assertTrue(Math.abs(result.getPoint(path.size() - 1).x - path.getLast().x()) <= 2);
                assertTrue(Math.abs(result.getPoint(path.size() - 1).y - path.getLast().y()) <= 2);
            }
        } finally {
            sourceFigure.dispose();
            targetFigure.dispose();
            display.dispose();
        }
    }

    private static IDiagramModelConnection model() {
        var factory = IArchimateFactory.eINSTANCE;
        var source = factory.createDiagramModelArchimateObject();
        var target = factory.createDiagramModelArchimateObject();
        source.setBounds(0, 0, 80, 40);
        target.setBounds(220, 80, 80, 40);
        var model = factory.createDiagramModelConnection();
        model.connect(source, target);
        return model;
    }

    private static Fixture figure(IDiagramModelConnection model) {
        var sourceFigure = new Figure();
        sourceFigure.setBounds(new Rectangle(0, 0, 80, 40));
        var targetFigure = new Figure();
        targetFigure.setBounds(new Rectangle(220, 80, 80, 40));
        return figure(model, sourceFigure, targetFigure, new ChopboxAnchor(sourceFigure),
                new ChopboxAnchor(targetFigure));
    }

    private static Fixture figure(IDiagramModelConnection model, IFigure sourceFigure,
            IFigure targetFigure, ConnectionAnchor sourceAnchor, ConnectionAnchor targetAnchor) {
        var connection = new PolylineConnection();
        var pane = new ScalableFreeformLayeredPane();
        pane.add(sourceFigure);
        pane.add(targetFigure);
        pane.add(connection);
        connection.setSourceAnchor(sourceAnchor);
        connection.setTargetAnchor(targetAnchor);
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
        return new Fixture(connection, pane, router);
    }

    private record Fixture(PolylineConnection connection, ScalableFreeformLayeredPane pane,
            BendpointConnectionRouter router) {
    }
}
