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
     */
    public Map<String, Position> layout(Graph graph, Direction direction) {
        ElkNode root = ElkGraphUtil.createGraph();
        root.setProperty(CoreOptions.ALGORITHM, LayeredOptions.ALGORITHM_ID);
        root.setProperty(CoreOptions.DIRECTION, switch (direction) {
            case LEFT_TO_RIGHT -> org.eclipse.elk.core.options.Direction.RIGHT;
            case RIGHT_TO_LEFT -> org.eclipse.elk.core.options.Direction.LEFT;
            case TOP_TO_BOTTOM -> org.eclipse.elk.core.options.Direction.DOWN;
            case BOTTOM_TO_TOP -> org.eclipse.elk.core.options.Direction.UP;
        });

        Map<String, ElkNode> nodes = new LinkedHashMap<>();
        for (var node : graph.nodes()) {
            if (nodes.containsKey(node.id())) {
                throw new IllegalArgumentException("Duplicate node identifier: " + node.id());
            }
            ElkNode elkNode = ElkGraphUtil.createNode(root);
            elkNode.setDimensions(node.width(), node.height());
            nodes.put(node.id(), elkNode);
        }
        for (var edge : graph.edges()) {
            ElkNode source = nodes.get(edge.source());
            ElkNode target = nodes.get(edge.target());
            if (source == null || target == null) {
                throw new IllegalArgumentException("Edge endpoint is missing: " + edge);
            }
            ElkGraphUtil.createSimpleEdge(source, target);
        }

        new RecursiveGraphLayoutEngine().layout(root, new BasicProgressMonitor());
        Map<String, Position> positions = new LinkedHashMap<>();
        nodes.forEach((id, node) -> positions.put(id, new Position(node.getX(), node.getY())));
        return positions;
    }
}
