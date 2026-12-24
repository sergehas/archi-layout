package org.archilayout.core;

/**
 * A directed connection between two visual instances.
 *
 * @param source
 *            identifier of the source visual instance
 * @param target
 *            identifier of the target visual instance
 */
public record Edge(String source, String target) {
}
