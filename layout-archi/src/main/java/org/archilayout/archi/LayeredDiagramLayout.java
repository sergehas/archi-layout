package org.archilayout.archi;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;

import org.archilayout.core.Direction;
import org.archilayout.core.Edge;
import org.archilayout.core.Graph;
import org.archilayout.core.Node;
import org.archilayout.core.Position;
import org.archilayout.elk.ElkLayout;
import org.eclipse.draw2d.geometry.Dimension;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.gef.commands.Command;
import org.eclipse.gef.commands.CompoundCommand;

import com.archimatetool.editor.diagram.commands.SetConstraintObjectCommand;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IBounds;
import com.archimatetool.model.IDiagramModel;
import com.archimatetool.model.IDiagramModelConnection;
import com.archimatetool.model.IDiagramModelContainer;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.ILockable;

/**
 * Builds an undoable layered layout for flat diagram instances.
 *
 * Unsupported containment and connection geometry are rejected rather than
 * modified implicitly.
 */
public final class LayeredDiagramLayout {
    private final Function<IDiagramModelObject, Dimension> measure;
    private final BiFunction<Graph, Direction, Map<String, Position>> compute;

    /**
     * Uses stored bounds as the measured size. Objects with automatic sizes require
     * the constructor that supplies a figure measurement.
     */
    public LayeredDiagramLayout() {
        this(object -> new Dimension(object.getBounds().getWidth(),
                object.getBounds().getHeight()));
    }

    /**
     * @param measure
     *            supplies diagram-coordinate dimensions for an object
     */
    public LayeredDiagramLayout(Function<IDiagramModelObject, Dimension> measure) {
        this(measure, new ElkLayout()::layout);
    }

    /**
     * Supplies host measurements and a layout computation. The computation must
     * return one finite position for every graph node.
     *
     * @param measure
     *            supplies diagram-coordinate dimensions for an object
     * @param compute
     *            computes positions for a snapshot and direction
     */
    public LayeredDiagramLayout(Function<IDiagramModelObject, Dimension> measure,
            BiFunction<Graph, Direction, Map<String, Position>> compute) {
        this.measure = java.util.Objects.requireNonNull(measure);
        this.compute = java.util.Objects.requireNonNull(compute);
    }

    /**
     * Creates a command without modifying the diagram.
     *
     * @param diagram
     *            active diagram
     * @param selection
     *            visual instances, or an empty list for the entire diagram
     * @param direction
     *            preferred edge direction
     * @return command which checks that the diagram is unchanged before execution
     * @throws IllegalArgumentException
     *             if the requested layout cannot be safely represented
     */
    public Command createCommand(IDiagramModel diagram, List<?> selection, Direction direction) {
        if (diagram == null || selection == null || direction == null) {
            throw new IllegalArgumentException("A diagram, selection, and direction are required");
        }
        if (diagram instanceof ILockable locked && locked.isLocked()) {
            throw new IllegalArgumentException("The diagram is locked");
        }
        IDiagramModel snapshot = EcoreUtil.copy(diagram);
        List<?> requested = selection.isEmpty() ? List.copyOf(diagram.getChildren()) : selection;
        if (requested.isEmpty()) {
            throw new IllegalArgumentException("The diagram has no objects to lay out");
        }
        List<IDiagramModelObject> objects = new ArrayList<>();
        Set<IDiagramModelObject> seen = new HashSet<>();
        Set<String> ids = new HashSet<>();
        List<Node> nodes = new ArrayList<>();
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        for (Object item : requested) {
            if (!(item instanceof IDiagramModelObject object) || object.eContainer() != diagram
                    || !seen.add(object)) {
                throw new IllegalArgumentException(
                        "Select distinct top-level diagram objects only");
            }
            if (object instanceof ILockable locked && locked.isLocked()) {
                throw new IllegalArgumentException("Locked objects cannot be laid out");
            }
            if (object instanceof IDiagramModelContainer container
                    && !container.getChildren().isEmpty()) {
                throw new IllegalArgumentException(
                        "Nested objects are not supported by this layout");
            }
            IBounds bounds = object.getBounds();
            if (bounds == null) {
                throw new IllegalArgumentException("Object has no bounds: " + object.getId());
            }
            if (bounds.getWidth() == 0 || bounds.getHeight() == 0 || bounds.getWidth() < -1
                    || bounds.getHeight() < -1) {
                throw new IllegalArgumentException("Object has invalid bounds: " + object.getId());
            }
            Dimension size = measure.apply(object);
            if (size == null) {
                throw new IllegalArgumentException("Cannot measure object: " + object.getId());
            }
            Node node = new Node(object.getId(), size.width, size.height);
            if (!ids.add(node.id())) {
                throw new IllegalArgumentException("Duplicate visual instance ID: " + node.id());
            }
            objects.add(object);
            nodes.add(node);
            minX = Math.min(minX, bounds.getX());
            minY = Math.min(minY, bounds.getY());
        }

        List<Edge> edges = new ArrayList<>();
        Set<IDiagramModelConnection> connections = new LinkedHashSet<>();
        for (IDiagramModelObject object : objects) {
            connections.addAll(object.getSourceConnections());
            connections.addAll(object.getTargetConnections());
        }
        for (IDiagramModelConnection connection : connections) {
            if (!seen.contains(connection.getSource()) || !seen.contains(connection.getTarget())) {
                throw new IllegalArgumentException(
                        "Connections crossing the selection are not supported");
            }
            if (!connection.getBendpoints().isEmpty()
                    || (connection instanceof ILockable locked && locked.isLocked())
                    || !connection.getSourceConnections().isEmpty()
                    || !connection.getTargetConnections().isEmpty()) {
                throw new IllegalArgumentException(
                        "Locked, bent, or connected connections are not supported");
            }
            edges.add(new Edge(connection.getSource().getId(), connection.getTarget().getId()));
        }

        Map<String, Position> positions = compute.apply(new Graph(nodes, edges), direction);
        if (positions == null) {
            throw new IllegalArgumentException("Layout returned no result");
        }
        if (positions.size() != objects.size()) {
            throw new IllegalArgumentException("Layout returned an incomplete result");
        }
        List<IBounds> originalBounds = new ArrayList<>();
        List<IBounds> layoutBounds = new ArrayList<>();
        List<LayoutRectangle> newBounds = new ArrayList<>();
        for (int index = 0; index < objects.size(); index++) {
            IDiagramModelObject object = objects.get(index);
            Position position = positions.get(object.getId());
            if (position == null || !Double.isFinite(position.x())
                    || !Double.isFinite(position.y())) {
                throw new IllegalArgumentException(
                        "Layout returned an invalid position: " + object.getId());
            }
            long x = Math.round(position.x() + minX);
            long y = Math.round(position.y() + minY);
            if (x < Integer.MIN_VALUE || x > Integer.MAX_VALUE || y < Integer.MIN_VALUE
                    || y > Integer.MAX_VALUE) {
                throw new IllegalArgumentException(
                        "Layout position is outside diagram coordinates");
            }
            IBounds old = object.getBounds();
            originalBounds.add(old.getCopy());
            IBounds bounds = IArchimateFactory.eINSTANCE.createBounds((int) x, (int) y,
                    old.getWidth(), old.getHeight());
            layoutBounds.add(bounds);
            Node node = nodes.get(index);
            var rectangle = new LayoutRectangle((int) x, (int) y, (int) node.width(),
                    (int) node.height());
            rectangle.validateExtent();
            if (newBounds.stream().anyMatch(rectangle::overlaps)) {
                throw new IllegalArgumentException("The layout would overlap selected objects");
            }
            newBounds.add(rectangle);
        }
        Map<IDiagramModelObject, Dimension> stationarySizes = new LinkedHashMap<>();
        for (IDiagramModelObject stationary : diagram.getChildren()) {
            if (seen.contains(stationary)) {
                continue;
            }
            IBounds bounds = stationary.getBounds();
            Dimension size = bounds == null ? null : measure.apply(stationary);
            if (size == null || size.width <= 0 || size.height <= 0) {
                throw new IllegalArgumentException(
                        "Cannot measure stationary object: " + stationary.getId());
            }
            stationarySizes.put(stationary, size.getCopy());
            var obstacle = new LayoutRectangle(bounds.getX(), bounds.getY(), size.width,
                    size.height);
            obstacle.validateExtent();
            if (newBounds.stream().anyMatch(rectangle -> rectangle.overlaps(obstacle))) {
                throw new IllegalArgumentException("The layout would overlap an unselected object");
            }
        }
        return new Command("Layered layout") {
            private IDiagramModel undoSnapshot;
            private IDiagramModel redoSnapshot;

            @Override
            public boolean canExecute() {
                if (!EcoreUtil.equals(diagram, snapshot)) {
                    return false;
                }
                for (int i = 0; i < objects.size(); i++) {
                    Dimension size = measure.apply(objects.get(i));
                    if (size == null || size.width != nodes.get(i).width()
                            || size.height != nodes.get(i).height()) {
                        return false;
                    }
                }
                for (var entry : stationarySizes.entrySet()) {
                    if (!entry.getValue().equals(measure.apply(entry.getKey()))) {
                        return false;
                    }
                }
                return EcoreUtil.equals(diagram, snapshot);
            }

            @Override
            public void execute() {
                if (!canExecute()) {
                    throw new IllegalStateException(
                            "The diagram changed before layout could be applied");
                }
                runAtomically(() -> {
                    apply(layoutBounds);
                    undoSnapshot = EcoreUtil.copy(diagram);
                });
            }

            @Override
            public boolean canUndo() {
                return undoSnapshot != null && EcoreUtil.equals(diagram, undoSnapshot);
            }

            @Override
            public void undo() {
                if (!canUndo()) {
                    throw new IllegalStateException(
                            "The diagram changed before layout could be undone");
                }
                runAtomically(() -> {
                    apply(originalBounds);
                    redoSnapshot = EcoreUtil.copy(diagram);
                });
                undoSnapshot = null;
            }

            @Override
            public boolean canRedo() {
                return redoSnapshot != null && EcoreUtil.equals(diagram, redoSnapshot);
            }

            @Override
            public void redo() {
                if (!canRedo()) {
                    throw new IllegalStateException(
                            "The diagram changed before layout could be redone");
                }
                runAtomically(() -> {
                    apply(layoutBounds);
                    undoSnapshot = EcoreUtil.copy(diagram);
                });
                redoSnapshot = null;
            }

            private void apply(List<IBounds> bounds) {
                CompoundCommand commands = new CompoundCommand("Layered layout");
                for (int i = 0; i < objects.size(); i++) {
                    commands.add(new SetConstraintObjectCommand(objects.get(i),
                            bounds.get(i).getCopy()));
                }
                if (!commands.canExecute()) {
                    throw new IllegalStateException("The layout bounds cannot be applied");
                }
                commands.execute();
            }

            private void runAtomically(Runnable operation) {
                List<IBounds> restore = new ArrayList<>();
                for (IDiagramModelObject object : objects) {
                    restore.add(object.getBounds().getCopy());
                }
                try {
                    operation.run();
                } catch (RuntimeException | Error error) {
                    for (int i = 0; i < objects.size(); i++) {
                        try {
                            objects.get(i).setBounds(restore.get(i));
                        } catch (RuntimeException | Error rollbackError) {
                            error.addSuppressed(rollbackError);
                        }
                    }
                    throw error;
                }
            }
        };
    }

    private record LayoutRectangle(int x, int y, int width, int height) {
        private void validateExtent() {
            if ((long) x + width > Integer.MAX_VALUE || (long) y + height > Integer.MAX_VALUE) {
                throw new IllegalArgumentException("Object extent is outside diagram coordinates");
            }
        }

        private boolean overlaps(LayoutRectangle other) {
            return (long) x < (long) other.x + other.width && (long) other.x < (long) x + width
                    && (long) y < (long) other.y + other.height
                    && (long) other.y < (long) y + height;
        }
    }
}
