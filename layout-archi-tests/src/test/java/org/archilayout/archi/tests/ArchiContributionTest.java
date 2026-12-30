package org.archilayout.archi.tests;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.archilayout.archi.LayeredLayoutHandler;
import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.Platform;
import org.eclipse.ui.actions.ActionFactory;
import org.junit.jupiter.api.Test;

import com.archimatetool.editor.diagram.ArchimateDiagramEditorContextMenuProvider;

class ArchiContributionTest {
    @Test
    void registersTheLayoutCommandHandlerAndDiagramMenuContribution() throws Exception {
        var registry = Platform.getExtensionRegistry();
        assertTrue(Arrays.stream(registry.getConfigurationElementsFor("org.eclipse.ui.commands"))
                .anyMatch(element -> contributed(element, "command")
                        && "org.archilayout.archi.layered".equals(element.getAttribute("id"))));
        var handler = Arrays.stream(registry.getConfigurationElementsFor("org.eclipse.ui.handlers"))
                .filter(element -> contributed(element, "handler")
                        && "org.archilayout.archi.layered".equals(element.getAttribute("commandId"))
                        && "org.archilayout.archi.LayeredLayoutHandler"
                                .equals(element.getAttribute("class")))
                .findFirst().orElseThrow();
        assertInstanceOf(LayeredLayoutHandler.class, handler.createExecutableExtension("class"));
        assertTrue(Arrays.stream(registry.getConfigurationElementsFor("org.eclipse.ui.menus"))
                .anyMatch(element -> contributed(element, "menuContribution")
                        && ("popup:" + ArchimateDiagramEditorContextMenuProvider.ID + "?before="
                                + ActionFactory.RENAME.getId())
                                .equals(element.getAttribute("locationURI"))
                        && Arrays.stream(element.getChildren("command"))
                                .anyMatch(command -> "org.archilayout.archi.layered"
                                        .equals(command.getAttribute("commandId")))));
    }

    private static boolean contributed(IConfigurationElement element, String name) {
        return "org.archilayout.archi".equals(element.getContributor().getName())
                && name.equals(element.getName());
    }
}
