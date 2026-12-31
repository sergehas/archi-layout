import java.io.File;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.HashSet;
import java.util.Set;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

/**
 * Verifies that every production Java source is included in its module's JaCoCo report.
 * <p>
 * The sole argument is the project root. For each production module, this utility compares the
 * Java files under {@code src/main/java} with the package and source-file entries in
 * {@code target/site/jacoco/jacoco.xml}. Extra report entries are permitted.
 * <p>
 * JaCoCo's coverage checks cannot detect a source file missing from its report, so this utility
 * checks report completeness separately. It uses the required JDK's XML parser to avoid an
 * additional XML-tool prerequisite.
 */
public final class VerifyJacocoSources {
    /** Production modules whose source files must be represented in their reports. */
    private static final String[] MODULES = { "layout-core", "layout-elk", "layout-archi" };

    /** Prevents instantiation of this command-line utility. */
    private VerifyJacocoSources() {
    }

    /**
     * Checks the production-module reports below the project root.
     * <p>
     * The XML parser accepts JaCoCo's document type declaration without loading external DTDs or
     * resolving external entities.
     *
     * @param args
     *            the project root as the only argument
     * @throws IOException
     *             if a report is missing or invalid, a source cannot be read, or a source is
     *             absent from its report
     * @throws ParserConfigurationException
     *             if the JDK XML parser cannot be configured
     * @throws IllegalArgumentException
     *             if the project root is not the only argument
     */
    public static void main(String[] args) throws IOException, ParserConfigurationException {
        if (args.length != 1) {
            throw new IllegalArgumentException("Expected the project root as the only argument");
        }

        DocumentBuilderFactory factory = DocumentBuilderFactory.newDefaultInstance();
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        DocumentBuilder builder = factory.newDocumentBuilder();

        Path root = Path.of(args[0]);
        for (String module : MODULES) {
            Path moduleRoot = root.resolve(module);
            verifySources(moduleRoot.resolve("src/main/java"),
                    moduleRoot.resolve("target/site/jacoco/jacoco.xml"), builder);
        }
    }

    /**
     * Compares a module's Java source paths with the package and source-file names in its report.
     * Package names use forward slashes; source files in the default package have no prefix.
     * Symbolic links are not followed while walking the source tree.
     *
     * @param sources
     *            the module's Java source directory
     * @param report
     *            the module's JaCoCo XML report
     * @param builder
     *            the XML parser configured by {@link #main(String[])}
     * @throws IOException
     *             if the report is missing or invalid, a source cannot be read, or a source is
     *             absent from the report
     */
    private static void verifySources(Path sources, Path report, DocumentBuilder builder)
            throws IOException {
        if (!Files.isRegularFile(report)) {
            throw new IOException("JaCoCo report is missing: " + report);
        }

        Document document;
        try {
            document = builder.parse(report.toFile());
        } catch (SAXException e) {
            throw new IOException("Could not parse JaCoCo report: " + report, e);
        }
        if (!"report".equals(document.getDocumentElement().getTagName())) {
            throw new IOException("Invalid JaCoCo report: " + report);
        }

        Set<String> reported = new HashSet<>();
        NodeList packages = document.getDocumentElement().getElementsByTagName("package");
        for (int i = 0; i < packages.getLength(); i++) {
            Element packageElement = (Element) packages.item(i);
            if (!packageElement.hasAttribute("name")) {
                throw new IOException("JaCoCo package name is missing: " + report);
            }
            String packageName = packageElement.getAttribute("name");
            NodeList files = packageElement.getElementsByTagName("sourcefile");
            for (int j = 0; j < files.getLength(); j++) {
                Element file = (Element) files.item(j);
                if (!file.hasAttribute("name")) {
                    throw new IOException("JaCoCo source file name is missing: " + report);
                }
                String name = file.getAttribute("name");
                reported.add(packageName.isEmpty() ? name : packageName + "/" + name);
            }
        }

        Files.walkFileTree(sources, new SimpleFileVisitor<>() {
            /** Checks each regular Java file against its package-relative report entry. */
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes)
                    throws IOException {
                if (attributes.isRegularFile() && file.getFileName().toString().endsWith(".java")) {
                    String relative = sources.relativize(file).toString()
                            .replace(File.separatorChar, '/');
                    if (!reported.contains(relative)) {
                        throw new IOException(
                                "Java source is missing from the JaCoCo report: " + file);
                    }
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
