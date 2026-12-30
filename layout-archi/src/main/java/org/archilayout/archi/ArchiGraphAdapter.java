package org.archilayout.archi;

import org.archilayout.core.Node;

import com.archimatetool.model.IDiagramModelObject;

/**
 * Converts Archi visual instances into layout inputs.
 */
public final class ArchiGraphAdapter {
    /**
     * Maps a visual instance using its measured dimensions.
     *
     * @param object
     *            diagram instance rather than its semantic element
     * @param width
     *            measured width in diagram coordinates
     * @param height
     *            measured height in diagram coordinates
     * @return the corresponding layout node
     */
    public Node toNode(IDiagramModelObject object, double width, double height) {
        return new Node(object.getId(), width, height);
    }
}
