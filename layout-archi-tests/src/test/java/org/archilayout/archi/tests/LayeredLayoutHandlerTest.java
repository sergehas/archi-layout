package org.archilayout.archi.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Consumer;

import org.archilayout.archi.LayeredLayoutHandler;
import org.archilayout.archi.LayeredLayoutHandler.Algorithm;
import org.archilayout.archi.LayeredLayoutHandler.Routing;
import org.archilayout.archi.LayeredLayoutHandler.Settings;
import org.archilayout.core.Direction;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.expressions.EvaluationContext;
import org.eclipse.draw2d.Figure;
import org.eclipse.draw2d.LineBorder;
import org.eclipse.draw2d.SWTGraphics;
import org.eclipse.draw2d.geometry.Rectangle;
import org.eclipse.draw2d.text.TextFlow;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.gef.EditPart;
import org.eclipse.gef.GraphicalEditPart;
import org.eclipse.gef.GraphicalViewer;
import org.eclipse.gef.commands.CommandStack;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.IEditorSite;
import org.eclipse.ui.ISources;
import org.eclipse.ui.IWorkbenchPage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.archimatetool.editor.diagram.IDiagramModelEditor;
import com.archimatetool.editor.diagram.figures.diagram.GroupFigure;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IDiagramModelBendpoint;
import com.archimatetool.model.IDiagramModelConnection;
import com.archimatetool.model.IDiagramModelGroup;
import com.archimatetool.model.IDiagramModel;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.ILockable;
import com.archimatetool.model.impl.DiagramModelArchimateObject;
import com.archimatetool.model.impl.DiagramModelConnection;
import com.archimatetool.model.impl.DiagramModelGroup;

class LayeredLayoutHandlerTest {
    private Display display;
    private Shell shell;
    private Canvas control;
    private final IArchimateFactory factory = IArchimateFactory.eINSTANCE;
    private final List<String> errors = new ArrayList<>();
    private final Map<Object, Object> registry = new HashMap<>();
    private final CommandStack stack = new CommandStack();
    private int choice;
    private boolean active = true;
    private boolean available = true;
    private boolean stackAvailable = true;
    private boolean siteAvailable = true;
    private boolean pageAvailable = true;
    private boolean dialogClicked;
    private boolean invalidSpacingRejected;
    private List<String> visibleAlgorithms = List.of();
    private List<String> visibleDirections = List.of();
    private String initialSpacing;
    private IStructuredSelection selection = StructuredSelection.EMPTY;
    private final com.archimatetool.model.IArchimateDiagramModel diagram = factory
            .createArchimateDiagramModel();
    private IDiagramModelEditor editor;
    private GraphicalViewer viewer;

    @BeforeEach
    void setUp() {
        display = new Display();
        shell = new Shell(display);
        control = new Canvas(shell, SWT.NONE);
        viewer = proxy(GraphicalViewer.class, (method, arguments) -> switch (method) {
            case "getControl" -> available ? control : null;
            case "getSelection" -> selection;
            case "getEditPartRegistry" -> registry;
            default -> null;
        });
        IWorkbenchPage page = proxy(IWorkbenchPage.class,
                (method, arguments) -> "getActiveEditor".equals(method) && active ? editor : null);
        IEditorSite site = proxy(IEditorSite.class,
                (method, arguments) -> "getPage".equals(method) && pageAvailable ? page : null);
        editor = proxy(IDiagramModelEditor.class, (method, arguments) -> switch (method) {
            case "getSite" -> siteAvailable ? site : null;
            case "getModel" -> diagram;
            case "getGraphicalViewer" -> viewer;
            case "getAdapter" -> stackAvailable ? stack : null;
            default -> null;
        });
    }

    @AfterEach
    void tearDown() {
        shell.dispose();
        display.dispose();
    }

    @Test
    void appliesSelectionAndUndoThroughWorkbenchHandler() throws Exception {
        var first = object("first", 30, 40);
        var second = object("second", 1000, 1000);
        diagram.getChildren().add(first);
        diagram.getChildren().add(second);
        EditPart selected = proxy(EditPart.class,
                (method, arguments) -> "getModel".equals(method) ? first : null);
        selection = new StructuredSelection(selected);
        choice = 2;
        handler().execute(event(editor));

        assertTrue(errors.isEmpty());
        assertTrue(stack.canUndo());
        assertEquals(1000, second.getBounds().getX());
        stack.undo();
        assertEquals(30, first.getBounds().getX());
        assertEquals(40, first.getBounds().getY());
    }

    @Test
    void movesSelectedContainerAndDescendantOnceThroughWorkbenchHandler() throws Exception {
        var parent = factory.createDiagramModelGroup();
        parent.setId("parent");
        parent.setBounds(300, 40, 200, 150);
        var child = object("child", 10, 10);
        parent.getChildren().add(child);
        var other = object("other", 30, 40);
        diagram.getChildren().addAll(List.of(parent, other));
        factory.createDiagramModelConnection().connect(child, other);
        selection = new StructuredSelection(List.of(parent, child, other));
        choice = 2;

        handler().execute(event(editor));

        assertTrue(errors.isEmpty(), errors.toString());
        assertTrue(stack.canUndo());
        int movedX = parent.getBounds().getX();
        assertTrue(movedX != 300);
        assertEquals(10, child.getBounds().getX());
        stack.undo();
        assertEquals(300, parent.getBounds().getX());
        assertEquals(10, child.getBounds().getX());
        stack.redo();
        assertEquals(movedX, parent.getBounds().getX());
        assertEquals(10, child.getBounds().getX());
    }

    @Test
    void measuresAutomaticallySizedSelectedSubtreesThroughWorkbenchHandler() throws Exception {
        var parent = factory.createDiagramModelGroup();
        parent.setId("parent");
        parent.setBounds(300, 40, -1, 150);
        var child = object("child", 10, 10);
        child.getBounds().setHeight(-1);
        parent.getChildren().add(child);
        var other = object("other", 30, 40);
        diagram.getChildren().addAll(List.of(parent, other));
        var parentFigure = new Figure();
        parentFigure.setBounds(new Rectangle(300, 40, 200, 150));
        registry.put(parent, groupPart(parentFigure));
        var childFigure = new Figure();
        childFigure.setBounds(new Rectangle(10, 10, 80, 40));
        registry.put(child, groupPart(childFigure));
        selection = new StructuredSelection(List.of(parent, child, other));
        choice = 2;

        handler().execute(event(editor));

        assertTrue(errors.isEmpty(), errors.toString());
        assertTrue(stack.canUndo());
        assertEquals(-1, parent.getBounds().getWidth());
        assertEquals(-1, child.getBounds().getHeight());
        stack.undo();
        assertEquals(300, parent.getBounds().getX());
        assertEquals(-1, parent.getBounds().getWidth());
        assertEquals(-1, child.getBounds().getHeight());
    }

    @Test
    void appliesEachAlgorithmWithDirectionAndSpacingAsOneUndoableCommand() throws Exception {
        var first = object("first", 30, 40);
        var second = object("second", 300, 400);
        diagram.getChildren().add(first);
        diagram.getChildren().add(second);
        factory.createDiagramModelConnection().connect(first, second);
        for (Algorithm algorithm : Algorithm.values()) {
            for (Direction direction : Direction.values()) {
                var settings = new Settings(algorithm, direction, 40);
                var dialogs = new LayeredLayoutHandler.Dialogs() {
                    @Override
                    public Settings configure(Shell parent) {
                        return settings;
                    }

                    @Override
                    public void showError(Shell parent, String message) {
                        errors.add(message);
                    }
                };
                new LayeredLayoutHandler(dialogs).execute(event(editor));
                assertTrue(errors.isEmpty(), algorithm + " " + direction + ": " + errors);
                assertTrue(stack.canUndo());
                assertEquals(algorithm + " layout", stack.getUndoCommand().getLabel());
                int firstX = first.getBounds().getX();
                int firstY = first.getBounds().getY();
                int secondX = second.getBounds().getX();
                int secondY = second.getBounds().getY();
                switch (direction) {
                    case LEFT_TO_RIGHT -> assertTrue(secondX - firstX - 80 >= 39);
                    case RIGHT_TO_LEFT -> assertTrue(firstX - secondX - 80 >= 39);
                    case TOP_TO_BOTTOM -> assertTrue(secondY - firstY - 40 >= 39);
                    case BOTTOM_TO_TOP -> assertTrue(firstY - secondY - 40 >= 39);
                }
                stack.undo();
                assertEquals(30, first.getBounds().getX());
                assertEquals(300, second.getBounds().getX());
                stack.redo();
                assertEquals(firstX, first.getBounds().getX());
                assertEquals(secondX, second.getBounds().getX());
                stack.undo();
            }
        }
    }

    @Test
    void preservesBoundaryBendpointsForEveryAlgorithmThroughTheHandler() throws Exception {
        var first = object("first", 30, 40);
        var second = object("second", 300, 400);
        var stationary = object("stationary", 3000, 3000);
        diagram.getChildren().addAll(List.of(first, second, stationary));
        factory.createDiagramModelConnection().connect(first, second);
        var boundary = factory.createDiagramModelConnection();
        boundary.connect(second, stationary);
        var bendpoint = factory.createDiagramModelBendpoint();
        bendpoint.setStartX(27);
        boundary.getBendpoints().add(bendpoint);
        selection = new StructuredSelection(List.of(first, second));
        for (Algorithm algorithm : Algorithm.values()) {
            var settings = new Settings(algorithm, Direction.LEFT_TO_RIGHT, 40);
            var dialogs = new LayeredLayoutHandler.Dialogs() {
                @Override
                public Settings configure(Shell parent) {
                    return settings;
                }

                @Override
                public void showError(Shell parent, String message) {
                    errors.add(message);
                }
            };
            new LayeredLayoutHandler(dialogs).execute(event(editor));
            assertTrue(errors.isEmpty(), algorithm + ": " + errors);
            assertTrue(stack.canUndo());
            assertEquals(27, bendpoint.getStartX());
            assertEquals(3000, stationary.getBounds().getX());
            stack.undo();
            assertEquals(300, second.getBounds().getX());
            assertEquals(27, bendpoint.getStartX());
        }
    }

    @Test
    void recomputesSupportedRectangularRoutesAndRestoresThemWithUndo() throws Exception {
        var fixture = routingFixture();
        var second = fixture.second();
        var connection = fixture.connection();
        var old = fixture.old();
        for (Algorithm algorithm : Algorithm.values()) {
            for (Direction direction : Direction.values()) {
                var dialogs = new LayeredLayoutHandler.Dialogs() {
                    @Override
                    public Settings configure(Shell parent) {
                        return new Settings(algorithm, direction, 40, Routing.RECOMPUTE);
                    }

                    @Override
                    public void showError(Shell parent, String message) {
                        errors.add(message);
                    }
                };
                new LayeredLayoutHandler(dialogs).execute(event(editor));
                assertTrue(errors.isEmpty(), algorithm + " " + direction + ": " + errors);
                assertTrue(stack.canUndo());
                assertFalse(connection.getBendpoints().isEmpty());
                assertTrue(connection.getBendpoints().get(0) != old);
                int movedX = second.getBounds().getX();
                int movedY = second.getBounds().getY();
                int routeX = connection.getBendpoints().get(0).getStartX();
                stack.undo();
                assertEquals(400, second.getBounds().getX());
                assertEquals(300, second.getBounds().getY());
                assertSame(old, connection.getBendpoints().get(0));
                assertEquals(999, old.getStartX());
                stack.redo();
                assertEquals(movedX, second.getBounds().getX());
                assertEquals(movedY, second.getBounds().getY());
                assertEquals(routeX, connection.getBendpoints().get(0).getStartX());
                stack.undo();
            }
        }
        fixture.firstFigure().dispose();
        fixture.secondFigure().dispose();
    }

    @Test
    void recomputesBoundaryRoutesWithoutChangingUnrelatedConnections() throws Exception {
        var fixture = routingFixture();
        var third = routingGroup("third", 3000, 3000);
        var fourth = routingGroup("fourth", 5000, 5000);
        var thirdFigure = routingFigure(third);
        var fourthFigure = routingFigure(fourth);
        var boundary = factory.createDiagramModelConnection();
        boundary.connect(fixture.second(), third);
        var oldBoundary = factory.createDiagramModelBendpoint();
        oldBoundary.setStartX(41);
        boundary.getBendpoints().add(oldBoundary);
        var unrelated = factory.createDiagramModelConnection();
        unrelated.connect(third, fourth);
        var unrelatedPoint = factory.createDiagramModelBendpoint();
        unrelatedPoint.setStartX(57);
        unrelated.getBendpoints().add(unrelatedPoint);

        routingHandler().execute(event(editor));

        assertTrue(errors.isEmpty(), errors.toString());
        assertTrue(stack.canUndo());
        assertFalse(boundary.getBendpoints().contains(oldBoundary));
        assertSame(unrelatedPoint, unrelated.getBendpoints().get(0));
        assertEquals(3000, third.getBounds().getX());
        assertEquals(5000, fourth.getBounds().getX());
        stack.undo();
        assertSame(oldBoundary, boundary.getBendpoints().get(0));
        assertSame(unrelatedPoint, unrelated.getBendpoints().get(0));
        stack.redo();
        assertFalse(boundary.getBendpoints().contains(oldBoundary));
        assertSame(unrelatedPoint, unrelated.getBendpoints().get(0));
        fixture.firstFigure().dispose();
        fixture.secondFigure().dispose();
        thirdFigure.dispose();
        fourthFigure.dispose();
    }

    @Test
    void restoresBoundsAndBendpointsWhenRouteUpdateFails() throws Exception {
        var fixture = routingFixture();
        fixture.connection().eAdapters().add(new AdapterImpl() {
            private boolean failed;

            @Override
            public void notifyChanged(Notification notification) {
                if (!failed && (notification.getEventType() == Notification.REMOVE
                        || notification.getEventType() == Notification.REMOVE_MANY)) {
                    failed = true;
                    throw new IllegalStateException("bendpoint listener failed");
                }
            }
        });

        routingHandler().execute(event(editor));

        assertTrue(errors.get(0).contains("bendpoint listener failed"), errors.toString());
        assertFalse(stack.canUndo());
        assertEquals(10, fixture.first().getBounds().getX());
        assertEquals(400, fixture.second().getBounds().getX());
        assertEquals(300, fixture.second().getBounds().getY());
        assertEquals(1, fixture.connection().getBendpoints().size());
        assertSame(fixture.old(), fixture.connection().getBendpoints().get(0));
        fixture.firstFigure().dispose();
        fixture.secondFigure().dispose();
    }

    @Test
    void restoresLaidOutStateButHostLosesUndoEntryWhenBendpointUndoFails() throws Exception {
        var fixture = routingFixture();
        routingHandler().execute(event(editor));
        assertTrue(errors.isEmpty(), errors.toString());
        int layoutX = fixture.second().getBounds().getX();
        int layoutY = fixture.second().getBounds().getY();
        var route = List.copyOf(fixture.connection().getBendpoints());
        fixture.connection().eAdapters().add(new AdapterImpl() {
            private boolean failed;

            @Override
            public void notifyChanged(Notification notification) {
                if (!failed && (notification.getEventType() == Notification.REMOVE
                        || notification.getEventType() == Notification.REMOVE_MANY)) {
                    failed = true;
                    throw new IllegalStateException("bendpoint undo failed");
                }
            }
        });

        assertThrows(IllegalStateException.class, stack::undo);

        assertEquals(layoutX, fixture.second().getBounds().getX());
        assertEquals(layoutY, fixture.second().getBounds().getY());
        assertEquals(route, fixture.connection().getBendpoints());
        assertFalse(stack.canUndo());
        assertFalse(stack.canRedo());
        fixture.firstFigure().dispose();
        fixture.secondFigure().dispose();
    }

    @Test
    void restoresOriginalStateButHostLosesRedoEntryWhenBendpointRedoFails() throws Exception {
        var fixture = routingFixture();
        routingHandler().execute(event(editor));
        assertTrue(errors.isEmpty(), errors.toString());
        stack.undo();
        fixture.connection().eAdapters().add(new AdapterImpl() {
            private boolean failed;

            @Override
            public void notifyChanged(Notification notification) {
                if (!failed && (notification.getEventType() == Notification.REMOVE
                        || notification.getEventType() == Notification.REMOVE_MANY)) {
                    failed = true;
                    throw new IllegalStateException("bendpoint redo failed");
                }
            }
        });

        assertThrows(IllegalStateException.class, stack::redo);

        assertEquals(400, fixture.second().getBounds().getX());
        assertEquals(300, fixture.second().getBounds().getY());
        assertSame(fixture.old(), fixture.connection().getBendpoints().get(0));
        assertFalse(stack.canUndo());
        assertFalse(stack.canRedo());
        fixture.firstFigure().dispose();
        fixture.secondFigure().dispose();
    }

    @Test
    void rejectsUnsupportedRoutingWithoutChangingTheDiagram() throws Exception {
        var fixture = routingFixture();
        diagram.setConnectionRouterType(IDiagramModel.CONNECTION_ROUTER_MANHATTAN);
        assertRoutingRejected("bendpoint router", fixture);
        diagram.setConnectionRouterType(IDiagramModel.CONNECTION_ROUTER_BENDPOINT);

        fixture.first().setName("label");
        assertRoutingRejected("geometry", fixture);
        fixture.first().setName(null);

        fixture.firstFigure().setVisible(false);
        assertRoutingRejected("geometry", fixture);
        fixture.firstFigure().setVisible(true);

        fixture.second().setBounds(400, 300, 81, 40);
        assertRoutingRejected("even fixed dimensions", fixture);
        fixture.second().setBounds(400, 300, 80, 40);
        fixture.second().setBounds(400, 300, 80, 41);
        assertRoutingRejected("even fixed dimensions", fixture);
        fixture.second().setBounds(400, 300, 80, 40);
        fixture.first().setBounds(10, 10, 81, 40);
        assertRoutingRejected("even fixed dimensions", fixture);
        fixture.first().setBounds(10, 10, 80, 41);
        assertRoutingRejected("even fixed dimensions", fixture);
        fixture.first().setBounds(10, 10, 80, 40);

        fixture.first().setBounds(10, 10, -1, 40);
        fixture.firstFigure().setBounds(new Rectangle(10, 10, 80, 40));
        assertRoutingRejected("fixed-size", fixture);
        fixture.first().setBounds(10, 10, 80, -1);
        fixture.firstFigure().setBounds(new Rectangle(10, 10, 80, 40));
        assertRoutingRejected("fixed-size", fixture);
        fixture.first().setBounds(10, 10, 80, 40);

        fixture.first().getChildren().add(object("child", 0, 0));
        assertRoutingRejected("empty rectangular groups", fixture);
        fixture.first().getChildren().clear();

        var parallel = factory.createDiagramModelConnection();
        parallel.connect(fixture.second(), fixture.first());
        assertRoutingRejected("parallel", fixture);
        parallel.disconnect();

        var loop = factory.createDiagramModelConnection();
        loop.connect(fixture.first(), fixture.first());
        assertRoutingRejected("self-loop", fixture);
        loop.disconnect();

        var attached = factory.createDiagramModelConnection();
        attached.connect(fixture.connection(), fixture.second());
        assertRoutingRejected("connection-attached", fixture);
        attached.disconnect();

        var locked = new LockableConnection();
        locked.connect(fixture.first(), fixture.second());
        assertRoutingRejected("locked", fixture);
        locked.disconnect();
        fixture.firstFigure().dispose();
        fixture.secondFigure().dispose();
    }

    @Test
    void rejectsRoutingForNestedObjectsAndNonGroupShapes() throws Exception {
        var nested = nestedFixture();
        routingHandler().execute(event(editor));
        assertTrue(errors.get(0).contains("flat groups"), errors.toString());
        assertEquals(10, nested.first().getBounds().getX());
        assertEquals(300, nested.second().getBounds().getX());
        assertFalse(stack.canUndo());
        nested.figure().dispose();

        errors.clear();
        diagram.getChildren().clear();
        var first = object("first", 10, 10);
        var second = object("second", 400, 300);
        diagram.getChildren().addAll(List.of(first, second));
        selection = new StructuredSelection(List.of(first, second));
        routingHandler().execute(event(editor));
        assertTrue(errors.get(0).contains("rectangular groups"), errors.toString());
        assertEquals(10, first.getBounds().getX());
        assertEquals(400, second.getBounds().getX());
        assertFalse(stack.canUndo());
    }

    @Test
    void refusesRoutingWhenTheLiveFigureBecomesStaleDuringPlanning() throws Exception {
        var fixture = routingFixture();
        int[] checks = {0};
        registry.put(fixture.first(),
                proxy(GraphicalEditPart.class, (method, arguments) -> switch (method) {
                    case "getFigure" -> fixture.firstFigure();
                    case "getViewer" -> viewer;
                    case "isActive" -> ++checks[0] == 1;
                    default -> null;
                }));

        routingHandler().execute(event(editor));

        assertTrue(errors.get(0).contains("diagram has changed"), errors.toString());
        assertFalse(stack.canUndo());
        assertEquals(400, fixture.second().getBounds().getX());
        assertSame(fixture.old(), fixture.connection().getBendpoints().get(0));
        fixture.firstFigure().dispose();
        fixture.secondFigure().dispose();
    }

    @Test
    void reportsWhenBendpointRollbackAlsoFails() throws Exception {
        var fixture = routingFixture();
        fixture.connection().eAdapters().add(new AdapterImpl() {
            @Override
            public void notifyChanged(Notification notification) {
                if (notification.getEventType() == Notification.REMOVE
                        || notification.getEventType() == Notification.REMOVE_MANY
                        || notification.getEventType() == Notification.ADD
                        || notification.getEventType() == Notification.ADD_MANY) {
                    throw new IllegalStateException("bendpoint listener failed");
                }
            }
        });

        routingHandler().execute(event(editor));

        assertTrue(errors.get(0).contains("Rollback also failed"), errors.toString());
        assertFalse(stack.canUndo());
        assertEquals(400, fixture.second().getBounds().getX());
        fixture.firstFigure().dispose();
        fixture.secondFigure().dispose();
    }

    @Test
    void laysOutSelectedChildrenInsideAnUnlabeledRectangleGroup() throws Exception {
        var group = factory.createDiagramModelGroup();
        group.setId("group");
        group.setBounds(20, 20, 500, 300);
        group.setBorderType(IDiagramModelGroup.BORDER_RECTANGLE);
        group.setLineStyle(IDiagramModelObject.LINE_STYLE_NONE);
        var first = object("first", 10, 10);
        var second = object("second", 300, 200);
        group.getChildren().addAll(List.of(first, second));
        diagram.getChildren().add(group);
        var outside = object("outside", 2000, 2000);
        diagram.getChildren().add(outside);
        var connection = factory.createDiagramModelConnection();
        connection.connect(second, outside);
        var bendpoint = factory.createDiagramModelBendpoint();
        bendpoint.setStartX(33);
        connection.getBendpoints().add(bendpoint);
        var figure = new GroupFigure(group);
        figure.setBounds(new Rectangle(20, 20, 500, 300));
        figure.validate();
        registry.put(group, groupPart(figure));
        selection = new StructuredSelection(List.of(first, second));
        var dialogs = new LayeredLayoutHandler.Dialogs() {
            @Override
            public Settings configure(Shell parent) {
                return new Settings(Algorithm.GRID, Direction.LEFT_TO_RIGHT, 40);
            }

            @Override
            public void showError(Shell parent, String message) {
                errors.add(message);
            }
        };
        new LayeredLayoutHandler(dialogs).execute(event(editor));

        assertTrue(errors.isEmpty(), errors.toString());
        assertTrue(stack.canUndo());
        assertEquals(500, group.getBounds().getWidth());
        assertEquals(300, group.getBounds().getHeight());
        assertTrue(second.getBounds().getX() + 80 <= 500);
        assertTrue(second.getBounds().getY() + 40 <= 300);
        assertEquals(33, bendpoint.getStartX());
        stack.undo();
        assertEquals(300, second.getBounds().getX());
        assertEquals(200, second.getBounds().getY());
        stack.redo();
        assertEquals(33, bendpoint.getStartX());
        assertEquals(2000, outside.getBounds().getX());
        figure.dispose();
    }

    @Test
    void rejectsUnprovenContainerGeometryWithoutChanges() throws Exception {
        List<Consumer<NestedFixture>> invalid = List
                .of(f -> f.group().setBorderType(IDiagramModelGroup.BORDER_TABBED), f -> {
                    f.group().setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
                    f.group().setLineWidth(4);
                    f.figure().refreshVisuals();
                }, f -> f.group().setBounds(null), f -> f.group().getBounds().setWidth(-1),
                        f -> f.group().getBounds().setHeight(-1),
                        f -> f.group().getBounds().setX(Integer.MAX_VALUE),
                        f -> f.group().getBounds().setY(Integer.MAX_VALUE),
                        f -> f.group().setName("label"), f -> {
                            f.group().setName("label");
                            f.figure().refreshVisuals();
                        }, f -> f.group().setImagePath("image"), f -> registry.remove(f.group()),
                        f -> registry.put(f.group(),
                                proxy(GraphicalEditPart.class, (method, args) -> null)),
                        f -> registry.put(f.group(),
                                proxy(GraphicalEditPart.class,
                                        (method, args) -> "isActive".equals(method) ? true : null)),
                        f -> registry.put(f.group(), groupPart(null)),
                        f -> registry.put(f.group(), groupPart(new Figure())),
                        f -> f.figure().setDiagramModelObject(factory.createDiagramModelGroup()),
                        f -> f.figure().setVisible(false), f -> {
                            f.group().setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
                            f.figure().refreshVisuals();
                            f.figure().getLineStyle();
                            f.group().setLineStyle(IDiagramModelObject.LINE_STYLE_NONE);
                        }, f -> ((TextFlow) f.figure().getTextControl()).setText("visible label"),
                        f -> f.figure().setBounds(new Rectangle(21, 20, 500, 300)),
                        f -> f.figure().setBounds(new Rectangle(20, 21, 500, 300)),
                        f -> f.figure().setBounds(new Rectangle(20, 20, 499, 300)),
                        f -> f.figure().setBounds(new Rectangle(20, 20, 500, 299)),
                        f -> f.figure().setBorder(new LineBorder(1)),
                        f -> f.figure().getContentPane().setBounds(new Rectangle(0, 0, 499, 300)),
                        f -> f.figure().getContentPane().setBorder(new LineBorder(1)));
        for (Consumer<NestedFixture> change : invalid) {
            var fixture = nestedFixture();
            change.accept(fixture);
            handler().execute(event(editor));
            assertEquals(1, errors.size());
            assertTrue(errors.get(0).contains("Cannot prove a safe container area"),
                    errors.toString());
            assertFalse(stack.canUndo());
            assertEquals(10, fixture.first().getBounds().getX());
            assertEquals(300, fixture.second().getBounds().getX());
            errors.clear();
            registry.clear();
            diagram.getChildren().clear();
            fixture.figure().dispose();
        }
    }

    @Test
    void keepsNestedSiblingsInsideTheInsetOfAnOutlinedGroup() throws Exception {
        var fixture = nestedFixture();
        fixture.group().setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
        fixture.group().setLineWidth(3);
        fixture.figure().refreshVisuals();

        handler().execute(event(editor));

        assertTrue(errors.isEmpty(), errors.toString());
        assertTrue(stack.canUndo());
        for (var child : List.of(fixture.first(), fixture.second())) {
            assertTrue(child.getBounds().getX() >= 4);
            assertTrue(child.getBounds().getY() >= 4);
            assertTrue(child.getBounds().getX() + 80 <= 496);
            assertTrue(child.getBounds().getY() + 40 <= 296);
        }
        fixture.group().setLineWidth(5);
        assertFalse(stack.canUndo());
        fixture.group().setLineWidth(3);
        stack.undo();
        assertEquals(300, fixture.second().getBounds().getX());
        fixture.figure().dispose();
    }

    @Test
    void rejectsNestedLayoutThatWouldCrossTheOutlineInset() throws Exception {
        var fixture = nestedFixture();
        fixture.group().setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
        fixture.group().setLineWidth(3);
        fixture.figure().refreshVisuals();
        fixture.first().getBounds().setX(3);
        selection = new StructuredSelection(fixture.second());

        handler().execute(event(editor));

        assertEquals(1, errors.size());
        assertTrue(errors.get(0).contains("safe container area"), errors.toString());
        assertFalse(stack.canUndo());
        assertEquals(3, fixture.first().getBounds().getX());
        fixture.figure().dispose();
    }

    @Test
    void acceptsAGroupWithAHostResolvedDefaultLineStyle() throws Exception {
        var fixture = nestedFixture();
        fixture.group().setLineStyle(IDiagramModelObject.LINE_STYLE_DEFAULT);
        fixture.figure().refreshVisuals();

        handler().execute(event(editor));

        assertTrue(errors.isEmpty(), errors.toString());
        assertTrue(stack.canUndo());
        assertEquals(IDiagramModelObject.LINE_STYLE_DEFAULT, fixture.group().getLineStyle());
        stack.undo();
        fixture.figure().dispose();
    }

    @Test
    void groupOutlinesDoNotPaintInsideTheReservedInset() {
        var group = factory.createDiagramModelGroup();
        group.setBounds(10, 10, 100, 80);
        group.setBorderType(IDiagramModelGroup.BORDER_RECTANGLE);
        group.setLineStyle(IDiagramModelObject.LINE_STYLE_NONE);
        var figure = new GroupFigure(group);
        figure.setBounds(new Rectangle(10, 10, 100, 80));
        figure.validate();
        ImageData noOutline = paintGroup(figure);
        for (int style : List.of(IDiagramModelObject.LINE_STYLE_SOLID,
                IDiagramModelObject.LINE_STYLE_DASHED, IDiagramModelObject.LINE_STYLE_DOTTED)) {
            for (int width = 1; width <= 3; width++) {
                group.setLineStyle(style);
                group.setLineWidth(width);
                figure.refreshVisuals();
                ImageData outlined = paintGroup(figure);
                int inset = width + 1;
                boolean outlineVisible = false;
                for (int x = 10; x < 110; x++) {
                    for (int y = 10; y < 90; y++) {
                        outlineVisible |= noOutline.getPixel(x, y) != outlined.getPixel(x, y);
                    }
                }
                assertTrue(outlineVisible, "style=" + style + ", width=" + width);
                for (int x = 10 + inset; x < 110 - inset; x++) {
                    for (int y = 10 + inset; y < 90 - inset; y++) {
                        assertEquals(noOutline.getPixel(x, y), outlined.getPixel(x, y),
                                "style=" + style + ", width=" + width + ", x=" + x + ", y=" + y);
                    }
                }
            }
        }
        figure.dispose();
    }

    private ImageData paintGroup(GroupFigure figure) {
        Image image = new Image(display, 120, 100);
        GC gc = new GC(image);
        SWTGraphics graphics = new SWTGraphics(gc);
        try {
            gc.setBackground(display.getSystemColor(SWT.COLOR_WHITE));
            gc.fillRectangle(0, 0, 120, 100);
            figure.paint(graphics);
            return image.getImageData();
        } finally {
            graphics.dispose();
            gc.dispose();
            image.dispose();
        }
    }

    @Test
    void arrangesVerifiedNestedSiblingsWithEveryAlgorithmAndDirection() throws Exception {
        var fixture = nestedFixture();
        factory.createDiagramModelConnection().connect(fixture.first(), fixture.second());
        fixture.group().setLineWidth(3);
        for (int style : List.of(IDiagramModelObject.LINE_STYLE_NONE,
                IDiagramModelObject.LINE_STYLE_SOLID)) {
            fixture.group().setLineStyle(style);
            fixture.figure().refreshVisuals();
            int inset = style == IDiagramModelObject.LINE_STYLE_NONE ? 0 : 4;
            for (Algorithm algorithm : Algorithm.values()) {
                for (Direction direction : Direction.values()) {
                    var dialogs = new LayeredLayoutHandler.Dialogs() {
                        @Override
                        public Settings configure(Shell parent) {
                            return new Settings(algorithm, direction, 40);
                        }

                        @Override
                        public void showError(Shell parent, String message) {
                            errors.add(message);
                        }
                    };
                    new LayeredLayoutHandler(dialogs).execute(event(editor));
                    assertTrue(errors.isEmpty(), algorithm + " " + direction + ": " + errors);
                    assertTrue(stack.canUndo());
                    for (var child : List.of(fixture.first(), fixture.second())) {
                        assertTrue(child.getBounds().getX() >= inset);
                        assertTrue(child.getBounds().getY() >= inset);
                        assertTrue(child.getBounds().getX() + 80 <= 500 - inset);
                        assertTrue(child.getBounds().getY() + 40 <= 300 - inset);
                    }
                    stack.undo();
                    assertEquals(300, fixture.second().getBounds().getX());
                    assertEquals(200, fixture.second().getBounds().getY());
                }
            }
        }
        fixture.figure().dispose();
    }

    @Test
    void rejectsOutOfBoundsResultsAndStationaryChildren() throws Exception {
        var fixture = nestedFixture();
        fixture.group().setBounds(20, 20, 95, 65);
        fixture.figure().setBounds(new Rectangle(20, 20, 95, 65));
        fixture.figure().validate();
        handler().execute(event(editor));
        assertTrue(errors.get(0).contains("safe container area"), errors.toString());
        assertFalse(stack.canUndo());
        errors.clear();
        fixture.group().setBounds(20, 20, 500, 300);
        fixture.figure().setBounds(new Rectangle(20, 20, 500, 300));
        fixture.figure().validate();
        selection = new StructuredSelection(fixture.first());
        fixture.second().getBounds().setX(450);
        handler().execute(event(editor));
        assertTrue(errors.get(0).contains("stationary object"), errors.toString());
        assertEquals(10, fixture.first().getBounds().getX());
        fixture.figure().dispose();
    }

    @Test
    void refusesUndoAndRedoWhenTheContainerFigureChanges() throws Exception {
        var fixture = nestedFixture();
        handler().execute(event(editor));
        assertTrue(errors.isEmpty(), errors.toString());
        assertTrue(stack.canUndo());
        fixture.figure().setVisible(false);
        assertFalse(stack.canUndo());
        fixture.figure().setVisible(true);
        stack.undo();
        assertEquals(300, fixture.second().getBounds().getX());
        fixture.figure().setVisible(false);
        assertFalse(stack.canRedo());
        fixture.figure().setVisible(true);
        stack.redo();
        assertTrue(stack.canUndo());
        fixture.figure().dispose();
    }

    @Test
    void reportsUnexpectedContainerGeometryFailuresDuringUndoAndRedoChecks() throws Exception {
        var fixture = nestedFixture();
        handler().execute(event(editor));
        assertTrue(errors.isEmpty(), errors.toString());
        int appliedX = fixture.second().getBounds().getX();
        var failure = new IllegalStateException("geometry backend failed");
        var broken = proxy(GraphicalEditPart.class, (method, arguments) -> {
            if ("isActive".equals(method)) {
                throw failure;
            }
            return null;
        });
        registry.put(fixture.group(), broken);
        var undoError = assertThrows(IllegalStateException.class, stack::canUndo);
        assertTrue(undoError.getMessage().contains("group"));
        assertTrue(undoError.getMessage().contains("geometry backend failed"));
        assertSame(failure, undoError.getCause());
        assertEquals(appliedX, fixture.second().getBounds().getX());

        registry.put(fixture.group(), groupPart(fixture.figure()));
        stack.undo();
        registry.put(fixture.group(), broken);
        var redoError = assertThrows(IllegalStateException.class, stack::canRedo);
        assertSame(failure, redoError.getCause());
        assertEquals(300, fixture.second().getBounds().getX());
        fixture.figure().dispose();
    }

    @Test
    void reportsUnexpectedContainerGeometryFailuresDuringApplication() throws Exception {
        var fixture = nestedFixture();
        fixture.first().getBounds().setWidth(-1);
        var childFigure = new Figure();
        childFigure.setBounds(new Rectangle(0, 0, 80, 40));
        var broken = proxy(GraphicalEditPart.class, (method, arguments) -> {
            if ("isActive".equals(method)) {
                throw new IllegalStateException("geometry backend failed");
            }
            return null;
        });
        registry.put(fixture.first(), proxy(GraphicalEditPart.class, (method, arguments) -> {
            if ("getFigure".equals(method)) {
                registry.put(fixture.group(), broken);
                return childFigure;
            }
            return null;
        }));

        handler().execute(event(editor));
        assertTrue(errors.get(0).contains("group"), errors.toString());
        assertTrue(errors.get(0).contains("geometry backend failed"), errors.toString());
        assertEquals(10, fixture.first().getBounds().getX());
        assertEquals(300, fixture.second().getBounds().getX());
        fixture.figure().dispose();
    }

    @Test
    void preservesAutomaticChildSizeAndRefusesRedoAfterFigureSizeChanges() throws Exception {
        var fixture = nestedFixture();
        fixture.first().getBounds().setWidth(-1);
        var childFigure = new Figure();
        childFigure.setBounds(new Rectangle(0, 0, 80, 40));
        registry.put(fixture.first(), proxy(GraphicalEditPart.class,
                (method, arguments) -> "getFigure".equals(method) ? childFigure : null));
        handler().execute(event(editor));
        assertTrue(errors.isEmpty(), errors.toString());
        assertEquals(-1, fixture.first().getBounds().getWidth());
        stack.undo();
        childFigure.setBounds(new Rectangle(0, 0, 100, 40));
        assertFalse(stack.canRedo());
        childFigure.setBounds(new Rectangle(0, 0, 80, 40));
        stack.redo();
        assertEquals(-1, fixture.first().getBounds().getWidth());
        fixture.figure().dispose();
    }

    @Test
    void reportsUnexpectedChildRemeasurementFailuresDuringUndoAndRedoChecks() throws Exception {
        var fixture = nestedFixture();
        fixture.first().getBounds().setWidth(-1);
        var figure = new Figure();
        figure.setBounds(new Rectangle(0, 0, 80, 40));
        var failure = new IllegalStateException("child figure failed");
        boolean[] broken = {false};
        registry.put(fixture.first(), proxy(GraphicalEditPart.class, (method, arguments) -> {
            if ("getFigure".equals(method)) {
                if (broken[0]) {
                    throw failure;
                }
                return figure;
            }
            return null;
        }));
        handler().execute(event(editor));
        assertTrue(errors.isEmpty(), errors.toString());
        int appliedX = fixture.second().getBounds().getX();

        broken[0] = true;
        var undoError = assertThrows(IllegalStateException.class, stack::canUndo);
        assertTrue(undoError.getMessage().contains("first"));
        assertSame(failure, undoError.getCause());
        assertEquals(appliedX, fixture.second().getBounds().getX());
        broken[0] = false;
        stack.undo();
        broken[0] = true;
        var redoError = assertThrows(IllegalStateException.class, stack::canRedo);
        assertSame(failure, redoError.getCause());
        assertEquals(300, fixture.second().getBounds().getX());
        fixture.figure().dispose();
    }

    @Test
    void reportsUnexpectedRemeasurementFailureDuringApplication() throws Exception {
        var first = object("first", 30, 40);
        first.getBounds().setWidth(-1);
        diagram.getChildren().add(first);
        var figure = new Figure();
        figure.setBounds(new Rectangle(0, 0, 80, 40));
        int[] calls = {0};
        registry.put(first, proxy(GraphicalEditPart.class, (method, arguments) -> {
            if ("getFigure".equals(method)) {
                if (++calls[0] > 1) {
                    throw new IllegalStateException("child figure failed");
                }
                return figure;
            }
            return null;
        }));

        handler().execute(event(editor));
        assertTrue(errors.get(0).contains("first"), errors.toString());
        assertTrue(errors.get(0).contains("child figure failed"), errors.toString());
        assertEquals(30, first.getBounds().getX());
        assertFalse(stack.canUndo());
    }

    @Test
    void refusesToApplyWhenTheLiveContainerFigureChangesDuringMeasurement() throws Exception {
        var fixture = nestedFixture();
        fixture.first().getBounds().setWidth(-1);
        var childFigure = new Figure();
        childFigure.setBounds(new Rectangle(0, 0, 80, 40));
        registry.put(fixture.first(), proxy(GraphicalEditPart.class, (method, arguments) -> {
            if ("getFigure".equals(method)) {
                fixture.figure().setVisible(false);
                return childFigure;
            }
            return null;
        }));
        handler().execute(event(editor));
        assertTrue(errors.get(0).contains("diagram has changed"), errors.toString());
        assertFalse(stack.canUndo());
        assertEquals(10, fixture.first().getBounds().getX());
        assertEquals(300, fixture.second().getBounds().getX());
        fixture.figure().dispose();
    }

    @Test
    void restoresAllNestedBoundsIfAHostListenerThrows() throws Exception {
        var fixture = nestedFixture();
        fixture.second().eAdapters().add(new AdapterImpl() {
            private boolean failed;

            @Override
            public void notifyChanged(Notification notification) {
                if (!failed && notification.getEventType() == Notification.SET) {
                    failed = true;
                    throw new IllegalStateException("listener failed");
                }
            }
        });
        handler().execute(event(editor));
        assertTrue(errors.get(0).contains("listener failed"), errors.toString());
        assertFalse(stack.canUndo());
        assertEquals(10, fixture.first().getBounds().getX());
        assertEquals(300, fixture.second().getBounds().getX());
        assertEquals(500, fixture.group().getBounds().getWidth());
        fixture.figure().dispose();
    }

    @Test
    void rejectsLockedContainingGroups() throws Exception {
        var group = new LockableGroup();
        group.setId("group");
        group.setBounds(20, 20, 500, 300);
        var child = object("child", 10, 10);
        group.getChildren().add(child);
        diagram.getChildren().add(group);
        selection = new StructuredSelection(child);
        handler().execute(event(editor));
        assertTrue(errors.get(0).contains("Locked containers"), errors.toString());
        assertFalse(stack.canUndo());
        assertEquals(10, child.getBounds().getX());
    }

    @Test
    void rejectsNegativeResultsAndOverlappingStationaryChildren() throws Exception {
        var fixture = nestedFixture();
        fixture.first().getBounds().setX(-100);
        selection = new StructuredSelection(fixture.first());
        handler().execute(event(editor));
        assertTrue(errors.get(0).contains("safe container area"), errors.toString());
        assertFalse(stack.canUndo());
        errors.clear();
        fixture.first().getBounds().setX(10);
        fixture.second().setBounds(22, 22, 80, 40);
        handler().execute(event(editor));
        assertTrue(errors.get(0).contains("overlap an unselected object"), errors.toString());
        assertEquals(10, fixture.first().getBounds().getX());
        fixture.figure().dispose();
    }

    @Test
    void rejectsOtherNestedParentsAndMixedParentSelections() throws Exception {
        var parent = factory.createDiagramModelArchimateObject();
        parent.setId("parent");
        parent.setBounds(0, 0, 500, 300);
        var child = object("child", 20, 20);
        parent.getChildren().add(child);
        diagram.getChildren().add(parent);
        selection = new StructuredSelection(child);
        handler().execute(event(editor));
        assertTrue(errors.get(0).contains("safe container area"), errors.toString());
        errors.clear();
        diagram.getChildren().clear();
        var fixture = nestedFixture();
        var other = object("other", 1000, 1000);
        diagram.getChildren().add(other);
        selection = new StructuredSelection(List.of(fixture.first(), other));
        handler().execute(event(editor));
        assertTrue(errors.get(0).contains("distinct top-level"), errors.toString());
        assertFalse(stack.canUndo());
        fixture.figure().dispose();
    }

    @Test
    void distinguishesSingleCenterAndDisconnectedClusters() throws Exception {
        var first = object("first", 30, 40);
        var second = object("second", 300, 400);
        diagram.getChildren().addAll(List.of(first, second));
        int[] gaps = new int[2];
        int index = 0;
        for (Algorithm algorithm : new Algorithm[]{Algorithm.STAR, Algorithm.CLUSTERS}) {
            var dialogs = new LayeredLayoutHandler.Dialogs() {
                @Override
                public Settings configure(Shell parent) {
                    return new Settings(algorithm, Direction.LEFT_TO_RIGHT, 40);
                }

                @Override
                public void showError(Shell parent, String message) {
                    errors.add(message);
                }
            };
            new LayeredLayoutHandler(dialogs).execute(event(editor));
            assertTrue(errors.isEmpty(), errors.toString());
            gaps[index++] = second.getBounds().getX() - first.getBounds().getX() - 80;
            stack.undo();
        }
        assertTrue(gaps[0] > 40);
        assertEquals(40, gaps[1]);
    }

    @Test
    void cancellationDoesNotTouchTheDiagram() throws Exception {
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        for (int cancelled : new int[]{-1, 4}) {
            choice = cancelled;
            handler().execute(event(editor));
        }
        assertTrue(errors.isEmpty());
        assertFalse(stack.canUndo());
        assertEquals(30, first.getBounds().getX());
    }

    @Test
    void reportsMissingEditorAndInvalidSelection() throws Exception {
        handler().execute(event(null));
        assertTrue(errors.get(0).contains("Open a diagram"));
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        selection = new StructuredSelection(List.of(first, "invalid"));
        handler().execute(event(editor));
        assertTrue(errors.get(1).contains("Select distinct"));
        assertFalse(stack.canUndo());
        assertEquals(30, first.getBounds().getX());
    }

    @Test
    void laysOutSelectedObjectsWhenConnectionsAreAlsoSelected() throws Exception {
        var first = object("first", 30, 40);
        var second = object("second", 300, 400);
        var stationary = object("stationary", 2000, 2000);
        diagram.getChildren().addAll(List.of(first, second, stationary));
        var connection = factory.createDiagramModelConnection();
        connection.connect(first, second);
        EditPart edgePart = proxy(EditPart.class,
                (method, arguments) -> "getModel".equals(method) ? connection : null);
        selection = new StructuredSelection(List.of(first, second, edgePart));

        handler().execute(event(editor));

        assertTrue(errors.isEmpty(), errors.toString());
        assertTrue(stack.canUndo());
        assertTrue(first.getBounds().getX() + 80 <= second.getBounds().getX());
        assertEquals(2000, stationary.getBounds().getX());
        stack.undo();
        assertEquals(30, first.getBounds().getX());
        assertEquals(300, second.getBounds().getX());
    }

    @Test
    void rejectsConnectionOnlySelectionWithoutFallingBackToDiagram() throws Exception {
        var first = object("first", 30, 40);
        var second = object("second", 300, 400);
        diagram.getChildren().addAll(List.of(first, second));
        var connection = factory.createDiagramModelConnection();
        connection.connect(first, second);
        EditPart edgePart = proxy(EditPart.class,
                (method, arguments) -> "getModel".equals(method) ? connection : null);
        selection = new StructuredSelection(edgePart);

        handler().execute(event(editor));

        assertTrue(errors.get(0).contains("visual instance"));
        assertFalse(stack.canUndo());
        assertEquals(30, first.getBounds().getX());
        assertEquals(300, second.getBounds().getX());
    }

    @Test
    void rejectsForeignAndLockedVisualInstancesEvenWithSelectedConnections() throws Exception {
        var first = object("first", 30, 40);
        var locked = new LockableObject();
        locked.setId("locked");
        locked.setBounds(300, 400, 80, 40);
        diagram.getChildren().addAll(List.of(first, locked));
        var connection = factory.createDiagramModelConnection();
        connection.connect(first, locked);
        selection = new StructuredSelection(List.of(first, locked, connection));
        handler().execute(event(editor));
        assertTrue(errors.get(0).contains("Locked objects"));
        selection = new StructuredSelection(
                List.of(first, object("foreign", 100, 100), connection));
        handler().execute(event(editor));
        assertTrue(errors.get(1).contains("top-level diagram"));
        assertFalse(stack.canUndo());
        assertEquals(30, first.getBounds().getX());
    }

    @Test
    void rejectsInvalidSettingsAtTheHandlerBoundary() {
        assertThrows(IllegalArgumentException.class,
                () -> new Settings(null, Direction.LEFT_TO_RIGHT, 40));
        assertThrows(IllegalArgumentException.class, () -> new Settings(Algorithm.GRID, null, 40));
        for (double spacing : new double[]{0, -1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class,
                    () -> new Settings(Algorithm.GRID, Direction.LEFT_TO_RIGHT, spacing));
        }
    }

    @Test
    void reportsUnavailableEditorSelectionAndCommandStack() throws Exception {
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        active = false;
        handler().execute(event(editor));
        active = true;
        available = false;
        handler().execute(event(editor));
        available = true;
        selection = null;
        handler().execute(event(editor));
        selection = StructuredSelection.EMPTY;
        stackAvailable = false;
        handler().execute(event(editor));
        assertEquals(4, errors.size());
        assertTrue(errors.get(0).contains("no longer active"));
        assertTrue(errors.get(1).contains("no longer active"));
        assertTrue(errors.get(2).contains("selection is unavailable"));
        assertTrue(errors.get(3).contains("editor is unavailable"));
        assertEquals(30, first.getBounds().getX());
    }

    @Test
    void measuresAutomaticSizeThroughTheRealViewerRegistryBoundary() throws Exception {
        var first = object("first", 30, 40);
        first.getBounds().setWidth(-1);
        first.getBounds().setHeight(-1);
        diagram.getChildren().add(first);
        var figure = new Figure();
        figure.setBounds(new Rectangle(0, 0, 120, 55));
        GraphicalEditPart part = proxy(GraphicalEditPart.class,
                (method, arguments) -> "getFigure".equals(method) ? figure : null);
        registry.put(first, part);
        handler().execute(event(editor));
        assertTrue(errors.isEmpty());
        assertTrue(stack.canUndo());
        assertEquals(-1, first.getBounds().getWidth());
        assertEquals(-1, first.getBounds().getHeight());
    }

    @Test
    void reportsUnavailableAutomaticFigure() throws Exception {
        var first = object("first", 30, 40);
        first.getBounds().setWidth(-1);
        diagram.getChildren().add(first);
        handler().execute(event(editor));
        assertTrue(errors.get(0).contains("Cannot measure object"));
        assertFalse(stack.canUndo());
    }

    @Test
    void reportsMissingViewerAndDisposedViewerControl() throws Exception {
        var savedViewer = viewer;
        siteAvailable = false;
        handler().execute(event(editor));
        siteAvailable = true;
        pageAvailable = false;
        handler().execute(event(editor));
        pageAvailable = true;
        viewer = null;
        handler().execute(event(editor));
        viewer = savedViewer;
        control.dispose();
        handler().execute(event(editor));
        assertEquals(4, errors.size());
        assertTrue(errors.get(0).contains("no longer active"));
        assertTrue(errors.get(1).contains("no longer active"));
        assertTrue(errors.get(2).contains("no longer active"));
        assertTrue(errors.get(3).contains("no longer active"));
    }

    @Test
    void measuresEitherAutomaticDimension() throws Exception {
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        var figure = new Figure();
        figure.setBounds(new Rectangle(0, 0, 120, 55));
        registry.put(first, proxy(GraphicalEditPart.class,
                (method, arguments) -> "getFigure".equals(method) ? figure : null));
        first.getBounds().setWidth(-1);
        handler().execute(event(editor));
        assertTrue(stack.canUndo());
        stack.undo();
        first.getBounds().setWidth(80);
        first.getBounds().setHeight(-1);
        handler().execute(event(editor));
        assertTrue(errors.isEmpty());
        assertTrue(stack.canUndo());
        assertEquals(-1, first.getBounds().getHeight());
    }

    @Test
    void reportsChangesDuringFigureMeasurement() throws Exception {
        var first = object("first", 30, 40);
        first.getBounds().setWidth(-1);
        diagram.getChildren().add(first);
        var figure = new Figure();
        figure.setBounds(new Rectangle(0, 0, 120, 55));
        int[] calls = {0};
        registry.put(first, proxy(GraphicalEditPart.class, (method, arguments) -> {
            if ("getFigure".equals(method)) {
                if (++calls[0] == 2) {
                    first.getBounds().setX(99);
                }
                return figure;
            }
            return null;
        }));
        handler().execute(event(editor));
        assertTrue(errors.get(0).contains("diagram has changed"));
        assertEquals(99, first.getBounds().getX());
        assertFalse(stack.canUndo());
    }

    @Test
    void reportsWhenHostRollbackAlsoFails() throws Exception {
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        first.eAdapters().add(new AdapterImpl() {
            @Override
            public void notifyChanged(Notification notification) {
                if (notification.getEventType() == Notification.SET) {
                    throw new IllegalStateException("host listener failed");
                }
            }
        });
        handler().execute(event(editor));
        assertTrue(errors.get(0).contains("Rollback also failed"));
        assertFalse(stack.canUndo());
    }

    @Test
    void realDirectionDialogCanBeCancelled() throws Exception {
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        clickNextDialogButton("Cancel");
        new LayeredLayoutHandler().execute(event(editor));
        assertTrue(dialogClicked);
        assertEquals(30, first.getBounds().getX());
        assertFalse(stack.canUndo());
    }

    @Test
    void realDirectionDialogAppliesTheChosenDirection() throws Exception {
        var first = object("first", 30, 40);
        var second = object("second", 300, 400);
        diagram.getChildren().add(first);
        diagram.getChildren().add(second);
        factory.createDiagramModelConnection().connect(first, second);
        configureNextDialog(Algorithm.LAYERED, Direction.BOTTOM_TO_TOP, "40");
        new LayeredLayoutHandler().execute(event(editor));
        assertTrue(dialogClicked);
        assertTrue(second.getBounds().getY() + 40 <= first.getBounds().getY());
        assertTrue(stack.canUndo());
    }

    @Test
    void realDialogSelectsGridAndSpacing() throws Exception {
        var first = object("first", 30, 40);
        var second = object("second", 300, 400);
        diagram.getChildren().addAll(List.of(first, second));
        configureNextDialog(Algorithm.GRID, Direction.RIGHT_TO_LEFT, "75");

        new LayeredLayoutHandler().execute(event(editor));

        assertTrue(dialogClicked);
        assertEquals(List.of("Layered", "Tree", "Grid", "Star (single center)", "Clusters"),
                visibleAlgorithms);
        assertEquals(List.of("Left to right", "Right to left", "Top to bottom", "Bottom to top"),
                visibleDirections);
        assertEquals("30", initialSpacing);
        assertEquals(75, first.getBounds().getX() - second.getBounds().getX() - 80);
        assertTrue(stack.canUndo());
    }

    @Test
    void realDialogRejectsInvalidSpacingWithoutApplyingAndAcceptsCorrection() throws Exception {
        var first = object("first", 30, 40);
        var second = object("second", 300, 400);
        diagram.getChildren().addAll(List.of(first, second));
        display.timerExec(100, () -> {
            for (Shell candidate : display.getShells()) {
                if (candidate == shell) {
                    continue;
                }
                Text spacing = (Text) findControl(candidate, "layout.spacing");
                Combo algorithm = (Combo) findControl(candidate, "layout.algorithm");
                Combo direction = (Combo) findControl(candidate, "layout.direction");
                if (spacing != null) {
                    boolean rejected = true;
                    for (String invalid : new String[]{"", "NaN", "Infinity", "-1", "0"}) {
                        spacing.setText(invalid);
                        clickButton(candidate, "OK");
                        rejected &= !candidate.isDisposed() && !stack.canUndo();
                    }
                    spacing.setText("45");
                    algorithm.deselectAll();
                    clickButton(candidate, "OK");
                    rejected &= !candidate.isDisposed() && !stack.canUndo();
                    algorithm.select(0);
                    direction.deselectAll();
                    clickButton(candidate, "OK");
                    rejected &= !candidate.isDisposed() && !stack.canUndo();
                    direction.select(0);
                    invalidSpacingRejected = rejected;
                    dialogClicked = clickButton(candidate, "OK");
                    return;
                }
                candidate.close();
            }
        });

        new LayeredLayoutHandler().execute(event(editor));

        assertTrue(invalidSpacingRejected);
        assertTrue(dialogClicked);
        assertTrue(stack.canUndo());
    }

    @Test
    void realErrorDialogIsDisplayedForMissingEditor() throws Exception {
        clickNextDialogButton("OK");
        new LayeredLayoutHandler().execute(event(null));
        assertTrue(dialogClicked);
    }

    private LayeredLayoutHandler handler() {
        return new LayeredLayoutHandler(new LayeredLayoutHandler.Dialogs() {
            @Override
            public Settings configure(Shell parent) {
                return choice < 0 || choice >= Direction.values().length
                        ? null
                        : new Settings(Algorithm.LAYERED, Direction.values()[choice], 30);
            }

            @Override
            public void showError(Shell parent, String message) {
                errors.add(message);
            }
        });
    }

    private ExecutionEvent event(IDiagramModelEditor activeEditor) {
        var context = new EvaluationContext(null, new Object());
        context.addVariable(ISources.ACTIVE_SHELL_NAME, shell);
        if (activeEditor != null) {
            context.addVariable(ISources.ACTIVE_EDITOR_NAME, activeEditor);
        }
        return new ExecutionEvent(null, Map.of(), null, context);
    }

    private com.archimatetool.model.IDiagramModelObject object(String id, int x, int y) {
        var object = factory.createDiagramModelArchimateObject();
        object.setId(id);
        object.setBounds(x, y, 80, 40);
        return object;
    }

    private NestedFixture nestedFixture() {
        var group = factory.createDiagramModelGroup();
        group.setId("group");
        group.setBounds(20, 20, 500, 300);
        group.setBorderType(IDiagramModelGroup.BORDER_RECTANGLE);
        group.setLineStyle(IDiagramModelObject.LINE_STYLE_NONE);
        var first = object("first", 10, 10);
        var second = object("second", 300, 200);
        group.getChildren().addAll(List.of(first, second));
        diagram.getChildren().add(group);
        var figure = new GroupFigure(group);
        figure.setBounds(new Rectangle(20, 20, 500, 300));
        figure.validate();
        registry.put(group, groupPart(figure));
        selection = new StructuredSelection(List.of(first, second));
        return new NestedFixture(group, first, second, figure);
    }

    private record NestedFixture(IDiagramModelGroup group, IDiagramModelObject first,
            IDiagramModelObject second, GroupFigure figure) {
    }

    private RoutingFixture routingFixture() {
        var first = routingGroup("first", 10, 10);
        var second = routingGroup("second", 400, 300);
        var connection = factory.createDiagramModelConnection();
        connection.connect(first, second);
        var old = factory.createDiagramModelBendpoint();
        old.setStartX(999);
        connection.getBendpoints().add(old);
        var firstFigure = routingFigure(first);
        var secondFigure = routingFigure(second);
        selection = new StructuredSelection(List.of(first, second));
        return new RoutingFixture(first, second, connection, old, firstFigure, secondFigure);
    }

    private IDiagramModelGroup routingGroup(String id, int x, int y) {
        var group = factory.createDiagramModelGroup();
        group.setId(id);
        group.setBounds(x, y, 80, 40);
        group.setBorderType(IDiagramModelGroup.BORDER_RECTANGLE);
        group.setLineStyle(IDiagramModelObject.LINE_STYLE_NONE);
        diagram.getChildren().add(group);
        return group;
    }

    private GroupFigure routingFigure(IDiagramModelGroup group) {
        var bounds = group.getBounds();
        var figure = new GroupFigure(group);
        figure.setBounds(
                new Rectangle(bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight()));
        figure.validate();
        syncGroupFigure(group, figure);
        registry.put(group, groupPart(figure));
        return figure;
    }

    private LayeredLayoutHandler routingHandler() {
        return new LayeredLayoutHandler(new LayeredLayoutHandler.Dialogs() {
            @Override
            public Settings configure(Shell parent) {
                return new Settings(Algorithm.GRID, Direction.LEFT_TO_RIGHT, 40, Routing.RECOMPUTE);
            }

            @Override
            public void showError(Shell parent, String message) {
                errors.add(message);
            }
        });
    }

    private void assertRoutingRejected(String message, RoutingFixture fixture) throws Exception {
        errors.clear();
        routingHandler().execute(event(editor));
        assertEquals(1, errors.size(), errors.toString());
        assertTrue(errors.get(0).contains(message), errors.toString());
        assertFalse(stack.canUndo());
        assertEquals(10, fixture.first().getBounds().getX());
        assertEquals(400, fixture.second().getBounds().getX());
        assertSame(fixture.old(), fixture.connection().getBendpoints().get(0));
    }

    private record RoutingFixture(IDiagramModelGroup first, IDiagramModelGroup second,
            IDiagramModelConnection connection, IDiagramModelBendpoint old, GroupFigure firstFigure,
            GroupFigure secondFigure) {
    }

    private void syncGroupFigure(IDiagramModelGroup group, GroupFigure figure) {
        group.eAdapters().add(new AdapterImpl() {
            @Override
            public void notifyChanged(Notification notification) {
                var bounds = group.getBounds();
                figure.setBounds(new Rectangle(bounds.getX(), bounds.getY(), bounds.getWidth(),
                        bounds.getHeight()));
                figure.validate();
            }
        });
    }

    private GraphicalEditPart groupPart(Figure figure) {
        return proxy(GraphicalEditPart.class, (method, arguments) -> switch (method) {
            case "getFigure" -> figure;
            case "getViewer" -> viewer;
            case "isActive" -> true;
            default -> null;
        });
    }

    private void clickNextDialogButton(String text) {
        display.timerExec(100, () -> {
            for (Shell candidate : display.getShells()) {
                if (candidate != shell && clickButton(candidate, text)) {
                    dialogClicked = true;
                    return;
                }
            }
            for (Shell candidate : display.getShells()) {
                if (candidate != shell) {
                    candidate.close();
                }
            }
        });
    }

    private void configureNextDialog(Algorithm selectedAlgorithm, Direction selectedDirection,
            String selectedSpacing) {
        display.timerExec(100, () -> {
            for (Shell candidate : display.getShells()) {
                if (candidate == shell) {
                    continue;
                }
                Combo algorithm = (Combo) findControl(candidate, "layout.algorithm");
                Combo direction = (Combo) findControl(candidate, "layout.direction");
                Text spacing = (Text) findControl(candidate, "layout.spacing");
                if (algorithm != null && direction != null && spacing != null) {
                    visibleAlgorithms = List.of(algorithm.getItems());
                    visibleDirections = List.of(direction.getItems());
                    initialSpacing = spacing.getText();
                    algorithm.select(selectedAlgorithm.ordinal());
                    direction.select(selectedDirection.ordinal());
                    spacing.setText(selectedSpacing);
                    dialogClicked = clickButton(candidate, "OK");
                    return;
                }
                candidate.close();
            }
        });
    }

    private Control findControl(Composite parent, String key) {
        for (Control child : parent.getChildren()) {
            if (key.equals(child.getData())) {
                return child;
            }
            if (child instanceof Composite composite) {
                Control found = findControl(composite, key);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private boolean clickButton(Composite parent, String text) {
        for (Control child : parent.getChildren()) {
            if (child instanceof Button button && text.equals(button.getText())) {
                button.notifyListeners(SWT.Selection, new org.eclipse.swt.widgets.Event());
                return true;
            }
            if (child instanceof Composite composite && clickButton(composite, text)) {
                return true;
            }
        }
        return false;
    }

    private static <T> T proxy(Class<T> type, BiFunction<String, Object[], Object> methods) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (instance, method, arguments) -> {
                    if ("equals".equals(method.getName())) {
                        return instance == arguments[0];
                    }
                    if ("hashCode".equals(method.getName())) {
                        return System.identityHashCode(instance);
                    }
                    Object value = methods.apply(method.getName(), arguments);
                    if (value == null && method.getReturnType() == boolean.class) {
                        return false;
                    }
                    return value;
                }));
    }

    private static class LockableObject extends DiagramModelArchimateObject implements ILockable {
        @Override
        public boolean isLocked() {
            return true;
        }

        @Override
        public void setLocked(boolean value) {
            throw new UnsupportedOperationException();
        }
    }

    private static class LockableGroup extends DiagramModelGroup implements ILockable {
        @Override
        public boolean isLocked() {
            return true;
        }

        @Override
        public void setLocked(boolean value) {
            throw new UnsupportedOperationException();
        }

    }

    private static class LockableConnection extends DiagramModelConnection implements ILockable {
        @Override
        public boolean isLocked() {
            return true;
        }

        @Override
        public void setLocked(boolean value) {
            throw new UnsupportedOperationException();
        }
    }
}
