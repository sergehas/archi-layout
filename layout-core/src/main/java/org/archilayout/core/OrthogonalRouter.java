package org.archilayout.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.TreeSet;

/**
 * Computes shortest orthogonal paths around rectangular obstacles. This class
 * does not choose connection anchors or convert paths to host bendpoints.
 */
public final class OrthogonalRouter {
    private static final int MAX_GRID_POINTS = 262_144;

    /**
     * A point in diagram coordinates.
     *
     * @param x
     *            horizontal coordinate
     * @param y
     *            vertical coordinate
     */
    public record Point(int x, int y) {
    }

    /**
     * A rectangle whose interior a path must avoid. A path may touch its boundary;
     * callers must include any required clearance in the rectangle.
     *
     * @param left
     *            left edge
     * @param top
     *            top edge
     * @param right
     *            right edge
     * @param bottom
     *            bottom edge
     */
    public record Obstacle(int left, int top, int right, int bottom) {
        /** Rejects empty or inverted rectangles. */
        public Obstacle {
            if (left >= right || top >= bottom) {
                throw new IllegalArgumentException("Obstacle bounds must have positive area");
            }
        }
    }

    /**
     * Computes a deterministic shortest rectilinear path. Coincident endpoints are
     * rejected because a self-loop requires host-specific anchor geometry.
     *
     * @param start
     *            starting point
     * @param end
     *            ending point
     * @param obstacles
     *            obstacle rectangles, expanded by the caller for clearance
     * @return immutable path including both endpoints, without collinear
     *         intermediate points
     * @throws IllegalArgumentException
     *             if inputs are invalid, no path exists, or the routing grid
     *             exceeds 262144 points
     */
    public List<Point> route(Point start, Point end, List<Obstacle> obstacles) {
        if (start == null || end == null || obstacles == null || start.equals(end)) {
            throw new IllegalArgumentException("Distinct endpoints and obstacles are required");
        }
        var xs = new TreeSet<Integer>();
        var ys = new TreeSet<Integer>();
        xs.add(start.x());
        xs.add(end.x());
        ys.add(start.y());
        ys.add(end.y());
        for (Obstacle obstacle : obstacles) {
            if (obstacle == null) {
                throw new IllegalArgumentException("An obstacle is missing");
            }
            if (inside(start, obstacle) || inside(end, obstacle)) {
                throw new IllegalArgumentException("A route endpoint is inside an obstacle");
            }
            xs.add(obstacle.left());
            xs.add(obstacle.right());
            ys.add(obstacle.top());
            ys.add(obstacle.bottom());
        }
        List<Integer> x = List.copyOf(xs);
        List<Integer> y = List.copyOf(ys);
        if ((long) x.size() * y.size() > MAX_GRID_POINTS) {
            throw new IllegalArgumentException(
                    "Routing grid exceeds " + MAX_GRID_POINTS + " points");
        }
        int width = x.size();
        int count = width * y.size();
        int source = y.indexOf(start.y()) * width + x.indexOf(start.x());
        int target = y.indexOf(end.y()) * width + x.indexOf(end.x());
        long[] distance = new long[count];
        int[] previous = new int[count];
        Arrays.fill(distance, Long.MAX_VALUE);
        Arrays.fill(previous, -1);
        distance[source] = 0;
        var queue = new PriorityQueue<>(
                Comparator.comparingLong(Candidate::distance).thenComparingInt(Candidate::index));
        queue.add(new Candidate(source, 0));
        while (!queue.isEmpty()) {
            Candidate current = queue.remove();
            if (current.distance() != distance[current.index()]) {
                continue;
            }
            if (current.index() == target) {
                return path(previous, target, width, x, y);
            }
            int column = current.index() % width;
            int row = current.index() / width;
            if (column > 0) {
                visit(current, current.index() - 1, width, x, y, obstacles, distance, previous,
                        queue);
            }
            if (column + 1 < width) {
                visit(current, current.index() + 1, width, x, y, obstacles, distance, previous,
                        queue);
            }
            if (row > 0) {
                visit(current, current.index() - width, width, x, y, obstacles, distance, previous,
                        queue);
            }
            if (row + 1 < y.size()) {
                visit(current, current.index() + width, width, x, y, obstacles, distance, previous,
                        queue);
            }
        }
        throw new IllegalArgumentException("No orthogonal route avoids the obstacles");
    }

    private static void visit(Candidate current, int next, int width, List<Integer> x,
            List<Integer> y, List<Obstacle> obstacles, long[] distance, int[] previous,
            PriorityQueue<Candidate> queue) {
        Point from = point(current.index(), width, x, y);
        Point to = point(next, width, x, y);
        for (Obstacle obstacle : obstacles) {
            if (intersectsInterior(from, to, obstacle)) {
                return;
            }
        }
        long length = Math.abs((long) from.x() - to.x()) + Math.abs((long) from.y() - to.y());
        if (current.distance() <= Long.MAX_VALUE - length
                && current.distance() + length < distance[next]) {
            distance[next] = current.distance() + length;
            previous[next] = current.index();
            queue.add(new Candidate(next, distance[next]));
        }
    }

    private static boolean inside(Point point, Obstacle obstacle) {
        return point.x() > obstacle.left() && point.x() < obstacle.right()
                && point.y() > obstacle.top() && point.y() < obstacle.bottom();
    }

    private static boolean intersectsInterior(Point a, Point b, Obstacle obstacle) {
        if (a.x() == b.x()) {
            return a.x() > obstacle.left() && a.x() < obstacle.right()
                    && Math.min(a.y(), b.y()) < obstacle.bottom()
                    && Math.max(a.y(), b.y()) > obstacle.top();
        }
        return a.y() > obstacle.top() && a.y() < obstacle.bottom()
                && Math.min(a.x(), b.x()) < obstacle.right()
                && Math.max(a.x(), b.x()) > obstacle.left();
    }

    private static List<Point> path(int[] previous, int target, int width, List<Integer> x,
            List<Integer> y) {
        var points = new ArrayList<Point>();
        for (int index = target; index >= 0; index = previous[index]) {
            Point next = point(index, width, x, y);
            if (points.size() >= 2) {
                Point last = points.get(points.size() - 1);
                Point before = points.get(points.size() - 2);
                if ((before.x() == last.x() && last.x() == next.x())
                        || (before.y() == last.y() && last.y() == next.y())) {
                    points.remove(points.size() - 1);
                }
            }
            points.add(next);
        }
        Collections.reverse(points);
        return List.copyOf(points);
    }

    private static Point point(int index, int width, List<Integer> x, List<Integer> y) {
        return new Point(x.get(index % width), y.get(index / width));
    }

    private record Candidate(int index, long distance) {
    }
}
