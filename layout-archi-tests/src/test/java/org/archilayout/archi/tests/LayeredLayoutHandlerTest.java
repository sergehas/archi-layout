package org.archilayout.archi.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

import org.archilayout.archi.LayeredLayoutHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.expressions.EvaluationContext;
import org.eclipse.draw2d.Figure;
import org.eclipse.draw2d.geometry.Rectangle;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.gef.EditPart;
import org.eclipse.gef.GraphicalEditPart;
import org.eclipse.gef.GraphicalViewer;
import org.eclipse.gef.commands.CommandStack;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IEditorSite;
import org.eclipse.ui.ISources;
import org.eclipse.ui.IWorkbenchPage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.archimatetool.editor.diagram.IDiagramModelEditor;
import com.archimatetool.model.IArchimateFactory;

class LayeredLayoutHandlerTest {
    private Display display;
    private Shell shell;
    private Canvas control;
    private final IArchimateFactory factory = IArchimateFactory.eINSTANCE;
    private final List<String> errors = new ArrayList<>();
    private final Map<Object, Object> registry = new HashMap<>();
    private final CommandStack stack = new CommandStack();
    private int choice;
    private boolean active = true;
    private boolean available = true;
    private boolean stackAvailable = true;
    private boolean siteAvailable = true;
    private boolean pageAvailable = true;
    private boolean dialogClicked;
    private IStructuredSelection selection = StructuredSelection.EMPTY;
    private final com.archimatetool.model.IArchimateDiagramModel diagram = factory
            .createArchimateDiagramModel();
    private IDiagramModelEditor editor;
    private GraphicalViewer viewer;

    @BeforeEach
    void setUp() {
        display = new Display();
        shell = new Shell(display);
        control = new Canvas(shell, SWT.NONE);
        viewer = proxy(GraphicalViewer.class, (method, arguments) -> switch (method) {
            case "getControl" -> available ? control : null;
            case "getSelection" -> selection;
            case "getEditPartRegistry" -> registry;
            default -> null;
        });
        IWorkbenchPage page = proxy(IWorkbenchPage.class,
                (method, arguments) -> "getActiveEditor".equals(method) && active ? editor : null);
        IEditorSite site = proxy(IEditorSite.class,
                (method, arguments) -> "getPage".equals(method) && pageAvailable ? page : null);
        editor = proxy(IDiagramModelEditor.class, (method, arguments) -> switch (method) {
            case "getSite" -> siteAvailable ? site : null;
            case "getModel" -> diagram;
            case "getGraphicalViewer" -> viewer;
            case "getAdapter" -> stackAvailable ? stack : null;
            default -> null;
        });
    }

    @AfterEach
    void tearDown() {
        shell.dispose();
        display.dispose();
    }

    @Test
    void appliesSelectionAndUndoThroughWorkbenchHandler() throws Exception {
        var first = object("first", 30, 40);
        var second = object("second", 1000, 1000);
        diagram.getChildren().add(first);
        diagram.getChildren().add(second);
        EditPart selected = proxy(EditPart.class,
                (method, arguments) -> "getModel".equals(method) ? first : null);
        selection = new StructuredSelection(selected);
        choice = 2;
        handler().execute(event(editor));

        assertTrue(errors.isEmpty());
        assertTrue(stack.canUndo());
        assertEquals(1000, second.getBounds().getX());
        stack.undo();
        assertEquals(30, first.getBounds().getX());
        assertEquals(40, first.getBounds().getY());
    }

    @Test
    void cancellationDoesNotTouchTheDiagram() throws Exception {
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        for (int cancelled : new int[]{-1, 4}) {
            choice = cancelled;
            handler().execute(event(editor));
        }
        assertTrue(errors.isEmpty());
        assertFalse(stack.canUndo());
        assertEquals(30, first.getBounds().getX());
    }

    @Test
    void reportsMissingEditorAndInvalidSelection() throws Exception {
        handler().execute(event(null));
        assertTrue(errors.get(0).contains("Open a diagram"));
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        selection = new StructuredSelection(List.of(first, "invalid"));
        handler().execute(event(editor));
        assertTrue(errors.get(1).contains("Select distinct"));
        assertFalse(stack.canUndo());
        assertEquals(30, first.getBounds().getX());
    }

    @Test
    void reportsUnavailableEditorSelectionAndCommandStack() throws Exception {
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        active = false;
        handler().execute(event(editor));
        active = true;
        available = false;
        handler().execute(event(editor));
        available = true;
        selection = null;
        handler().execute(event(editor));
        selection = StructuredSelection.EMPTY;
        stackAvailable = false;
        handler().execute(event(editor));
        assertEquals(4, errors.size());
        assertTrue(errors.get(0).contains("no longer active"));
        assertTrue(errors.get(1).contains("no longer active"));
        assertTrue(errors.get(2).contains("selection is unavailable"));
        assertTrue(errors.get(3).contains("editor is unavailable"));
        assertEquals(30, first.getBounds().getX());
    }

    @Test
    void measuresAutomaticSizeThroughTheRealViewerRegistryBoundary() throws Exception {
        var first = object("first", 30, 40);
        first.getBounds().setWidth(-1);
        first.getBounds().setHeight(-1);
        diagram.getChildren().add(first);
        var figure = new Figure();
        figure.setBounds(new Rectangle(0, 0, 120, 55));
        GraphicalEditPart part = proxy(GraphicalEditPart.class,
                (method, arguments) -> "getFigure".equals(method) ? figure : null);
        registry.put(first, part);
        handler().execute(event(editor));
        assertTrue(errors.isEmpty());
        assertTrue(stack.canUndo());
        assertEquals(-1, first.getBounds().getWidth());
        assertEquals(-1, first.getBounds().getHeight());
    }

    @Test
    void reportsUnavailableAutomaticFigure() throws Exception {
        var first = object("first", 30, 40);
        first.getBounds().setWidth(-1);
        diagram.getChildren().add(first);
        handler().execute(event(editor));
        assertTrue(errors.get(0).contains("Cannot measure object"));
        assertFalse(stack.canUndo());
    }

    @Test
    void reportsMissingViewerAndDisposedViewerControl() throws Exception {
        var savedViewer = viewer;
        siteAvailable = false;
        handler().execute(event(editor));
        siteAvailable = true;
        pageAvailable = false;
        handler().execute(event(editor));
        pageAvailable = true;
        viewer = null;
        handler().execute(event(editor));
        viewer = savedViewer;
        control.dispose();
        handler().execute(event(editor));
        assertEquals(4, errors.size());
        assertTrue(errors.get(0).contains("no longer active"));
        assertTrue(errors.get(1).contains("no longer active"));
        assertTrue(errors.get(2).contains("no longer active"));
        assertTrue(errors.get(3).contains("no longer active"));
    }

    @Test
    void measuresEitherAutomaticDimension() throws Exception {
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        var figure = new Figure();
        figure.setBounds(new Rectangle(0, 0, 120, 55));
        registry.put(first, proxy(GraphicalEditPart.class,
                (method, arguments) -> "getFigure".equals(method) ? figure : null));
        first.getBounds().setWidth(-1);
        handler().execute(event(editor));
        assertTrue(stack.canUndo());
        stack.undo();
        first.getBounds().setWidth(80);
        first.getBounds().setHeight(-1);
        handler().execute(event(editor));
        assertTrue(errors.isEmpty());
        assertTrue(stack.canUndo());
        assertEquals(-1, first.getBounds().getHeight());
    }

    @Test
    void reportsChangesDuringFigureMeasurement() throws Exception {
        var first = object("first", 30, 40);
        first.getBounds().setWidth(-1);
        diagram.getChildren().add(first);
        var figure = new Figure();
        figure.setBounds(new Rectangle(0, 0, 120, 55));
        int[] calls = {0};
        registry.put(first, proxy(GraphicalEditPart.class, (method, arguments) -> {
            if ("getFigure".equals(method)) {
                if (++calls[0] == 2) {
                    first.getBounds().setX(99);
                }
                return figure;
            }
            return null;
        }));
        handler().execute(event(editor));
        assertTrue(errors.get(0).contains("diagram has changed"));
        assertEquals(99, first.getBounds().getX());
        assertFalse(stack.canUndo());
    }

    @Test
    void reportsWhenHostRollbackAlsoFails() throws Exception {
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        first.eAdapters().add(new AdapterImpl() {
            @Override
            public void notifyChanged(Notification notification) {
                if (notification.getEventType() == Notification.SET) {
                    throw new IllegalStateException("host listener failed");
                }
            }
        });
        handler().execute(event(editor));
        assertTrue(errors.get(0).contains("Rollback also failed"));
        assertFalse(stack.canUndo());
    }

    @Test
    void realDirectionDialogCanBeCancelled() throws Exception {
        var first = object("first", 30, 40);
        diagram.getChildren().add(first);
        clickNextDialogButton("Cancel");
        new LayeredLayoutHandler().execute(event(editor));
        assertTrue(dialogClicked);
        assertEquals(30, first.getBounds().getX());
        assertFalse(stack.canUndo());
    }

    @Test
    void realDirectionDialogAppliesTheChosenDirection() throws Exception {
        var first = object("first", 30, 40);
        var second = object("second", 300, 400);
        diagram.getChildren().add(first);
        diagram.getChildren().add(second);
        factory.createDiagramModelConnection().connect(first, second);
        clickNextDialogButton("Bottom to top");
        new LayeredLayoutHandler().execute(event(editor));
        assertTrue(dialogClicked);
        assertTrue(second.getBounds().getY() + 40 <= first.getBounds().getY());
        assertTrue(stack.canUndo());
    }

    @Test
    void realErrorDialogIsDisplayedForMissingEditor() throws Exception {
        clickNextDialogButton("OK");
        new LayeredLayoutHandler().execute(event(null));
        assertTrue(dialogClicked);
    }

    private LayeredLayoutHandler handler() {
        return new LayeredLayoutHandler(new LayeredLayoutHandler.Dialogs() {
            @Override
            public int chooseDirection(Shell parent) {
                return choice;
            }

            @Override
            public void showError(Shell parent, String message) {
                errors.add(message);
            }
        });
    }

    private ExecutionEvent event(IDiagramModelEditor activeEditor) {
        var context = new EvaluationContext(null, new Object());
        context.addVariable(ISources.ACTIVE_SHELL_NAME, shell);
        if (activeEditor != null) {
            context.addVariable(ISources.ACTIVE_EDITOR_NAME, activeEditor);
        }
        return new ExecutionEvent(null, Map.of(), null, context);
    }

    private com.archimatetool.model.IDiagramModelObject object(String id, int x, int y) {
        var object = factory.createDiagramModelArchimateObject();
        object.setId(id);
        object.setBounds(x, y, 80, 40);
        return object;
    }

    private void clickNextDialogButton(String text) {
        display.timerExec(100, () -> {
            for (Shell candidate : display.getShells()) {
                if (candidate != shell && clickButton(candidate, text)) {
                    dialogClicked = true;
                    return;
                }
            }
            for (Shell candidate : display.getShells()) {
                if (candidate != shell) {
                    candidate.close();
                }
            }
        });
    }

    private boolean clickButton(Composite parent, String text) {
        for (Control child : parent.getChildren()) {
            if (child instanceof Button button && text.equals(button.getText())) {
                button.notifyListeners(SWT.Selection, new org.eclipse.swt.widgets.Event());
                return true;
            }
            if (child instanceof Composite composite && clickButton(composite, text)) {
                return true;
            }
        }
        return false;
    }

    private static <T> T proxy(Class<T> type, BiFunction<String, Object[], Object> methods) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (instance, method, arguments) -> {
                    if ("equals".equals(method.getName())) {
                        return instance == arguments[0];
                    }
                    if ("hashCode".equals(method.getName())) {
                        return System.identityHashCode(instance);
                    }
                    Object value = methods.apply(method.getName(), arguments);
                    if (value == null && method.getReturnType() == boolean.class) {
                        return false;
                    }
                    return value;
                }));
    }
}
