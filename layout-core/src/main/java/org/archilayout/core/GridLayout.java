package org.archilayout.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Arranges visual instances in a deterministic grid without changing their
 * dimensions.
 */
public final class GridLayout {
    /**
     * Computes positions in visual-instance identifier order.
     *
     * @param graph
     *            graph containing the visual instances and their connections
     * @param direction
     *            direction in which each row or column is filled
     * @param spacing
     *            positive space between adjacent grid cells
     * @return upper-left positions indexed by visual-instance identifier
     * @throws IllegalArgumentException
     *             if the graph, direction, spacing, or resulting geometry is
     *             invalid
     */
    public Map<String, Position> layout(Graph graph, Direction direction, double spacing) {
        if (graph == null || direction == null) {
            throw new IllegalArgumentException("Graph and direction are required");
        }
        graph.validate();
        if (!Double.isFinite(spacing) || spacing <= 0) {
            throw new IllegalArgumentException("Grid spacing must be finite and positive");
        }

        List<Node> nodes = new ArrayList<>(graph.nodes());
        nodes.sort(Comparator.comparing(Node::id));
        if (nodes.isEmpty()) {
            return Map.of();
        }

        int fill = (int) Math.ceil(Math.sqrt(nodes.size()));
        boolean horizontal = direction == Direction.LEFT_TO_RIGHT
                || direction == Direction.RIGHT_TO_LEFT;
        int other = (nodes.size() - 1) / fill + 1;
        int columns = horizontal ? fill : other;
        int rows = horizontal ? other : fill;
        double[] widths = new double[columns];
        double[] heights = new double[rows];
        for (int i = 0; i < nodes.size(); i++) {
            Node node = nodes.get(i);
            int column = horizontal ? i % fill : i / fill;
            int row = horizontal ? i / fill : i % fill;
            widths[column] = Math.max(widths[column], node.width());
            heights[row] = Math.max(heights[row], node.height());
        }

        double[] left = offsets(widths, spacing);
        double[] top = offsets(heights, spacing);
        double totalWidth = left[columns - 1] + widths[columns - 1];
        double totalHeight = top[rows - 1] + heights[rows - 1];
        if (!Double.isFinite(totalWidth) || !Double.isFinite(totalHeight)) {
            throw new IllegalArgumentException("Grid dimensions exceed finite coordinates");
        }
        Map<String, Position> positions = new LinkedHashMap<>();
        for (int i = 0; i < nodes.size(); i++) {
            Node node = nodes.get(i);
            int column = horizontal ? i % fill : i / fill;
            int row = horizontal ? i / fill : i % fill;
            double x = direction == Direction.RIGHT_TO_LEFT
                    ? totalWidth - left[column] - node.width()
                    : left[column];
            double y = direction == Direction.BOTTOM_TO_TOP
                    ? totalHeight - top[row] - node.height()
                    : top[row];
            positions.put(node.id(), new Position(x, y));
        }
        return positions;
    }

    private static double[] offsets(double[] sizes, double spacing) {
        double[] offsets = new double[sizes.length];
        for (int i = 1; i < sizes.length; i++) {
            offsets[i] = offsets[i - 1] + sizes[i - 1] + spacing;
        }
        return offsets;
    }
}
