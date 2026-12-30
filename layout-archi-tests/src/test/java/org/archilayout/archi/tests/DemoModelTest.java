package org.archilayout.archi.tests;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.archilayout.archi.LayeredDiagramLayout;
import org.archilayout.core.Direction;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.junit.jupiter.api.Test;

import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IArchimatePackage;
import com.archimatetool.model.util.ArchimateResourceFactory;

class DemoModelTest {
    @Test
    void leavesUnsupportedSampleDiagramUnchanged() throws Exception {
        Path root = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        while (root != null && !Files.isRegularFile(
                root.resolve("test-data").resolve("archi-models").resolve("demo.archimate"))) {
            root = root.getParent();
        }
        assertNotNull(root, "The approved demo model is required for this test");
        var fixture = root.resolve("test-data").resolve("archi-models").resolve("demo.archimate");
        IArchimatePackage.eINSTANCE.eClass();
        var resource = ArchimateResourceFactory.createNewResource(fixture.toFile());
        resource.load(Map.of());
        var model = (IArchimateModel) resource.getContents().get(0);
        var diagram = model.getDiagramModels().stream()
                .filter(candidate -> "view_business_layer".equals(candidate.getId())).findFirst()
                .orElseThrow();
        var before = EcoreUtil.copy(diagram);

        assertThrows(IllegalArgumentException.class, () -> new LayeredDiagramLayout()
                .createCommand(diagram, List.of(), Direction.LEFT_TO_RIGHT));
        assertTrue(EcoreUtil.equals(before, diagram));
    }
}
