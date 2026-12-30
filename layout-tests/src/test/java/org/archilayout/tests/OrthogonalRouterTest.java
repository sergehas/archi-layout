package org.archilayout.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import org.archilayout.core.OrthogonalRouter;
import org.archilayout.core.OrthogonalRouter.Obstacle;
import org.archilayout.core.OrthogonalRouter.Point;
import org.junit.jupiter.api.Test;

class OrthogonalRouterTest {
    @Test
    void routesBetweenRectangularPortsWithClearance() {
        var path = new OrthogonalRouter().routeBetween(new Obstacle(0, 0, 10, 10),
                new Obstacle(40, 0, 50, 10), List.of(), 2);

        assertEquals(
                List.of(new Point(10, 5), new Point(12, 5), new Point(38, 5), new Point(40, 5)),
                path);
    }

    @Test
    void routesBetweenPortsOnAllFourSides() {
        var router = new OrthogonalRouter();
        var source = new Obstacle(0, 0, 10, 10);
        assertEquals(new Point(0, 5), router
                .routeBetween(source, new Obstacle(-40, 0, -30, 10), List.of(), 2).getFirst());
        assertEquals(new Point(10, 5),
                router.routeBetween(source, new Obstacle(40, 0, 50, 10), List.of(), 2).getFirst());
        assertEquals(new Point(5, 0), router
                .routeBetween(source, new Obstacle(0, -40, 10, -30), List.of(), 2).getFirst());
        assertEquals(new Point(5, 10),
                router.routeBetween(source, new Obstacle(0, 40, 10, 50), List.of(), 2).getFirst());
    }

    @Test
    void joinsPortsWhenClearanceBoundariesTouch() {
        assertEquals(List.of(new Point(10, 5), new Point(12, 5), new Point(14, 5)),
                new OrthogonalRouter().routeBetween(new Obstacle(0, 0, 10, 10),
                        new Obstacle(14, 0, 24, 10), List.of(), 2));
    }

    @Test
    void leavesNodeFacesPerpendicularlyAndAvoidsExpandedObstacles() {
        var source = new Obstacle(0, 0, 10, 10);
        var target = new Obstacle(40, 0, 50, 10);
        var obstacle = new Obstacle(20, -5, 30, 15);
        var path = new OrthogonalRouter().routeBetween(source, target, List.of(obstacle), 2);
        var expanded = List.of(new Obstacle(-2, -2, 12, 12), new Obstacle(38, -2, 52, 12),
                new Obstacle(18, -7, 32, 17));
        assertTrue(path.size() >= 4);
        for (int i = 1; i < path.size(); i++) {
            Point from = path.get(i - 1);
            Point to = path.get(i);
            assertTrue(from.x() == to.x() || from.y() == to.y());
            int dx = Integer.compare(to.x(), from.x());
            int dy = Integer.compare(to.y(), from.y());
            Point current = from;
            while (!current.equals(to)) {
                var next = new Point(current.x() + dx, current.y() + dy);
                for (int j = 0; j < expanded.size(); j++) {
                    if ((i == 1 && j == 0) || (i == path.size() - 1 && j == 1)) {
                        continue;
                    }
                    assertTrue(clearStep(current, next, List.of(expanded.get(j))));
                }
                current = next;
            }
        }
        Point start = path.getFirst();
        Point next = path.get(1);
        assertTrue((start.x() == 0 && next.x() == -2 && start.y() == next.y())
                || (start.x() == 10 && next.x() == 12 && start.y() == next.y())
                || (start.y() == 0 && next.y() == -2 && start.x() == next.x())
                || (start.y() == 10 && next.y() == 12 && start.x() == next.x()));
        assertEquals(path,
                new OrthogonalRouter().routeBetween(source, target, List.of(obstacle), 2));
    }

    @Test
    void rejectsUnroutablePortsInvalidInputsAndClearanceOverflow() {
        var router = new OrthogonalRouter();
        var source = new Obstacle(0, 0, 4, 4);
        var target = new Obstacle(40, 0, 44, 4);
        assertThrows(IllegalArgumentException.class,
                () -> router.routeBetween(null, target, List.of(), 1));
        assertThrows(IllegalArgumentException.class,
                () -> router.routeBetween(source, null, List.of(), 1));
        assertThrows(IllegalArgumentException.class,
                () -> router.routeBetween(source, target, null, 1));
        assertThrows(IllegalArgumentException.class,
                () -> router.routeBetween(source, target, List.of(), 0));
        assertThrows(IllegalArgumentException.class,
                () -> router.routeBetween(source, source, List.of(), 1));
        assertThrows(IllegalArgumentException.class,
                () -> router.routeBetween(source, target, Arrays.asList((Obstacle) null), 1));
        assertThrows(IllegalArgumentException.class, () -> router
                .routeBetween(new Obstacle(Integer.MIN_VALUE, 0, 0, 1), target, List.of(), 1));
        var ring = List.of(new Obstacle(-5, -5, 9, -4), new Obstacle(-5, 8, 9, 9),
                new Obstacle(-5, -5, -4, 9), new Obstacle(8, -5, 9, 9));
        assertThrows(IllegalArgumentException.class,
                () -> router.routeBetween(source, target, ring, 1));
    }

    @Test
    void routesAroundAnObstacleWithoutDiagonalSegments() {
        var path = new OrthogonalRouter().route(new Point(0, 0), new Point(20, 0),
                List.of(new Obstacle(8, -3, 12, 3)));

        assertEquals(new Point(0, 0), path.getFirst());
        assertEquals(new Point(20, 0), path.getLast());
        long length = 0;
        for (int i = 1; i < path.size(); i++) {
            Point a = path.get(i - 1);
            Point b = path.get(i);
            assertTrue(a.x() == b.x() || a.y() == b.y());
            if (a.x() == b.x()) {
                assertTrue(a.x() <= 8 || a.x() >= 12 || Math.max(a.y(), b.y()) <= -3
                        || Math.min(a.y(), b.y()) >= 3);
            } else {
                assertTrue(a.y() <= -3 || a.y() >= 3 || Math.max(a.x(), b.x()) <= 8
                        || Math.min(a.x(), b.x()) >= 12);
            }
            length += Math.abs((long) a.x() - b.x()) + Math.abs((long) a.y() - b.y());
        }
        assertEquals(26, length);
        assertEquals(path, new OrthogonalRouter().route(new Point(0, 0), new Point(20, 0),
                List.of(new Obstacle(8, -3, 12, 3))));
    }

    @Test
    void routesDirectlyAndHandlesTheFullIntegerCoordinateRange() {
        var router = new OrthogonalRouter();
        assertEquals(List.of(new Point(-3, 4), new Point(9, 4)),
                router.route(new Point(-3, 4), new Point(9, 4), List.of()));
        assertEquals(List.of(new Point(Integer.MIN_VALUE, 0), new Point(Integer.MAX_VALUE, 0)),
                router.route(new Point(Integer.MIN_VALUE, 0), new Point(Integer.MAX_VALUE, 0),
                        List.of()));
        assertEquals(List.of(new Point(1, 2), new Point(1, -3)),
                router.route(new Point(1, 2), new Point(1, -3), List.of()));
    }

    @Test
    void rejectsInvalidInputsAndEndpointsInsideObstacles() {
        var router = new OrthogonalRouter();
        var start = new Point(0, 0);
        var end = new Point(10, 10);
        assertThrows(IllegalArgumentException.class, () -> router.route(null, end, List.of()));
        assertThrows(IllegalArgumentException.class, () -> router.route(start, null, List.of()));
        assertThrows(IllegalArgumentException.class, () -> router.route(start, end, null));
        assertThrows(IllegalArgumentException.class, () -> router.route(start, start, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> router.route(start, end, Arrays.asList((Obstacle) null)));
        assertThrows(IllegalArgumentException.class, () -> new Obstacle(0, 0, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new Obstacle(0, 1, 1, 0));
        assertThrows(IllegalArgumentException.class,
                () -> router.route(start, end, List.of(new Obstacle(-1, -1, 1, 1))));
        assertThrows(IllegalArgumentException.class,
                () -> router.route(start, end, List.of(new Obstacle(9, 9, 11, 11))));
    }

    @Test
    void rejectsAnEnclosedEndpointAndExcessiveRoutingGrid() {
        var router = new OrthogonalRouter();
        var ring = List.of(new Obstacle(-10, -10, 10, -8), new Obstacle(-10, 8, 10, 10),
                new Obstacle(-10, -10, -8, 10), new Obstacle(8, -10, 10, 10));
        assertThrows(IllegalArgumentException.class,
                () -> router.route(new Point(0, 0), new Point(20, 20), ring));
        var obstacles = new ArrayList<Obstacle>();
        for (int i = 0; i < 256; i++) {
            obstacles.add(new Obstacle(i * 3, i * 3, i * 3 + 1, i * 3 + 1));
        }
        assertThrows(IllegalArgumentException.class,
                () -> router.route(new Point(-2, -2), new Point(800, 800), obstacles));
    }

    @Test
    void agreesWithAnIndependentGridSearchForMultipleObstacles() {
        var random = new Random(39217);
        var router = new OrthogonalRouter();
        for (int sample = 0; sample < 100; sample++) {
            var obstacles = new ArrayList<Obstacle>();
            for (int i = 0; i < 4; i++) {
                int left = random.nextInt(8) - 4;
                int top = random.nextInt(8) - 4;
                obstacles.add(new Obstacle(left, top, left + 1 + random.nextInt(3),
                        top + 1 + random.nextInt(3)));
            }
            var path = router.route(new Point(-6, 0), new Point(7, 0), obstacles);
            long distance = 0;
            for (int i = 1; i < path.size(); i++) {
                Point a = path.get(i - 1);
                Point b = path.get(i);
                assertTrue(a.x() == b.x() || a.y() == b.y());
                int dx = Integer.compare(b.x(), a.x());
                int dy = Integer.compare(b.y(), a.y());
                Point current = a;
                while (!current.equals(b)) {
                    Point next = new Point(current.x() + dx, current.y() + dy);
                    assertTrue(clearStep(current, next, obstacles), "sample=" + sample);
                    current = next;
                    distance++;
                }
            }
            assertEquals(gridDistance(obstacles), distance, "sample=" + sample);
        }
    }

    private static int gridDistance(List<Obstacle> obstacles) {
        int[][] distance = new int[15][15];
        for (int[] row : distance) {
            Arrays.fill(row, -1);
        }
        var queue = new ArrayDeque<Point>();
        queue.add(new Point(-6, 0));
        distance[1][7] = 0;
        int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            Point current = queue.remove();
            if (current.equals(new Point(7, 0))) {
                return distance[current.x() + 7][current.y() + 7];
            }
            for (int[] step : steps) {
                Point next = new Point(current.x() + step[0], current.y() + step[1]);
                if (next.x() < -7 || next.x() > 7 || next.y() < -7 || next.y() > 7
                        || distance[next.x() + 7][next.y() + 7] >= 0
                        || !clearStep(current, next, obstacles)) {
                    continue;
                }
                distance[next.x() + 7][next.y() + 7] = distance[current.x() + 7][current.y() + 7]
                        + 1;
                queue.add(next);
            }
        }
        throw new AssertionError("The test grid has no route");
    }

    private static boolean clearStep(Point a, Point b, List<Obstacle> obstacles) {
        int midpointX = a.x() + b.x();
        int midpointY = a.y() + b.y();
        return obstacles.stream()
                .noneMatch(obstacle -> midpointX > 2 * obstacle.left()
                        && midpointX < 2 * obstacle.right() && midpointY > 2 * obstacle.top()
                        && midpointY < 2 * obstacle.bottom());
    }
}
