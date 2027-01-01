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
 * Side ports are geometric candidates, not verified host connection anchors.
 * This class does not convert paths to host bendpoints.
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
     * Routes between the midpoints of rectangular node sides. Each end leaves its
     * node perpendicularly for at least the requested clearance. Other rectangles
     * are expanded by that clearance.
     *
     * @param source
     *            source rectangle
     * @param target
     *            target rectangle
     * @param obstacles
     *            other rectangles
     * @param clearance
     *            positive distance outside each rectangle
     * @return immutable path from a source boundary to a target boundary
     * @throws IllegalArgumentException
     *             if geometry is invalid, no path exists, or the routing grid is
     *             too large
     */
    public List<Point> routeBetween(Obstacle source, Obstacle target, List<Obstacle> obstacles,
            int clearance) {
        if (source == null || target == null || obstacles == null || clearance <= 0
                || overlaps(source, target)) {
            throw new IllegalArgumentException(
                    "Distinct nonoverlapping nodes and positive clearance are required");
        }
        Obstacle expandedSource = expand(source, clearance);
        Obstacle expandedTarget = expand(target, clearance);
        var expanded = new ArrayList<Obstacle>();
        expanded.add(expandedSource);
        expanded.add(expandedTarget);
        for (Obstacle obstacle : obstacles) {
            if (obstacle == null) {
                throw new IllegalArgumentException("An obstacle is missing");
            }
            expanded.add(expand(obstacle, clearance));
        }
        List<Point> best = null;
        long bestLength = Long.MAX_VALUE;
        List<Port> targetPorts = ports(target, expandedTarget);
        for (Port start : ports(source, expandedSource)) {
            if (!clearStub(start, expanded, 0)) {
                continue;
            }
            for (Port end : targetPorts) {
                if (!clearStub(end, expanded, 1)) {
                    continue;
                }
                List<Point> middle;
                try {
                    middle = start.exit().equals(end.exit())
                            ? List.of(start.exit())
                            : route(start.exit(), end.exit(), expanded);
                } catch (NoRouteException noRoute) {
                    continue;
                }
                var candidate = new ArrayList<Point>();
                candidate.add(start.boundary());
                candidate.addAll(middle);
                candidate.add(end.boundary());
                long length = length(candidate);
                if (length < bestLength) {
                    best = List.copyOf(candidate);
                    bestLength = length;
                }
            }
        }
        if (best == null) {
            throw new IllegalArgumentException("No route connects the rectangular ports");
        }
        return best;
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
        throw new NoRouteException();
    }

    private static boolean overlaps(Obstacle a, Obstacle b) {
        return a.left() < b.right() && b.left() < a.right() && a.top() < b.bottom()
                && b.top() < a.bottom();
    }

    private static Obstacle expand(Obstacle obstacle, int clearance) {
        long left = (long) obstacle.left() - clearance;
        long top = (long) obstacle.top() - clearance;
        long right = (long) obstacle.right() + clearance;
        long bottom = (long) obstacle.bottom() + clearance;
        if (left < Integer.MIN_VALUE || top < Integer.MIN_VALUE || right > Integer.MAX_VALUE
                || bottom > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Obstacle clearance exceeds diagram coordinates");
        }
        return new Obstacle((int) left, (int) top, (int) right, (int) bottom);
    }

    private static List<Port> ports(Obstacle original, Obstacle expanded) {
        int x = (int) ((long) original.left() + ((long) original.right() - original.left()) / 2);
        int y = (int) ((long) original.top() + ((long) original.bottom() - original.top()) / 2);
        return List.of(new Port(new Point(original.left(), y), new Point(expanded.left(), y)),
                new Port(new Point(original.right(), y), new Point(expanded.right(), y)),
                new Port(new Point(x, original.top()), new Point(x, expanded.top())),
                new Port(new Point(x, original.bottom()), new Point(x, expanded.bottom())));
    }

    private static boolean clearStub(Port port, List<Obstacle> obstacles, int own) {
        for (int i = 0; i < obstacles.size(); i++) {
            if (i != own && (inside(port.exit(), obstacles.get(i))
                    || intersectsInterior(port.boundary(), port.exit(), obstacles.get(i)))) {
                return false;
            }
        }
        return true;
    }

    private static long length(List<Point> path) {
        long length = 0;
        for (int i = 1; i < path.size(); i++) {
            Point from = path.get(i - 1);
            Point to = path.get(i);
            length += Math.abs((long) from.x() - to.x()) + Math.abs((long) from.y() - to.y());
        }
        return length;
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

    private record Port(Point boundary, Point exit) {
    }

    private static final class NoRouteException extends IllegalArgumentException {
        private static final long serialVersionUID = 1L;

        private NoRouteException() {
            super("No orthogonal route avoids the obstacles");
        }
    }
}
