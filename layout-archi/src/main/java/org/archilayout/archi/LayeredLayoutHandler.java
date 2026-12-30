package org.archilayout.archi;

import java.util.ArrayList;
import java.util.List;

import org.archilayout.core.Direction;
import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.draw2d.geometry.Dimension;
import org.eclipse.gef.EditPart;
import org.eclipse.gef.GraphicalEditPart;
import org.eclipse.gef.GraphicalViewer;
import org.eclipse.gef.commands.CommandStack;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.handlers.HandlerUtil;

import com.archimatetool.editor.diagram.IDiagramModelEditor;
import com.archimatetool.model.IDiagramModelObject;

/**
 * Runs the layered layout from the active Archi diagram editor.
 */
public final class LayeredLayoutHandler extends AbstractHandler {
    /**
     * Dialog boundary for configuring a layout and reporting host errors.
     */
    public interface Dialogs {
        /**
         * @param shell
         *            active host shell
         * @return the selected direction index, or an out-of-range value on
         *         cancellation
         */
        int chooseDirection(Shell shell);

        /**
         * @param shell
         *            active host shell
         * @param message
         *            actionable error text
         */
        void showError(Shell shell, String message);
    }

    private final Dialogs dialogs;

    /**
     * Creates the workbench handler with the standard SWT dialogs.
     */
    public LayeredLayoutHandler() {
        this(new Dialogs() {
            @Override
            public int chooseDirection(Shell shell) {
                return new MessageDialog(shell, "Layered Layout", null,
                        "Choose the direction of the layout.", MessageDialog.QUESTION,
                        new String[]{"Left to right", "Right to left", "Top to bottom",
                                "Bottom to top", "Cancel"},
                        0).open();
            }

            @Override
            public void showError(Shell shell, String message) {
                MessageDialog.openError(shell, "Layered Layout", message);
            }
        });
    }

    /**
     * @param dialogs
     *            host dialog boundary
     */
    public LayeredLayoutHandler(Dialogs dialogs) {
        this.dialogs = java.util.Objects.requireNonNull(dialogs);
    }

    @Override
    public Object execute(ExecutionEvent event) throws ExecutionException {
        var shell = HandlerUtil.getActiveShell(event);
        var part = HandlerUtil.getActiveEditor(event);
        if (!(part instanceof IDiagramModelEditor editor)) {
            dialogs.showError(shell, "Open a diagram editor first.");
            return null;
        }
        int choice = dialogs.chooseDirection(shell);
        if (choice < 0 || choice >= Direction.values().length) {
            return null;
        }
        try {
            GraphicalViewer viewer = editor.getGraphicalViewer();
            var site = editor.getSite();
            if (site == null || site.getPage() == null || site.getPage().getActiveEditor() != editor
                    || viewer == null || viewer.getControl() == null
                    || viewer.getControl().isDisposed()) {
                throw new IllegalStateException("The diagram editor is no longer active");
            }
            if (!(viewer.getSelection() instanceof IStructuredSelection selection)) {
                throw new IllegalStateException("The diagram selection is unavailable");
            }
            List<Object> objects = new ArrayList<>();
            for (Object selected : selection.toList()) {
                objects.add(selected instanceof EditPart editPart ? editPart.getModel() : selected);
            }
            var layout = new LayeredDiagramLayout(object -> measure(viewer, object));
            var command = layout.createCommand(editor.getModel(), objects,
                    Direction.values()[choice]);
            CommandStack stack = editor.getAdapter(CommandStack.class);
            if (stack == null || !command.canExecute()) {
                throw new IllegalStateException(
                        "The editor is unavailable or the diagram has changed");
            }
            stack.execute(command);
        } catch (RuntimeException error) {
            dialogs.showError(shell, "Layout could not be applied: " + error.getMessage()
                    + (error.getSuppressed().length == 0
                            ? ""
                            : "\nRollback also failed; inspect the diagram before continuing."));
        }
        return null;
    }

    private Dimension measure(GraphicalViewer viewer, IDiagramModelObject object) {
        int width = object.getBounds().getWidth();
        int height = object.getBounds().getHeight();
        if (width > 0 && height > 0) {
            return new Dimension(width, height);
        }
        Object part = viewer.getEditPartRegistry().get(object);
        if (!(part instanceof GraphicalEditPart graphical)) {
            throw new IllegalArgumentException("Cannot measure object: " + object.getId());
        }
        Dimension figure = graphical.getFigure().getBounds().getSize();
        return new Dimension(width > 0 ? width : figure.width, height > 0 ? height : figure.height);
    }
}
