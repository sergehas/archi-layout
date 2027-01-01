package org.archilayout.archi;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.archilayout.core.Direction;
import org.archilayout.core.Graph;
import org.archilayout.core.GridLayout;
import org.archilayout.core.Position;
import org.archilayout.core.StarLayout;
import org.archilayout.elk.ElkLayout;
import org.archilayout.elk.TreeLayout;
import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.draw2d.geometry.Dimension;
import org.eclipse.draw2d.geometry.Rectangle;
import org.eclipse.draw2d.text.TextFlow;
import org.eclipse.gef.EditPart;
import org.eclipse.gef.GraphicalEditPart;
import org.eclipse.gef.GraphicalViewer;
import org.eclipse.gef.commands.CommandStack;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.handlers.HandlerUtil;

import com.archimatetool.editor.diagram.IDiagramModelEditor;
import com.archimatetool.editor.diagram.figures.diagram.GroupFigure;
import com.archimatetool.model.IDiagramModelConnection;
import com.archimatetool.model.IDiagramModelGroup;
import com.archimatetool.model.IDiagramModelObject;

/**
 * Runs a configured layout from the active Archi diagram editor.
 */
public final class LayeredLayoutHandler extends AbstractHandler {
    /**
     * Algorithms available for a flat diagram layout.
     */
    public enum Algorithm {
        /** ELK Layered layout. */
        LAYERED("Layered"),
        /** A directed spanning forest. */
        TREE("Tree"),
        /** A deterministic grid. */
        GRID("Grid"),
        /** A single connectivity-based center. */
        STAR("Star (single center)"),
        /** One center for each weakly connected component. */
        CLUSTERS("Clusters");

        private final String label;

        Algorithm(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** How layout affects connection routes. */
    public enum Routing {
        /** Keep existing bendpoints. */
        PRESERVE,
        /** Recompute supported connections. */
        RECOMPUTE
    }

    /**
     * Validated layout choices.
     *
     * @param algorithm
     *            algorithm to apply
     * @param direction
     *            layout direction
     * @param spacing
     *            finite positive separation in diagram coordinates
     * @param routing
     *            connection-routing policy
     */
    public record Settings(Algorithm algorithm, Direction direction, double spacing,
            Routing routing) {
        /**
         * Preserves existing routes.
         *
         * @param algorithm
         *            algorithm to apply
         * @param direction
         *            layout direction
         * @param spacing
         *            finite positive separation
         */
        public Settings(Algorithm algorithm, Direction direction, double spacing) {
            this(algorithm, direction, spacing, Routing.PRESERVE);
        }

        /** Rejects incomplete choices and invalid spacing. */
        public Settings {
            if (algorithm == null || direction == null || !Double.isFinite(spacing) || spacing <= 0
                    || routing == null) {
                throw new IllegalArgumentException(
                        "Select an algorithm and direction and enter finite positive spacing");
            }
        }
    }

    /**
     * Dialog boundary for configuring a layout and reporting host errors.
     */
    public interface Dialogs {
        /**
         * @param shell
         *            active host shell
         * @return validated settings, or {@code null} on cancellation
         */
        Settings configure(Shell shell);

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
            public Settings configure(Shell shell) {
                var dialog = new SettingsDialog(shell);
                return dialog.open() == Window.OK ? dialog.settings : null;
            }

            @Override
            public void showError(Shell shell, String message) {
                MessageDialog.openError(shell, "Diagram Layout", message);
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
        Settings settings = dialogs.configure(shell);
        if (settings == null) {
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
                Object model = selected instanceof EditPart editPart
                        ? editPart.getModel()
                        : selected;
                if (!(model instanceof IDiagramModelConnection)) {
                    objects.add(model);
                }
            }
            if (!selection.isEmpty() && objects.isEmpty()) {
                throw new IllegalArgumentException("Select at least one visual instance");
            }
            var layout = new LayeredDiagramLayout(object -> measure(viewer, object),
                    (graph, direction) -> compute(graph, direction, settings),
                    settings.algorithm() + " layout", object -> safeArea(viewer, object),
                    settings.routing() == Routing.RECOMPUTE);
            var command = layout.createCommand(editor.getModel(), objects, settings.direction());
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

    private Map<String, Position> compute(Graph graph, Direction direction, Settings settings) {
        return switch (settings.algorithm()) {
            case LAYERED -> new ElkLayout().layout(graph, direction, settings.spacing());
            case TREE -> new TreeLayout().layout(graph, direction, settings.spacing());
            case GRID -> new GridLayout().layout(graph, direction, settings.spacing());
            case STAR -> new StarLayout().layout(graph, direction, settings.spacing());
            case CLUSTERS -> new StarLayout().layoutClusters(graph, direction, settings.spacing());
        };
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

    private Rectangle safeArea(GraphicalViewer viewer, IDiagramModelObject object) {
        // Null means the current geometry is unproven, not that inspection failed.
        // Archi 5.12.1 GroupFigure paints rectangle outlines at its bounds.
        // Keep children away from the widest supported outline and antialiasing.
        Object part = viewer.getEditPartRegistry().get(object);
        if (!(object instanceof IDiagramModelGroup group)
                || group.getBorderType() != IDiagramModelGroup.BORDER_RECTANGLE
                || group.getBounds() == null || group.getBounds().getWidth() <= 0
                || group.getBounds().getHeight() <= 0
                || (long) group.getBounds().getX()
                        + group.getBounds().getWidth() > Integer.MAX_VALUE
                || (long) group.getBounds().getY()
                        + group.getBounds().getHeight() > Integer.MAX_VALUE
                || (group.getName() != null && !group.getName().isEmpty())
                || (group.getImagePath() != null && !group.getImagePath().isEmpty())
                || !(part instanceof GraphicalEditPart graphical) || !graphical.isActive()
                || graphical.getViewer() != viewer || graphical.getFigure() == null
                || graphical.getFigure().getClass() != GroupFigure.class) {
            return null;
        }
        GroupFigure figure = (GroupFigure) graphical.getFigure();
        int width = group.getBounds().getWidth();
        int height = group.getBounds().getHeight();
        Rectangle area = new Rectangle(0, 0, width, height);
        if (figure.getDiagramModelObject() != group || !figure.isVisible()) {
            return null;
        }
        int declaredStyle = group.getLineStyle();
        int style = figure.getLineStyle();
        int lineWidth = group.getLineWidth();
        if ((declaredStyle != IDiagramModelObject.LINE_STYLE_DEFAULT && declaredStyle != style)
                || (style != IDiagramModelObject.LINE_STYLE_NONE
                        && (style < IDiagramModelObject.LINE_STYLE_SOLID
                                || style > IDiagramModelObject.LINE_STYLE_DOTTED || lineWidth < 1
                                || lineWidth > 3))) {
            return null;
        }
        if (figure.hasIconImage() || !(figure.getTextControl() instanceof TextFlow text)
                || !text.getText().isEmpty() || figure.getBounds().x != group.getBounds().getX()
                || figure.getBounds().y != group.getBounds().getY()
                || figure.getBounds().width != width || figure.getBounds().height != height
                || !area.equals(figure.getClientArea())
                || !area.equals(figure.getContentPane().getBounds())
                || !area.equals(figure.getContentPane().getClientArea())) {
            return null;
        }
        int inset = style == IDiagramModelObject.LINE_STYLE_NONE ? 0 : lineWidth + 1;
        return width > 2 * inset && height > 2 * inset
                ? new Rectangle(inset, inset, width - 2 * inset, height - 2 * inset)
                : null;
    }

    private static final class SettingsDialog extends TitleAreaDialog {
        private Combo algorithm;
        private Combo direction;
        private Text spacing;
        private Settings settings;

        private SettingsDialog(Shell shell) {
            super(shell);
        }

        @Override
        protected Control createDialogArea(Composite parent) {
            Composite area = (Composite) super.createDialogArea(parent);
            setTitle("Diagram Layout");
            setMessage("Choose an algorithm, direction, and spacing.");
            Composite fields = new Composite(area, SWT.NONE);
            fields.setLayout(new org.eclipse.swt.layout.GridLayout(2, false));
            fields.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

            new Label(fields, SWT.NONE).setText("Algorithm:");
            algorithm = new Combo(fields, SWT.DROP_DOWN | SWT.READ_ONLY);
            algorithm.setData("layout.algorithm");
            for (Algorithm value : Algorithm.values()) {
                algorithm.add(value.toString());
            }
            algorithm.select(0);

            new Label(fields, SWT.NONE).setText("Direction:");
            direction = new Combo(fields, SWT.DROP_DOWN | SWT.READ_ONLY);
            direction.setData("layout.direction");
            direction.setItems(new String[]{"Left to right", "Right to left", "Top to bottom",
                    "Bottom to top"});
            direction.select(0);

            new Label(fields, SWT.NONE).setText("Spacing:");
            spacing = new Text(fields, SWT.BORDER);
            spacing.setData("layout.spacing");
            spacing.setText("30");
            spacing.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

            return area;
        }

        @Override
        protected void okPressed() {
            try {
                int algorithmIndex = algorithm.getSelectionIndex();
                int directionIndex = direction.getSelectionIndex();
                if (algorithmIndex < 0 || directionIndex < 0) {
                    throw new IllegalArgumentException("Select an algorithm and direction");
                }
                settings = new Settings(Algorithm.values()[algorithmIndex],
                        Direction.values()[directionIndex],
                        Double.parseDouble(spacing.getText().trim()));
                super.okPressed();
            } catch (IllegalArgumentException error) {
                setErrorMessage(
                        "Select an algorithm and direction and enter finite positive spacing.");
            }
        }
    }
}
