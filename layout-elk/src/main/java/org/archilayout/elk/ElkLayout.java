package org.archilayout.elk;

import java.util.LinkedHashMap;
import java.util.Map;

import org.archilayout.core.Direction;
import org.archilayout.core.Graph;
import org.archilayout.core.Position;
import org.eclipse.elk.alg.layered.options.LayeredOptions;
import org.eclipse.elk.core.RecursiveGraphLayoutEngine;
import org.eclipse.elk.core.data.LayoutMetaDataService;
import org.eclipse.elk.core.options.CoreOptions;
import org.eclipse.elk.core.util.BasicProgressMonitor;
import org.eclipse.elk.graph.ElkNode;
import org.eclipse.elk.graph.util.ElkGraphUtil;

/**
 * Computes layered positions using the Eclipse Layout Kernel.
 */
public final class ElkLayout {
    static {
        LayoutMetaDataService.getInstance().registerLayoutMetaDataProviders(new LayeredOptions());
    }

    /**
     * Lays out the supplied visual instances and returns positions by instance
     * identifier.
     *
     * @param graph
     *            graph snapshot to arrange
     * @param direction
     *            preferred direction of its edges
     * @return computed positions keyed by visual instance identifier
     * @throws IllegalArgumentException
     *             if the graph or direction is invalid
     */
    public Map<String, Position> layout(Graph graph, Direction direction) {
        return layout(graph, direction, null);
    }

    /**
     * Lays out the graph with explicit spacing between nodes and layers.
     *
     * @param graph
     *            graph snapshot to arrange
     * @param direction
     *            preferred direction of its edges
     * @param spacing
     *            finite positive spacing in diagram coordinates
     * @return computed positions keyed by visual instance identifier
     * @throws IllegalArgumentException
     *             if the graph, direction, or spacing is invalid
     */
    public Map<String, Position> layout(Graph graph, Direction direction, double spacing) {
        if (!Double.isFinite(spacing) || spacing <= 0) {
            throw new IllegalArgumentException("Layout spacing must be finite and positive");
        }
        return layout(graph, direction, Double.valueOf(spacing));
    }

    private Map<String, Position> layout(Graph graph, Direction direction, Double spacing) {
        if (graph == null || direction == null) {
            throw new IllegalArgumentException("Graph and direction are required");
        }
        graph.validate();
        ElkNode root = ElkGraphUtil.createGraph();
        root.setProperty(CoreOptions.ALGORITHM, LayeredOptions.ALGORITHM_ID);
        root.setProperty(CoreOptions.DIRECTION, switch (direction) {
            case LEFT_TO_RIGHT -> org.eclipse.elk.core.options.Direction.RIGHT;
            case RIGHT_TO_LEFT -> org.eclipse.elk.core.options.Direction.LEFT;
            case TOP_TO_BOTTOM -> org.eclipse.elk.core.options.Direction.DOWN;
            case BOTTOM_TO_TOP -> org.eclipse.elk.core.options.Direction.UP;
        });
        if (spacing != null) {
            root.setProperty(CoreOptions.SPACING_NODE_NODE, spacing);
            root.setProperty(LayeredOptions.SPACING_NODE_NODE_BETWEEN_LAYERS, spacing);
        }

        Map<String, ElkNode> nodes = new LinkedHashMap<>();
        for (var node : graph.nodes()) {
            ElkNode elkNode = ElkGraphUtil.createNode(root);
            elkNode.setDimensions(node.width(), node.height());
            nodes.put(node.id(), elkNode);
        }
        for (var edge : graph.edges()) {
            ElkNode source = nodes.get(edge.source());
            ElkNode target = nodes.get(edge.target());
            ElkGraphUtil.createSimpleEdge(source, target);
        }

        new RecursiveGraphLayoutEngine().layout(root, new BasicProgressMonitor());
        Map<String, Position> positions = new LinkedHashMap<>();
        nodes.forEach((id, node) -> positions.put(id, new Position(node.getX(), node.getY())));
        return positions;
    }
}
