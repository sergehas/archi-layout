package org.archilayout.core;

/**
 * A visual diagram instance and its dimensions.
 *
 * @param id
 *            stable identifier for this visual instance
 * @param width
 *            node width in diagram coordinates
 * @param height
 *            node height in diagram coordinates
 */
public record Node(String id, double width, double height) {
    /**
     * Rejects dimensions that cannot describe a diagram object.
     */
    public Node {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Node identifier must not be blank");
        }
        if (!Double.isFinite(width) || !Double.isFinite(height) || width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Node dimensions must be finite and positive");
        }
    }
}
