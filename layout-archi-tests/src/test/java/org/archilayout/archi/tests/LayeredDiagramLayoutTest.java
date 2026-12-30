package org.archilayout.archi.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.archilayout.archi.LayeredDiagramLayout;
import org.archilayout.core.Direction;
import org.archilayout.core.Position;
import org.eclipse.draw2d.geometry.Dimension;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.gef.commands.CommandStack;
import org.junit.jupiter.api.Test;

import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.ILockable;
import com.archimatetool.model.impl.ArchimateDiagramModel;
import com.archimatetool.model.impl.DiagramModelArchimateObject;
import com.archimatetool.model.impl.DiagramModelConnection;

class LayeredDiagramLayoutTest {
    private final IArchimateFactory factory = IArchimateFactory.eINSTANCE;

    @Test
    void appliesAndUndoesAllFourDirectionsAsOneCommand() {
        for (Direction direction : Direction.values()) {
            var diagram = factory.createArchimateDiagramModel();
            var first = object("first", 30, 40);
            var second = object("second", 300, 400);
            diagram.getChildren().add(first);
            diagram.getChildren().add(second);
            var connection = factory.createDiagramModelConnection();
            connection.connect(first, second);
            var command = new LayeredDiagramLayout().createCommand(diagram, List.of(), direction);
            var stack = new CommandStack();
            assertTrue(command.canExecute(), direction.toString());
            stack.execute(command);
            int firstX = first.getBounds().getX();
            int firstY = first.getBounds().getY();
            int secondX = second.getBounds().getX();
            int secondY = second.getBounds().getY();
            switch (direction) {
                case LEFT_TO_RIGHT -> assertTrue(firstX + 80 <= secondX);
                case RIGHT_TO_LEFT -> assertTrue(secondX + 80 <= firstX);
                case TOP_TO_BOTTOM -> assertTrue(firstY + 40 <= secondY);
                case BOTTOM_TO_TOP -> assertTrue(secondY + 40 <= firstY);
            }
            stack.undo();
            assertEquals(30, first.getBounds().getX());
            assertEquals(40, first.getBounds().getY());
            assertEquals(300, second.getBounds().getX());
            assertEquals(400, second.getBounds().getY());
            stack.redo();
            assertEquals(firstX, first.getBounds().getX());
            assertEquals(firstY, first.getBounds().getY());
            assertEquals(secondX, second.getBounds().getX());
            assertEquals(secondY, second.getBounds().getY());
        }
    }

    @Test
    void refusesStaleDiagramWithoutChangingBounds() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        var command = new LayeredDiagramLayout().createCommand(diagram, List.of(),
                Direction.LEFT_TO_RIGHT);
        first.getBounds().setX(99);

        assertFalse(command.canExecute());
        assertThrows(IllegalStateException.class, command::execute);
        assertEquals(99, first.getBounds().getX());
    }

    @Test
    void rejectsBoundaryConnectionsAndBendpoints() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", 30, 40);
        var second = object("second", 300, 400);
        diagram.getChildren().add(first);
        diagram.getChildren().add(second);
        var connection = factory.createDiagramModelConnection();
        connection.connect(first, second);
        var layout = new LayeredDiagramLayout();

        assertThrows(IllegalArgumentException.class,
                () -> layout.createCommand(diagram, List.of(first), Direction.LEFT_TO_RIGHT));
        connection.getBendpoints().add(factory.createDiagramModelBendpoint());
        assertThrows(IllegalArgumentException.class,
                () -> layout.createCommand(diagram, List.of(), Direction.LEFT_TO_RIGHT));
        assertEquals(30, first.getBounds().getX());
        assertEquals(300, second.getBounds().getX());
    }

    @Test
    void rejectsNestedObjects() {
        var diagram = factory.createArchimateDiagramModel();
        var parent = factory.createDiagramModelGroup();
        parent.setId("parent");
        parent.setBounds(30, 40, 100, 100);
        parent.getChildren().add(object("child", 5, 5));
        diagram.getChildren().add(parent);
        var layout = new LayeredDiagramLayout();

        assertThrows(IllegalArgumentException.class,
                () -> layout.createCommand(diagram, List.of(), Direction.LEFT_TO_RIGHT));
        assertThrows(IllegalArgumentException.class, () -> layout.createCommand(diagram,
                List.of(parent.getChildren().get(0)), Direction.LEFT_TO_RIGHT));
    }

    @Test
    void preservesUnselectedObjectsAndSharedSemanticElement() {
        var diagram = factory.createArchimateDiagramModel();
        var semantic = factory.createBusinessActor();
        var first = factory.createDiagramModelArchimateObject();
        var second = factory.createDiagramModelArchimateObject();
        first.setId("first");
        first.setBounds(30, 40, 80, 40);
        first.setArchimateElement(semantic);
        second.setId("second");
        second.setBounds(1000, 1000, 80, 40);
        second.setArchimateElement(semantic);
        diagram.getChildren().add(first);
        diagram.getChildren().add(second);
        var command = new LayeredDiagramLayout().createCommand(diagram, List.of(first),
                Direction.LEFT_TO_RIGHT);

        assertTrue(command.canExecute());
        command.execute();
        assertEquals(1000, second.getBounds().getX());
        assertEquals(1000, second.getBounds().getY());
        assertEquals(semantic, first.getArchimateElement());
        assertEquals(semantic, second.getArchimateElement());
    }

    @Test
    void refusesToMoveSelectedObjectsOntoStationaryObjects() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", 30, 40);
        var obstacle = object("obstacle", 42, 52);
        diagram.getChildren().add(first);
        diagram.getChildren().add(obstacle);

        assertThrows(IllegalArgumentException.class, () -> new LayeredDiagramLayout()
                .createCommand(diagram, List.of(first), Direction.LEFT_TO_RIGHT));
        assertEquals(30, first.getBounds().getX());
    }

    @Test
    void acceptsMeasuredAutomaticSizeAndPreservesIt() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", 30, 40);
        first.getBounds().setWidth(-1);
        first.getBounds().setHeight(-1);
        diagram.getChildren().add(first);
        var command = new LayeredDiagramLayout(object -> new Dimension(80, 40))
                .createCommand(diagram, List.of(), Direction.LEFT_TO_RIGHT);

        command.execute();
        assertEquals(-1, first.getBounds().getWidth());
        assertEquals(-1, first.getBounds().getHeight());
        command.undo();
        assertEquals(-1, first.getBounds().getWidth());
    }

    @Test
    void rollsBackWhenAHostModelNotificationFails() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", 30, 40);
        var second = object("second", 300, 400);
        diagram.getChildren().add(first);
        diagram.getChildren().add(second);
        var command = new LayeredDiagramLayout().createCommand(diagram, List.of(),
                Direction.LEFT_TO_RIGHT);
        second.eAdapters().add(new AdapterImpl() {
            private boolean failed;

            @Override
            public void notifyChanged(Notification notification) {
                if (!failed && notification.getEventType() == Notification.SET) {
                    failed = true;
                    throw new IllegalStateException("listener failed");
                }
            }
        });

        assertThrows(IllegalStateException.class, command::execute);
        assertEquals(30, first.getBounds().getX());
        assertEquals(40, first.getBounds().getY());
        assertEquals(300, second.getBounds().getX());
        assertEquals(400, second.getBounds().getY());
    }

    @Test
    void restoresAllAppliedBoundsWhenUndoFails() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", 30, 40);
        var second = object("second", 300, 400);
        diagram.getChildren().add(first);
        diagram.getChildren().add(second);
        var command = new LayeredDiagramLayout().createCommand(diagram, List.of(),
                Direction.LEFT_TO_RIGHT);
        command.execute();
        int firstX = first.getBounds().getX();
        int firstY = first.getBounds().getY();
        int secondX = second.getBounds().getX();
        int secondY = second.getBounds().getY();
        first.eAdapters().add(new AdapterImpl() {
            private boolean failed;

            @Override
            public void notifyChanged(Notification notification) {
                if (!failed && notification.getEventType() == Notification.SET) {
                    failed = true;
                    throw new IllegalStateException("listener failed during undo");
                }
            }
        });

        assertThrows(IllegalStateException.class, command::undo);
        assertEquals(firstX, first.getBounds().getX());
        assertEquals(firstY, first.getBounds().getY());
        assertEquals(secondX, second.getBounds().getX());
        assertEquals(secondY, second.getBounds().getY());
    }

    @Test
    void rejectsChangedFigureSizeBeforeApplying() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        var size = new Dimension(80, 40);
        var command = new LayeredDiagramLayout(object -> size).createCommand(diagram, List.of(),
                Direction.LEFT_TO_RIGHT);
        size.width = 120;
        assertFalse(command.canExecute());
        assertThrows(IllegalStateException.class, command::execute);
        assertEquals(30, first.getBounds().getX());
    }

    @Test
    void refusesUndoAfterAnExternalDiagramChange() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        var stack = new CommandStack();
        stack.execute(new LayeredDiagramLayout().createCommand(diagram, List.of(),
                Direction.LEFT_TO_RIGHT));
        first.getBounds().setX(99);

        assertFalse(stack.canUndo());
        stack.undo();
        assertEquals(99, first.getBounds().getX());
    }

    @Test
    void undoUsesTheOriginalValuesEvenIfDetachedBoundsAreMutated() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        var oldBounds = first.getBounds();
        var stack = new CommandStack();
        stack.execute(new LayeredDiagramLayout().createCommand(diagram, List.of(),
                Direction.LEFT_TO_RIGHT));
        oldBounds.setX(777);

        stack.undo();
        assertEquals(30, first.getBounds().getX());
    }

    @Test
    void redoUsesSavedValuesEvenIfDetachedLayoutBoundsAreMutated() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        var stack = new CommandStack();
        stack.execute(new LayeredDiagramLayout().createCommand(diagram, List.of(),
                Direction.LEFT_TO_RIGHT));
        var layoutBounds = first.getBounds();
        int layoutX = layoutBounds.getX();
        stack.undo();
        layoutBounds.setX(777);

        stack.redo();
        assertEquals(layoutX, first.getBounds().getX());
    }

    @Test
    void rollbackUsesSavedValuesWhenDetachedBoundsAreMutated() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", 30, 40);
        var second = object("second", 300, 400);
        diagram.getChildren().addAll(List.of(first, second));
        var detached = first.getBounds();
        var command = new LayeredDiagramLayout().createCommand(diagram, List.of(),
                Direction.LEFT_TO_RIGHT);
        second.eAdapters().add(new AdapterImpl() {
            private boolean failed;

            @Override
            public void notifyChanged(Notification notification) {
                if (!failed && notification.getEventType() == Notification.SET) {
                    failed = true;
                    detached.setX(777);
                    throw new IllegalStateException("listener failed");
                }
            }
        });

        assertThrows(IllegalStateException.class, command::execute);
        assertEquals(30, first.getBounds().getX());
        assertEquals(300, second.getBounds().getX());
    }

    @Test
    void reportsGefHistoryLossWhenAnUndoListenerThrows() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        var stack = new CommandStack();
        stack.execute(new LayeredDiagramLayout().createCommand(diagram, List.of(),
                Direction.LEFT_TO_RIGHT));
        int appliedX = first.getBounds().getX();
        first.eAdapters().add(new AdapterImpl() {
            private boolean failed;

            @Override
            public void notifyChanged(Notification notification) {
                if (!failed && notification.getEventType() == Notification.SET) {
                    failed = true;
                    throw new IllegalStateException("listener failed");
                }
            }
        });
        assertThrows(IllegalStateException.class, stack::undo);
        assertEquals(appliedX, first.getBounds().getX());
        assertFalse(stack.canUndo());
        assertFalse(stack.canRedo());
    }

    @Test
    void refusesAChangedDiagramAfterRemeasurement() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        int[] calls = {0};
        var layout = new LayeredDiagramLayout(object -> {
            if (++calls[0] == 2) {
                first.getBounds().setX(99);
            }
            return new Dimension(80, 40);
        });
        var command = layout.createCommand(diagram, List.of(), Direction.LEFT_TO_RIGHT);

        assertFalse(command.canExecute());
        assertEquals(99, first.getBounds().getX());
    }

    @Test
    void rejectsChangedStationaryFigureSizeBeforeApplying() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", 30, 40);
        var stationary = object("stationary", 1000, 1000);
        diagram.getChildren().add(first);
        diagram.getChildren().add(stationary);
        var stationarySize = new Dimension(80, 40);
        var layout = new LayeredDiagramLayout(
                object -> object == stationary ? stationarySize : new Dimension(80, 40));
        var command = layout.createCommand(diagram, List.of(first), Direction.LEFT_TO_RIGHT);
        stationarySize.width = 120;
        assertFalse(command.canExecute());
        assertEquals(30, first.getBounds().getX());
    }

    @Test
    void rejectsMixedSelectionsRatherThanLayingOutTheirValidPart() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        assertThrows(IllegalArgumentException.class, () -> new LayeredDiagramLayout()
                .createCommand(diagram, List.of(first, "invalid"), Direction.LEFT_TO_RIGHT));
        assertEquals(30, first.getBounds().getX());
    }

    @Test
    void rejectsEmptyAndDuplicateIdentifiers() {
        var diagram = factory.createArchimateDiagramModel();
        var layout = new LayeredDiagramLayout();
        assertThrows(IllegalArgumentException.class,
                () -> layout.createCommand(diagram, List.of(), Direction.LEFT_TO_RIGHT));
        diagram.getChildren().add(object("same", 30, 40));
        diagram.getChildren().add(object("same", 300, 400));
        assertThrows(IllegalArgumentException.class,
                () -> layout.createCommand(diagram, List.of(), Direction.LEFT_TO_RIGHT));
    }

    @Test
    void rejectsNullInputsAndInvalidSelections() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        var layout = new LayeredDiagramLayout();
        assertThrows(IllegalArgumentException.class,
                () -> layout.createCommand(null, List.of(), Direction.LEFT_TO_RIGHT));
        assertThrows(IllegalArgumentException.class,
                () -> layout.createCommand(diagram, null, Direction.LEFT_TO_RIGHT));
        assertThrows(IllegalArgumentException.class,
                () -> layout.createCommand(diagram, List.of(), null));
        assertThrows(IllegalArgumentException.class, () -> layout.createCommand(diagram,
                List.of(first, first), Direction.LEFT_TO_RIGHT));
        assertThrows(IllegalArgumentException.class, () -> layout.createCommand(diagram,
                List.of(object("other", 0, 0)), Direction.LEFT_TO_RIGHT));
        assertEquals(30, first.getBounds().getX());
    }

    @Test
    void rejectsLockedDiagramObjectsAndConnections() {
        var layout = new LayeredDiagramLayout();
        var lockedDiagram = new LockableDiagram();
        lockedDiagram.locked = true;
        assertThrows(IllegalArgumentException.class,
                () -> layout.createCommand(lockedDiagram, List.of(), Direction.LEFT_TO_RIGHT));
        lockedDiagram.locked = false;
        var first = new LockableObject();
        first.setId("first");
        first.setBounds(30, 40, 80, 40);
        var second = object("second", 300, 400);
        lockedDiagram.getChildren().add(first);
        lockedDiagram.getChildren().add(second);
        first.locked = true;
        assertThrows(IllegalArgumentException.class,
                () -> layout.createCommand(lockedDiagram, List.of(), Direction.LEFT_TO_RIGHT));
        first.locked = false;
        var connection = new LockableConnection();
        connection.connect(first, second);
        connection.locked = true;
        assertThrows(IllegalArgumentException.class,
                () -> layout.createCommand(lockedDiagram, List.of(), Direction.LEFT_TO_RIGHT));
        connection.locked = false;
        assertTrue(layout.createCommand(lockedDiagram, List.of(), Direction.LEFT_TO_RIGHT)
                .canExecute());
    }

    @Test
    void rejectsMissingInvalidAndUnmeasurableBounds() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        var layout = new LayeredDiagramLayout();
        for (int[] size : List.of(new int[]{0, 40}, new int[]{80, 0}, new int[]{-2, 40},
                new int[]{80, -2})) {
            first.getBounds().setSize(size[0], size[1]);
            assertThrows(IllegalArgumentException.class,
                    () -> layout.createCommand(diagram, List.of(), Direction.LEFT_TO_RIGHT));
        }
        first.getBounds().setSize(80, 40);
        assertThrows(IllegalArgumentException.class, () -> new LayeredDiagramLayout(object -> null)
                .createCommand(diagram, List.of(), Direction.LEFT_TO_RIGHT));
        first.setBounds(null);
        assertThrows(IllegalArgumentException.class,
                () -> layout.createCommand(diagram, List.of(), Direction.LEFT_TO_RIGHT));
    }

    @Test
    void rejectsUnmeasurableStationaryObjects() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", 30, 40);
        var stationary = object("stationary", 1000, 1000);
        diagram.getChildren().add(first);
        diagram.getChildren().add(stationary);
        for (Dimension size : List.of(new Dimension(0, 40), new Dimension(80, 0))) {
            var layout = new LayeredDiagramLayout(
                    object -> object == stationary ? size : new Dimension(80, 40));
            assertThrows(IllegalArgumentException.class,
                    () -> layout.createCommand(diagram, List.of(first), Direction.LEFT_TO_RIGHT));
        }
        stationary.setBounds(null);
        assertThrows(IllegalArgumentException.class, () -> new LayeredDiagramLayout()
                .createCommand(diagram, List.of(first), Direction.LEFT_TO_RIGHT));
    }

    @Test
    void rejectsBothBoundaryDirectionsAndConnectionsToConnections() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", 30, 40);
        var second = object("second", 300, 400);
        var third = object("third", 500, 600);
        diagram.getChildren().addAll(List.of(first, second, third));
        var connection = factory.createDiagramModelConnection();
        connection.connect(first, second);
        var layout = new LayeredDiagramLayout();
        assertThrows(IllegalArgumentException.class,
                () -> layout.createCommand(diagram, List.of(second), Direction.LEFT_TO_RIGHT));
        var attached = factory.createDiagramModelConnection();
        attached.connect(connection, third);
        assertThrows(IllegalArgumentException.class,
                () -> layout.createCommand(diagram, List.of(), Direction.LEFT_TO_RIGHT));
        attached.disconnect();
        attached.connect(third, connection);
        assertThrows(IllegalArgumentException.class,
                () -> layout.createCommand(diagram, List.of(), Direction.LEFT_TO_RIGHT));
    }

    @Test
    void rejectsMalformedAlgorithmResultsBeforeWriting() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        var measure = (java.util.function.Function<IDiagramModelObject, Dimension>) object -> new Dimension(
                80, 40);
        List<Map<String, Position>> bad = List.of(Map.of(), Map.of("other", new Position(0, 0)),
                Map.of("first", new Position(Double.NaN, 0)),
                Map.of("first", new Position(0, Double.POSITIVE_INFINITY)));
        for (Map<String, Position> result : bad) {
            var layout = new LayeredDiagramLayout(measure, (graph, direction) -> result);
            assertThrows(IllegalArgumentException.class,
                    () -> layout.createCommand(diagram, List.of(), Direction.LEFT_TO_RIGHT));
        }
        var absent = new LayeredDiagramLayout(measure, (graph, direction) -> null);
        assertThrows(IllegalArgumentException.class,
                () -> absent.createCommand(diagram, List.of(), Direction.LEFT_TO_RIGHT));
        assertEquals(30, first.getBounds().getX());
    }

    @Test
    void rejectsRoundedOverlapsAndCoordinateOverflow() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", 0, 0);
        var second = object("second", 300, 400);
        diagram.getChildren().addAll(List.of(first, second));
        var measure = (java.util.function.Function<IDiagramModelObject, Dimension>) object -> new Dimension(
                80, 40);
        var overlap = new LayeredDiagramLayout(measure, (graph, direction) -> Map.of("first",
                new Position(0, 0), "second", new Position(79.4, 0)));
        assertThrows(IllegalArgumentException.class,
                () -> overlap.createCommand(diagram, List.of(), Direction.LEFT_TO_RIGHT));
        for (Position extreme : List.of(new Position(3e9, 0), new Position(-3e9, 0),
                new Position(0, 3e9), new Position(0, -3e9),
                new Position(Integer.MAX_VALUE - 40d, 0),
                new Position(0, Integer.MAX_VALUE - 20d))) {
            var layout = new LayeredDiagramLayout(measure, (graph, direction) -> Map.of("first",
                    extreme, "second", new Position(300, 400)));
            assertThrows(IllegalArgumentException.class,
                    () -> layout.createCommand(diagram, List.of(), Direction.LEFT_TO_RIGHT));
        }
        assertEquals(0, first.getBounds().getX());
    }

    @Test
    void rejectsStationaryObjectWhoseExtentWouldOverflow() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", Integer.MAX_VALUE - 200, 0);
        var stationary = object("stationary", Integer.MAX_VALUE - 40, 0);
        diagram.getChildren().addAll(List.of(first, stationary));
        var layout = new LayeredDiagramLayout(object -> new Dimension(80, 40),
                (graph, direction) -> Map.of("first", new Position(0, 0)));
        assertThrows(IllegalArgumentException.class,
                () -> layout.createCommand(diagram, List.of(first), Direction.LEFT_TO_RIGHT));
        assertEquals(Integer.MAX_VALUE - 200, first.getBounds().getX());
    }

    @Test
    void refusesStaleRedoAndDirectUndoRedoBeforeExecution() {
        var diagram = factory.createArchimateDiagramModel();
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        var command = new LayeredDiagramLayout().createCommand(diagram, List.of(),
                Direction.LEFT_TO_RIGHT);
        assertFalse(command.canUndo());
        assertFalse(command.canRedo());
        assertThrows(IllegalStateException.class, command::undo);
        assertThrows(IllegalStateException.class, command::redo);
        command.execute();
        command.undo();
        first.getBounds().setX(99);
        assertFalse(command.canRedo());
        assertThrows(IllegalStateException.class, command::redo);
        assertEquals(99, first.getBounds().getX());
    }

    private static class LockableDiagram extends ArchimateDiagramModel implements ILockable {
        private boolean locked;
        @Override
        public boolean isLocked() {
            return locked;
        }
        @Override
        public void setLocked(boolean value) {
            locked = value;
        }
    }

    private static class LockableObject extends DiagramModelArchimateObject implements ILockable {
        private boolean locked;
        @Override
        public boolean isLocked() {
            return locked;
        }
        @Override
        public void setLocked(boolean value) {
            locked = value;
        }
    }

    private static class LockableConnection extends DiagramModelConnection implements ILockable {
        private boolean locked;
        @Override
        public boolean isLocked() {
            return locked;
        }
        @Override
        public void setLocked(boolean value) {
            locked = value;
        }
    }

    private IDiagramModelObject object(String id, int x, int y) {
        var object = factory.createDiagramModelArchimateObject();
        object.setId(id);
        object.setBounds(x, y, 80, 40);
        return object;
    }
}
