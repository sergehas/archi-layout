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
import org.archilayout.core.OrthogonalRouter;
import org.archilayout.core.OrthogonalRouter.Obstacle;
import org.archilayout.core.Position;
import org.archilayout.elk.ElkLayout;
import org.eclipse.draw2d.geometry.Dimension;
import org.eclipse.draw2d.geometry.Rectangle;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.gef.commands.Command;
import org.eclipse.gef.commands.CompoundCommand;

import com.archimatetool.editor.diagram.commands.SetConstraintObjectCommand;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IBounds;
import com.archimatetool.model.IDiagramModel;
import com.archimatetool.model.IDiagramModelBendpoint;
import com.archimatetool.model.IDiagramModelConnection;
import com.archimatetool.model.IDiagramModelContainer;
import com.archimatetool.model.IDiagramModelGroup;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.ILockable;

/**
 * Builds an undoable layout for diagram instances.
 *
 * Nested sibling selections require a host-verified content area. Explicitly
 * selected containers can move with bounded subtrees. The public constructors
 * preserve existing bendpoints; the host adapter can request recomputation for
 * a restricted set of geometries.
 */
public final class LayeredDiagramLayout {
    private final Function<IDiagramModelObject, Dimension> measure;
    private final BiFunction<Graph, Direction, Map<String, Position>> compute;
    private final String commandLabel;
    private final Function<IDiagramModelObject, Rectangle> safeArea;
    private final boolean recomputeRoutes;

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
        this(measure, compute, "Layered layout");
    }

    /**
     * Supplies host measurements, computation, and the editor's undo label.
     *
     * @param measure
     *            supplies diagram-coordinate dimensions for an object
     * @param compute
     *            computes positions for a snapshot and direction
     * @param commandLabel
     *            label shown in the editor's undo history
     */
    public LayeredDiagramLayout(Function<IDiagramModelObject, Dimension> measure,
            BiFunction<Graph, Direction, Map<String, Position>> compute, String commandLabel) {
        this(measure, compute, commandLabel, object -> {
            throw new IllegalArgumentException("Nested objects are not supported by this layout");
        }, false);
    }

    LayeredDiagramLayout(Function<IDiagramModelObject, Dimension> measure,
            BiFunction<Graph, Direction, Map<String, Position>> compute, String commandLabel,
            Function<IDiagramModelObject, Rectangle> safeArea, boolean recomputeRoutes) {
        this.measure = java.util.Objects.requireNonNull(measure);
        this.compute = java.util.Objects.requireNonNull(compute);
        this.commandLabel = java.util.Objects.requireNonNull(commandLabel);
        this.safeArea = java.util.Objects.requireNonNull(safeArea);
        this.recomputeRoutes = recomputeRoutes;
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
        List<?> requested = selection.isEmpty()
                ? List.copyOf(diagram.getChildren())
                : outermostSelection(selection);
        if (requested.isEmpty()) {
            throw new IllegalArgumentException("The diagram has no objects to lay out");
        }
        IDiagramModelContainer siblingContainer = diagram;
        IDiagramModelObject parent = null;
        Rectangle allowed = null;
        if (requested.get(0) instanceof IDiagramModelObject first
                && first.eContainer() instanceof IDiagramModelObject nestedParent
                && nestedParent instanceof IDiagramModelContainer nestedContainer
                && nestedParent.eContainer() == diagram) {
            if (nestedParent instanceof ILockable locked && locked.isLocked()) {
                throw new IllegalArgumentException("Locked containers cannot be laid out");
            }
            parent = nestedParent;
            siblingContainer = nestedContainer;
            Rectangle area = safeArea.apply(parent);
            if (area == null) {
                throw new IllegalArgumentException("Cannot prove a safe container area");
            }
            allowed = area.getCopy();
        }
        List<IDiagramModelObject> objects = new ArrayList<>();
        Set<IDiagramModelObject> seen = new HashSet<>();
        Set<String> ids = new HashSet<>();
        List<Node> nodes = new ArrayList<>();
        Map<IDiagramModelObject, IDiagramModelObject> represented = new LinkedHashMap<>();
        Map<IDiagramModelObject, Dimension> automaticSizes = new LinkedHashMap<>();
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        for (Object item : requested) {
            if (!(item instanceof IDiagramModelObject object)
                    || object.eContainer() != siblingContainer || !seen.add(object)) {
                throw new IllegalArgumentException(
                        "Select distinct top-level diagram objects or siblings in one supported container");
            }
            if (object instanceof ILockable locked && locked.isLocked()) {
                throw new IllegalArgumentException("Locked objects cannot be laid out");
            }
            IBounds bounds = object.getBounds();
            if (bounds == null) {
                throw new IllegalArgumentException("Object has no bounds: " + object.getId());
            }
            if (bounds.getWidth() == 0 || bounds.getHeight() == 0 || bounds.getWidth() < -1
                    || bounds.getHeight() < -1) {
                throw new IllegalArgumentException("Object has invalid bounds: " + object.getId());
            }
            if (selection.isEmpty() && object instanceof IDiagramModelContainer container
                    && !container.getChildren().isEmpty()) {
                throw new IllegalArgumentException(
                        "Whole-diagram layout of nested objects is not supported");
            }
            Dimension size = measure.apply(object);
            if (size == null) {
                throw new IllegalArgumentException("Cannot measure object: " + object.getId());
            }
            Node node = new Node(object.getId(), size.width, size.height);
            collectSubtree(object, object, represented, automaticSizes, size);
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
        for (IDiagramModelObject object : represented.keySet()) {
            connections.addAll(object.getSourceConnections());
            connections.addAll(object.getTargetConnections());
        }
        for (IDiagramModelConnection connection : connections) {
            IDiagramModelObject source = represented.get(connection.getSource());
            IDiagramModelObject target = represented.get(connection.getTarget());
            if (source != null && target != null && (source != target
                    || (connection.getSource() == source && connection.getTarget() == target))) {
                edges.add(new Edge(source.getId(), target.getId()));
            }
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
        Map<IDiagramModelObject, LayoutRectangle> geometry = new LinkedHashMap<>();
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
            if (allowed != null && !rectangle.within(allowed)) {
                throw new IllegalArgumentException("The layout exceeds the safe container area");
            }
            if (newBounds.stream().anyMatch(rectangle::overlaps)) {
                throw new IllegalArgumentException("The layout would overlap selected objects");
            }
            newBounds.add(rectangle);
            geometry.put(object, rectangle);
        }
        Map<IDiagramModelObject, Dimension> stationarySizes = new LinkedHashMap<>();
        for (IDiagramModelObject stationary : siblingContainer.getChildren()) {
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
            if (allowed != null && !obstacle.within(allowed)) {
                throw new IllegalArgumentException(
                        "A stationary object exceeds the safe container area");
            }
            if (newBounds.stream().anyMatch(rectangle -> rectangle.overlaps(obstacle))) {
                throw new IllegalArgumentException("The layout would overlap an unselected object");
            }
            geometry.put(stationary, obstacle);
        }
        Map<IDiagramModelObject, Rectangle> routeAreas = new LinkedHashMap<>();
        List<RouteChange> routeChanges = recomputeRoutes
                ? planRoutes(diagram, parent, geometry, connections, routeAreas)
                : List.of();
        IDiagramModelObject safeParent = parent;
        Rectangle originalArea = allowed;
        return new Command(commandLabel) {
            private IDiagramModel undoSnapshot;
            private IDiagramModel redoSnapshot;

            @Override
            public boolean canExecute() {
                if (!EcoreUtil.equals(diagram, snapshot)) {
                    return false;
                }
                return sameMeasuredSizes() && sameAutomaticSizes() && sameSafeArea()
                        && sameRouteAreas() && EcoreUtil.equals(diagram, snapshot);
            }

            private boolean sameMeasuredSizes() {
                for (int i = 0; i < objects.size(); i++) {
                    Dimension size = remeasure(objects.get(i));
                    if (size == null || size.width != nodes.get(i).width()
                            || size.height != nodes.get(i).height()) {
                        return false;
                    }
                }
                for (var entry : stationarySizes.entrySet()) {
                    if (!entry.getValue().equals(remeasure(entry.getKey()))) {
                        return false;
                    }
                }
                return true;
            }

            private Dimension remeasure(IDiagramModelObject object) {
                try {
                    return measure.apply(object);
                } catch (RuntimeException error) {
                    throw new IllegalStateException("Cannot remeasure visual instance "
                            + object.getId() + ": " + error.getMessage(), error);
                }
            }

            private boolean sameAutomaticSizes() {
                for (var entry : automaticSizes.entrySet()) {
                    IBounds bounds = entry.getKey().getBounds();
                    if (bounds == null) {
                        return false;
                    }
                    Dimension measured = remeasure(entry.getKey());
                    if (measured == null
                            || !entry.getValue().equals(resolvedSize(bounds, measured))) {
                        return false;
                    }
                }
                return true;
            }

            @Override
            public void execute() {
                if (!canExecute()) {
                    throw new IllegalStateException(
                            "The diagram changed before layout could be applied");
                }
                runAtomically(() -> {
                    apply(layoutBounds);
                    applyRoutes(true);
                    requireStableAutomaticSizes();
                    undoSnapshot = EcoreUtil.copy(diagram);
                });
            }

            @Override
            public boolean canUndo() {
                return undoSnapshot != null && (safeParent == null || sameMeasuredSizes())
                        && sameAutomaticSizes() && sameSafeArea() && sameRouteAreas()
                        && EcoreUtil.equals(diagram, undoSnapshot);
            }

            @Override
            public void undo() {
                if (!canUndo()) {
                    throw new IllegalStateException(
                            "The diagram changed before layout could be undone");
                }
                runAtomically(() -> {
                    apply(originalBounds);
                    applyRoutes(false);
                    requireStableAutomaticSizes();
                    redoSnapshot = EcoreUtil.copy(diagram);
                });
                undoSnapshot = null;
            }

            @Override
            public boolean canRedo() {
                return redoSnapshot != null && (safeParent == null || sameMeasuredSizes())
                        && sameAutomaticSizes() && sameSafeArea() && sameRouteAreas()
                        && EcoreUtil.equals(diagram, redoSnapshot);
            }

            @Override
            public void redo() {
                if (!canRedo()) {
                    throw new IllegalStateException(
                            "The diagram changed before layout could be redone");
                }
                runAtomically(() -> {
                    apply(layoutBounds);
                    applyRoutes(true);
                    requireStableAutomaticSizes();
                    undoSnapshot = EcoreUtil.copy(diagram);
                });
                redoSnapshot = null;
            }

            private void requireStableAutomaticSizes() {
                if (!sameAutomaticSizes()) {
                    throw new IllegalStateException(
                            "An automatically sized object changed during layout");
                }
            }

            private void apply(List<IBounds> bounds) {
                CompoundCommand commands = new CompoundCommand(commandLabel);
                for (int i = 0; i < objects.size(); i++) {
                    commands.add(new SetConstraintObjectCommand(objects.get(i),
                            bounds.get(i).getCopy()));
                }
                if (!commands.canExecute()) {
                    throw new IllegalStateException("The layout bounds cannot be applied");
                }
                commands.execute();
            }

            private boolean sameSafeArea() {
                if (safeParent == null) {
                    return true;
                }
                try {
                    return originalArea.equals(safeArea.apply(safeParent));
                } catch (RuntimeException error) {
                    throw new IllegalStateException("Cannot inspect container " + safeParent.getId()
                            + ": " + error.getMessage(), error);
                }
            }

            private boolean sameRouteAreas() {
                for (var entry : routeAreas.entrySet()) {
                    if (!entry.getValue().equals(safeArea.apply(entry.getKey()))) {
                        return false;
                    }
                }
                return true;
            }

            private void applyRoutes(boolean layout) {
                for (RouteChange change : routeChanges) {
                    var bendpoints = change.connection().getBendpoints();
                    bendpoints.clear();
                    bendpoints.addAll(layout ? change.layout() : change.original());
                }
            }

            private void runAtomically(Runnable operation) {
                List<IBounds> restore = new ArrayList<>();
                for (IDiagramModelObject object : objects) {
                    restore.add(object.getBounds().getCopy());
                }
                Map<IDiagramModelConnection, List<IDiagramModelBendpoint>> restoreRoutes = new LinkedHashMap<>();
                for (RouteChange change : routeChanges) {
                    restoreRoutes.put(change.connection(),
                            List.copyOf(change.connection().getBendpoints()));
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
                    for (var entry : restoreRoutes.entrySet()) {
                        try {
                            entry.getKey().getBendpoints().clear();
                            entry.getKey().getBendpoints().addAll(entry.getValue());
                        } catch (RuntimeException | Error rollbackError) {
                            error.addSuppressed(rollbackError);
                        }
                    }
                    throw error;
                }
            }
        };
    }

    private List<RouteChange> planRoutes(IDiagramModel diagram, IDiagramModelObject parent,
            Map<IDiagramModelObject, LayoutRectangle> geometry,
            Set<IDiagramModelConnection> connections,
            Map<IDiagramModelObject, Rectangle> routeAreas) {
        if (parent != null
                || diagram.getConnectionRouterType() != IDiagramModel.CONNECTION_ROUTER_BENDPOINT) {
            throw new IllegalArgumentException(
                    "Route recomputation requires flat groups and the bendpoint router");
        }
        for (var entry : geometry.entrySet()) {
            IDiagramModelObject object = entry.getKey();
            if (!(object instanceof IDiagramModelGroup group) || !group.getChildren().isEmpty()
                    || object.getBounds().getWidth() <= 0 || object.getBounds().getHeight() <= 0) {
                throw new IllegalArgumentException(
                        "Route recomputation supports only fixed-size empty rectangular groups");
            }
            Rectangle area = safeArea.apply(object);
            if (area == null) {
                throw new IllegalArgumentException(
                        "Cannot prove rectangular group geometry for route recomputation");
            }
            routeAreas.put(object, area.getCopy());
        }
        var changes = new ArrayList<RouteChange>();
        var pairs = new HashSet<Set<IDiagramModelObject>>();
        for (IDiagramModelConnection connection : connections) {
            if (!(connection.getSource() instanceof IDiagramModelObject source)
                    || !(connection.getTarget() instanceof IDiagramModelObject target)
                    || source == target || !geometry.containsKey(source)
                    || !geometry.containsKey(target) || !connection.getSourceConnections().isEmpty()
                    || !connection.getTargetConnections().isEmpty()
                    || (connection instanceof ILockable lockable && lockable.isLocked())) {
                throw new IllegalArgumentException(
                        "Cannot recompute locked, self-loop, or connection-attached routes");
            }
            if (!pairs.add(Set.of(source, target))) {
                throw new IllegalArgumentException("Cannot recompute parallel connection routes");
            }
            LayoutRectangle from = geometry.get(source);
            LayoutRectangle to = geometry.get(target);
            if (from.width() % 2 != 0 || from.height() % 2 != 0 || to.width() % 2 != 0
                    || to.height() % 2 != 0) {
                throw new IllegalArgumentException("Route endpoints require even fixed dimensions");
            }
            var obstacles = new ArrayList<Obstacle>();
            for (var entry : geometry.entrySet()) {
                if (entry.getKey() != source && entry.getKey() != target) {
                    obstacles.add(entry.getValue().obstacle());
                }
            }
            var points = new OrthogonalRouter().routeBetween(from.obstacle(), to.obstacle(),
                    obstacles, 10);
            var bendpoints = new ArrayList<IDiagramModelBendpoint>();
            for (int i = 1; i < points.size() - 1; i++) {
                var point = points.get(i);
                var bendpoint = IArchimateFactory.eINSTANCE.createDiagramModelBendpoint();
                bendpoint.setStartX(offset(point.x(), from.x(), from.width()));
                bendpoint.setStartY(offset(point.y(), from.y(), from.height()));
                bendpoint.setEndX(offset(point.x(), to.x(), to.width()));
                bendpoint.setEndY(offset(point.y(), to.y(), to.height()));
                bendpoints.add(bendpoint);
            }
            changes.add(new RouteChange(connection, List.copyOf(connection.getBendpoints()),
                    List.copyOf(bendpoints)));
        }
        return List.copyOf(changes);
    }

    private static int offset(int point, int origin, int size) {
        long offset = (long) point - ((long) origin + size / 2);
        if (offset < Integer.MIN_VALUE || offset > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Bendpoint offset is outside diagram coordinates");
        }
        return (int) offset;
    }

    private static List<IDiagramModelObject> outermostSelection(List<?> selection) {
        Set<IDiagramModelObject> selected = new HashSet<>();
        for (Object item : selection) {
            if (!(item instanceof IDiagramModelObject object) || !selected.add(object)) {
                throw new IllegalArgumentException("Select distinct diagram objects");
            }
        }
        List<IDiagramModelObject> result = new ArrayList<>();
        for (Object item : selection) {
            IDiagramModelObject object = (IDiagramModelObject) item;
            EObject ancestor = object.eContainer();
            while (ancestor instanceof IDiagramModelObject && !selected.contains(ancestor)) {
                ancestor = ancestor.eContainer();
            }
            if (!selected.contains(ancestor)) {
                result.add(object);
            }
        }
        return result;
    }

    private void collectSubtree(IDiagramModelObject object, IDiagramModelObject root,
            Map<IDiagramModelObject, IDiagramModelObject> represented,
            Map<IDiagramModelObject, Dimension> automaticSizes, Dimension measured) {
        represented.put(object, root);
        if (!(object instanceof IDiagramModelContainer container)
                || container.getChildren().isEmpty()) {
            return;
        }
        IBounds parent = object.getBounds();
        Dimension parentSize = resolvedSize(parent, measured);
        if (parent.getWidth() == -1 || parent.getHeight() == -1) {
            automaticSizes.put(object, parentSize);
        }
        for (IDiagramModelObject child : container.getChildren()) {
            IBounds bounds = child.getBounds();
            if (child instanceof ILockable locked && locked.isLocked()) {
                throw new IllegalArgumentException("Locked descendants cannot be moved");
            }
            if (bounds == null || bounds.getX() < 0 || bounds.getY() < 0 || bounds.getWidth() == 0
                    || bounds.getHeight() == 0 || bounds.getWidth() < -1
                    || bounds.getHeight() < -1) {
                throw new IllegalArgumentException(
                        "Selected container has a child with invalid bounds");
            }
            Dimension childSize;
            if (bounds.getWidth() == -1 || bounds.getHeight() == -1) {
                Dimension childMeasurement = measure.apply(child);
                if (childMeasurement == null) {
                    throw new IllegalArgumentException("Cannot measure object: " + child.getId());
                }
                childSize = resolvedSize(bounds, childMeasurement);
                automaticSizes.put(child, childSize);
            } else {
                childSize = new Dimension(bounds.getWidth(), bounds.getHeight());
            }
            if (childSize.width <= 0 || childSize.height <= 0
                    || (long) bounds.getX() + childSize.width > parentSize.width
                    || (long) bounds.getY() + childSize.height > parentSize.height) {
                throw new IllegalArgumentException(
                        "Selected container has a child outside its measured bounds");
            }
            collectSubtree(child, root, represented, automaticSizes, childSize);
        }
    }

    private static Dimension resolvedSize(IBounds bounds, Dimension measured) {
        return new Dimension(bounds.getWidth() == -1 ? measured.width : bounds.getWidth(),
                bounds.getHeight() == -1 ? measured.height : bounds.getHeight());
    }

    private record LayoutRectangle(int x, int y, int width, int height) {
        private Obstacle obstacle() {
            return new Obstacle(x, y, (int) ((long) x + width), (int) ((long) y + height));
        }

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

        private boolean within(Rectangle area) {
            return x >= area.x && y >= area.y && (long) x + width <= (long) area.x + area.width
                    && (long) y + height <= (long) area.y + area.height;
        }

    }

    private record RouteChange(IDiagramModelConnection connection,
            List<IDiagramModelBendpoint> original, List<IDiagramModelBendpoint> layout) {
    }
}
