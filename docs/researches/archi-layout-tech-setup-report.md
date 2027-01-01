# Archi layout plugin: technology and project setup

Research date: 23 December 2026

## Executive summary

- **Java:** Target Java 21 for Archi 5.12.1, the release shown on the official download page. The
  Archi development branch examined requires Java 25; do not use that branch as the compatibility
  baseline for 5.12.1.[^1][^2]
- **Build:** Archi itself uses Maven and Eclipse Tycho. Official companion plugins also use Eclipse
  PDE project metadata and the documented PDE export workflow. A Maven/Tycho build is a reasonable
  automation choice, not a requirement for every plugin.[^3][^4]
- **Distribution:** Publish a downloadable `.archiplugin` ZIP containing a root-level `archi-plugin`
  marker and the necessary OSGi bundles. Users download it and select it in Archi's plugin manager;
  a remote Eclipse p2 update URL is not the normal built-in install flow.[^5][^6]
- **Standards:** Archi documents four-space indentation, braces on `if`/`else`, and a request for
  tested contributions and JUnit tests. No upstream numerical coverage threshold was established.
  This repository's separately stated 90% per-file branch/function policy is a local requirement,
  not an Archi standard.[^7][^8]
- **Agentic setup:** The inspected upstream repository trees did not contain agent instruction
  files. This workspace has agent instructions, but some refer to an unrelated Ganttee/TypeScript
  project; revise them before using them to guide Java implementation.[^9]

## Scope and baseline

The local design report proposes an Archi diagram action, a reusable layout core, and ELK or
tree-style algorithms. It calls for selection-aware layout and a single undoable operation; nesting,
repeated visual instances and edge handling need explicit policies. It is a proposal, not proof that
its integration details work.[^10]

**Recommended initial compatibility target:** the Archi 5.12.1 release, built for Java 21. Record
the precise Archi distribution, operating system and runtime used in each integration test. Treat
the newer development branch as a separate future compatibility target. The downloaded application
may bundle a runtime; the JDK used to compile the plugin does not change the Java runtime used by
the installed host.[^1][^2]

### Reference repositories

| Repository                                                                                                  | Value to this project                                                                                 | Evidence                                                                           |
| ----------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------- |
| [archimatetool/archi](https://github.com/archimatetool/archi)                                               | Product, model, editor, target platform, build and test reference.                                    | 5.12.1 source tag resolves to `2e3c4235acce74aeeedba8026b7c721d16b0cf84`.[^1][^11] |
| [archimatetool/archi-scripting-plugin](https://github.com/archimatetool/archi-scripting-plugin)             | Real plugin manifest, diagram popup contribution and test-bundle examples.                            | Inspected commit `9d9fe22f203561a7d24732fd90ea8fb71ee0328b`.[^4][^12]              |
| [archimatetool/archi-modelrepository-plugin](https://github.com/archimatetool/archi-modelrepository-plugin) | Companion plugin conventions, Java configuration and distribution precedent.                          | Inspected commit `15d1ed668e746941f7019921ae391bd8f6bfed80`.[^13]                  |
| [eclipse-elk/elk](https://github.com/eclipse-elk/elk)                                                       | Optional layout implementation and OSGi dependency information; not an Archi organization repository. | Inspected ELK source at `cd287dc28adc79628ebaaee93d4e47b9e54f4622`.[^14]           |

The original OpenGroup XML exchange repository is archived and says its code moved into Archi.
Exchange-XML support is optional in the local proposal, not a prerequisite for the plugin.[^10][^15]

## Architecture and integration

```mermaid
flowchart LR
    User[Archi user] --> Menu[Diagram menu contribution]
    Menu --> Adapter[Archi adapter]
    Adapter --> Core[UI-independent layout core]
    Core --> Algorithm[ELK or another layout algorithm]
    Adapter --> Command[Compound GEF command]
    Command --> Diagram[Archi diagram model]
    Command --> Undo[Archi undo and redo]
```

This is a **proposed** architecture. The official scripting plugin demonstrates a contribution to
the ArchiMate diagram popup. Archi exports editor command and diagram packages, and its
`SetConstraintObjectCommand` supports undo; an existing position action uses a compound GEF command
and filters locked selected edit parts. None of that alone verifies this project's proposed
end-to-end integration.[^12][^16][^17]

Keep the layout core independent of Archi UI/model APIs where practical. The adapter should
translate visual diagram instances into layout inputs and translate results into one command-stack
operation. Test locked objects, nested relative coordinates, selected versus unselected objects,
repeated instances, connections, undo/redo and save/reopen. The existing constraint command has
special nested-coordinate behavior and its simple constructor does not adjust children; validate the
exact behavior before relying on it.[^10][^16][^17]

## Java, build and target platform

| Decision         | Evidence                                                                                                                                         | Recommendation                                                                                                                                                     |
| ---------------- | ------------------------------------------------------------------------------------------------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Java release     | Archi 5.12.1's editor manifest and launcher require Java 21. The development branch examined declares Java 25.[^1][^2]                           | Compile for Java 21 and test in the actual 5.12.1 product. Add other hosts only after explicit compatibility tests.                                                |
| Build            | Archi uses Maven/Tycho; release-tag CI uses Maven 3.9.16 and tests Java 21 and 25 on Linux, macOS and Windows. Tycho is configured as 5.0.4.[^3] | Start with Maven/Tycho for a reproducible headless build, plus PDE metadata for Eclipse development. This is a project recommendation.                             |
| Eclipse platform | The 5.12.1 source target references Eclipse 2026-09 and Archi's custom GEF 3.29 p2 repository. The commented GEF 3.30 URL is not active.[^11]    | Begin with the release-matched target and test against the actual installed host.                                                                                  |
| Versions         | The target definition identifies IUs without fully pinning their versions.[^11]                                                                  | Record resolved artifacts and checksums; mirror or archive p2 metadata and artifacts where reproducibility matters. A source tag alone is not a complete lockfile. |

Official plugin projects use Eclipse JDT/PDE builders. The official plugin development guide also
describes exporting deployable plugins from Eclipse. Do not equate PDE `build.properties` with an
Ant build, or infer that the official companion plugins all use the same headless build as
Archi.[^4]

### Bootstrapping a standalone Tycho build

The following is a **source-supported approach, not an executed recipe**:

1. Obtain the exact Archi 5.12.1 source commit and use its release-matched Java and target
   definition.
2. One candidate is to build Archi's p2 site from that source with
   `mvn -Pproduct -DskipTests clean verify`. The product profile includes an `eclipse-repository`
   site whose category references the Archi feature; the feature contains the editor and model
   bundles.[^18]
3. Configure the standalone Tycho build against the generated site and the release target's Eclipse
   and custom GEF p2 repositories. Declare only the bundles or imported packages actually used by
   the plugin. Tycho supports p2 target-platform resolution.[^11][^18][^19]
4. Isolate Maven state, record resolved versions, and verify a clean build and an actual plugin
   launch inside the chosen Archi distribution. Do not assume that a successful compile establishes
   OSGi resolution or runtime compatibility.

The exact command and generated repository have not been tested end-to-end here. An official
published stable Archi p2 endpoint suitable for this purpose was not established. Establish the
release distribution's actual bundle inventory before choosing which libraries to package.

## Dependencies

**There is no universal mandatory dependency list independent of implementation.** A runnable plugin
needs a compatible Archi host, OSGi bundle metadata and the APIs it actually uses. The release's
official import/export example requires Eclipse UI, Eclipse Core Runtime and the Archi editor; that
is an example, not a complete layout-plugin bill of materials.[^20]

| Category              | Dependencies or decisions                                                                                                                                                                               | Scope                                                                                                                                                                                    |
| --------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Host integration      | Archi editor/model APIs, Eclipse UI/OSGi; GEF, Draw2D and EMF if the implementation directly uses them.                                                                                                 | Declare direct dependencies actually used. Do not bundle a second copy of host libraries blindly. Archi's model and editor manifests show their own relationships and exports.[^16][^21] |
| Layout                | ELK is optional, not an Archi requirement. For example, ELK Layered 0.12.2 declares ELK graph/core/common, Guava, EMF and Xtext Xbase dependencies, and a Java 17 minimum of its own.[^14]              | Resolve the complete compatible OSGi closure for the selected algorithm and target. ELK's own Java minimum does not lower the host's Java requirement.                                   |
| Unit tests            | JUnit Jupiter is consistent with the Archi examples.                                                                                                                                                    | Use it for independent layout logic.                                                                                                                                                     |
| PDE integration tests | JUnit Jupiter, Platform Suite, and the OSGi test dependencies required by the selected test bundles. Archi's release-tag test manifest specifies version ranges, not a single exact JUnit version.[^22] | Exercise command stack, integration and actual host/plugin resolution. Archi-specific test helpers are optional choices, not inherently mandatory.                                       |
| Build tooling         | Maven, Tycho, JDK and a release-matched Eclipse target, if the proposed build is chosen.                                                                                                                | Pin versions and document verified commands.                                                                                                                                             |

For ELK, resolve and package whatever the **actual host lacks**; do not assume one layered JAR is
sufficient. ELK warns about service discovery across Equinox class-loader realms, and its plain-Java
example explicitly registers layout metadata. Verify algorithm discovery and a real layout inside
the target Archi runtime. The cited ELK feature declares EPL-2.0 and a conditional GPL secondary
license; see the [distribution specification](../specs/distribution/SPEC.md) for the current audit
and release checks.[^14][^23]

## Coding, documentation and tests

### Observed upstream practice

- The Archi contribution guide asks for four spaces, full braces around `if`/`else`, tested changes
  and JUnit tests.[^7]
- Sample source uses file license headers, class Javadoc, `@Override` and other style patterns.
  These examples do not establish mandatory Javadoc on every private member or one universal
  formatter profile.[^24]
- The Archi test build uses Tycho Surefire and explicitly selects `AllTests.java` suites. The
  inspected CI runs `mvn clean verify -U`; Linux uses `xvfb-run` for display-dependent
  tests.[^3][^22]
- The inspected source and workflow configuration did not establish a numeric coverage KPI or a
  JaCoCo gate. This is a scoped finding, not proof that no external coverage measurement exists.
  CodeQL is scheduled separately in the examined development workflow.[^8]

### Recommended local policy

Use the documented upstream indentation and braces, meaningful Javadoc for public APIs, the
distribution notices specified in the [distribution specification](../specs/distribution/SPEC.md),
focused JUnit tests and CI on supported platforms. Use formatter and static-analysis configuration
only after selecting and documenting it; do not present a chosen formatter as an Archi requirement.

This workspace separately states a **90% per-Java-file branch and function coverage** requirement.
Preserve that local requirement when configuring the project; the research did not establish that it
is an upstream Archi KPI or that a Java coverage gate is already operational here.[^9] Define how
the chosen coverage tool measures those metrics and verify the gate on actual code.

Minimum behavioral test slices:

1. Pure layout: empty/single selection, multiple instances of one semantic element, disconnected
   graphs, all supported directions and deterministic results where promised.
2. Adapter: selected and unselected elements, nested bounds, locked objects, edges and failed or
   invalid inputs.
3. Host integration: menu visibility, real layout execution, one-step undo/redo, persistence after
   reopen and OSGi resolution in the packaged product.
4. Distribution: install, restart, update from an older plugin version, uninstall and restart on
   each supported platform.

These are recommendations derived from the proposal and observed integration points, not a claim
that upstream requires this exact test matrix.[^10][^16][^17]

## Packaging and distribution

### Recommended own-repository distribution

1. Build and verify the plugin and its required non-host OSGi bundles against the supported Archi
   release.
2. Create a ZIP-formatted `.archiplugin` archive with an `archi-plugin` **entry at the archive
   root**, alongside the bundle JARs and/or bundle directories to install:

   ```text
   archi-plugin
   example.layout_1.0.0.jar
   other-required-bundle_1.0.0.jar
   ```

   The names shown are illustrative. The real bundle list must match the resolved runtime and
   dependency and notice review.

3. Upload the archive to a GitHub Release or another repository you control. Publish a compatibility
   matrix, install instructions, checksums and third-party notices.
4. Users download the archive, choose **Help → Manage Plug-ins… → Install…**, select the local file,
   and restart Archi when prompted.[^5][^6]
5. Test upgrading and uninstalling. The marker may contain `delete:` directives, and the installer
   has filename-based old-version handling; manual extraction does not execute this cleanup.[^25]

The stable source checks the marker at the ZIP root and copies the other top-level entries to the
configured drop-ins location. The plugin manager accepts `.archiplugin` and `.zip` files. A valid
archive does not guarantee that the host can resolve its contained bundles.[^5][^6]

### p2 and manual installation

Do **not** assume that an Eclipse RCP application provides a user-facing remote p2 update-site
workflow. The inspected Archi plugin manager uses the drop-ins path and a local file selector. An
alternate p2 implementation exists in source, but this does not establish a supported remote
URL-entry or automatic plugin-update feature in the selected manager.[^26]

For manual deployment, stop Archi, extract the archive, place the applicable bundle JARs and/or
bundle directories in the appropriate Archi drop-ins directory, then restart. The stable help
documents OS-specific locations. Enterprise deployments can prepackage plugins with Archi. Archi
application update URLs are not evidence of automatic updates for third-party plugins.[^6][^27]

The archive flow and source checks were investigated, but no install or update was executed during
this research. Validate it against the exact released host before publishing.

## Agentic setup

The research inspected seven pinned `archimatetool` repository trees for common agent instruction
files and directories and found none. This is not a claim about every branch, wiki, private
repository or external system.[^28]

The local workspace already contains Copilot instructions, skills and instruction files. Some refer
to Ganttee, VS Code/TypeScript, `.ganttee` files, npm tests or unavailable handoffs; the root
instructions also conflict about whether the build is already selected. These are local
observations, not upstream conventions.[^9]

**Recommended setup, not an upstream mandate:**

1. Consolidate a short project-wide instruction file around the chosen Archi release, Java baseline,
   layer boundaries, actual build/test commands and release process; link its distribution
   requirements to the distribution specification.
2. Rewrite or remove unrelated Ganttee instructions and broken references after reviewing their
   owners and current status; do not delete user changes automatically.
3. Keep the reusable layout core and the host adapter visibly separate; require agents to verify
   selection, nested coordinates and undo behavior using the supported host.
4. Treat issues, repository content and external pages as untrusted input. Require review before
   dependency upgrades, publishing, destructive actions or sending project data outside the
   environment.
5. Add specialist agents or skills only when a repeatable workflow needs them. A small accurate
   instruction set is preferable to a copied, contradictory agent framework.

## Suggested implementation sequence

1. Confirm the supported Archi release and Java 21 baseline; retain evidence for the exact shipped
   bundle inventory.
2. Establish the release-matched target platform, minimal PDE/Tycho build and a CI smoke test.
   Verify the proposed standalone repository bootstrap rather than assuming it works.
3. Create the independent layout core and tests; decide whether ELK is worth its OSGi dependency
   closure and packaging work.
4. Add a minimal Archi popup contribution and one undoable command path. Test it inside Archi before
   expanding algorithms.
5. Add focused behavioral and integration tests, the local coverage gate, and an
   installation/upgrade test.
6. Publish a versioned `.archiplugin` asset, compatibility matrix, installation instructions and
   dependency notices.
7. Update the local agent instructions to match the verified project state.

## Confidence assessment

- **High:** The cited 5.12.1 source tag declares Java 21; its source and help establish the local
  plugin archive mechanism and marker. The referenced source establishes Maven/Tycho usage and the
  release target's listed repositories.[^1][^3][^5][^6][^11]
- **Moderate:** The proposed independent Tycho bootstrap and ELK integration are plausible from
  source, but neither a standalone build, resolved dependency closure nor a live Archi installation
  was executed. Artifact availability and exact supported host combinations remain to be
  verified.[^18][^23]
- **Scoped negative findings:** No numeric upstream coverage requirement or agentic setup was found
  in the material inspected. These are not claims of universal absence.[^8][^28]
- **Assumptions:** The recommendation selects the 5.12.1 release as an initial target, assumes the
  requested integration is an Archi desktop plugin and treats the design report as functional intent
  rather than a verified specification. A different supported host changes Java, target-platform and
  testing decisions.[^1][^10]

## Footnotes

[^1]:
    [Archi 5.12.1 editor manifest: Java 21](https://github.com/archimatetool/archi/blob/2e3c4235acce74aeeedba8026b7c721d16b0cf84/com.archimatetool.editor/META-INF/MANIFEST.MF#L89);
    [product Java requirement](https://github.com/archimatetool/archi/blob/2e3c4235acce74aeeedba8026b7c721d16b0cf84/com.archimatetool.editor.product/archi.product#L25-L32);
    [official downloads](https://www.archimatetool.com/download/).

[^2]:
    [Archi development editor manifest: Java 25](https://github.com/archimatetool/archi/blob/33078fbfdd685bea844ca4ff9d9a4d43ac646851/com.archimatetool.editor/META-INF/MANIFEST.MF#L89);
    [development product requirement](https://github.com/archimatetool/archi/blob/33078fbfdd685bea844ca4ff9d9a4d43ac646851/com.archimatetool.editor.product/archi.product#L25-L34).

[^3]:
    [Archi 5.12.1 Tycho configuration](https://github.com/archimatetool/archi/blob/2e3c4235acce74aeeedba8026b7c721d16b0cf84/.mvn/maven.config#L1-L2);
    [release-tag test workflow](https://github.com/archimatetool/archi/blob/2e3c4235acce74aeeedba8026b7c721d16b0cf84/.github/workflows/tests.yml#L3-L40).

[^4]:
    [jArchi Eclipse project builders](https://github.com/archimatetool/archi-scripting-plugin/blob/9d9fe22f203561a7d24732fd90ea8fb71ee0328b/com.archimatetool.script/.project#L7-L26);
    [Archi plugin developer guide](https://github.com/archimatetool/archi/wiki/Developing-Import-and-Export-Plug-ins).

[^5]:
    [Archi 5.12.1 drop-ins handler: install](https://github.com/archimatetool/archi/blob/2e3c4235acce74aeeedba8026b7c721d16b0cf84/com.archimatetool.editor/src/com/archimatetool/editor/p2/DropinsPluginHandler.java#L158-L190);
    [root entry matching](https://github.com/archimatetool/archi/blob/2e3c4235acce74aeeedba8026b7c721d16b0cf84/com.archimatetool.editor/src/com/archimatetool/editor/utils/ZipUtils.java#L248-L260).

[^6]:
    [Archi 5.12.1 plugin help](https://github.com/archimatetool/archi/blob/2e3c4235acce74aeeedba8026b7c721d16b0cf84/com.archimatetool.help/help/Text/plugins.html#L13-L37);
    [official plugin instructions](https://www.archimatetool.com/plugins/).

[^7]:
    [Archi contributor guide, revision `04497c8`](https://github.com/archimatetool/archi/wiki/How-can-I-contribute-code-to-Archi%3F/04497c874eb74d66ac680401d35abdff33a8c357).
    GitHub wiki pages do not provide stable line anchors.

[^8]:
    Inspected
    [Archi test POM](https://github.com/archimatetool/archi/blob/33078fbfdd685bea844ca4ff9d9a4d43ac646851/tests/pom.xml#L37-L47),
    [test workflow](https://github.com/archimatetool/archi/blob/33078fbfdd685bea844ca4ff9d9a4d43ac646851/.github/workflows/tests.yml#L3-L39),
    and
    [CodeQL workflow](https://github.com/archimatetool/archi/blob/33078fbfdd685bea844ca4ff9d9a4d43ac646851/.github/workflows/codeql-analysis.yml#L3-L20),
    plus scoped repository filename inventories; absence of a coverage threshold is limited to the
    inspected material.

[^9]:
    Local `.github/copilot-instructions.md:3-8,21-30,45-54`;
    `.github/instructions/source-code-organization.instructions.md:1-17,28-39`;
    `.github/instructions/writing-tests.instructions.md:1-19,22-42`;
    `.github/instructions/coding-guidelines.instructions.md:1-23`;
    `.github/skills/spec-router/SKILL.md:20-36`. Local files were inspected in the working tree;
    some are untracked and are not represented by the local HEAD.

[^10]: Local `docs/archi-layout-design-report.md:10-56,119-170`.

[^11]:
    [Archi 5.12.1 target definition](https://github.com/archimatetool/archi/blob/2e3c4235acce74aeeedba8026b7c721d16b0cf84/com.archimatetool.editor.product/archi.target#L5-L17).

[^12]:
    [jArchi diagram context menu contribution](https://github.com/archimatetool/archi-scripting-plugin/blob/9d9fe22f203561a7d24732fd90ea8fb71ee0328b/com.archimatetool.script/plugin.xml#L137-L148);
    [Archi context-menu registration](https://github.com/archimatetool/archi/blob/33078fbfdd685bea844ca4ff9d9a4d43ac646851/com.archimatetool.editor/src/com/archimatetool/editor/diagram/ArchimateDiagramEditor.java#L124-L132).

[^13]:
    [coArchi manifest](https://github.com/archimatetool/archi-modelrepository-plugin/blob/15d1ed668e746941f7019921ae391bd8f6bfed80/org.archicontribs.modelrepository/META-INF/MANIFEST.MF#L8-L14);
    [compiler settings](https://github.com/archimatetool/archi-modelrepository-plugin/blob/15d1ed668e746941f7019921ae391bd8f6bfed80/org.archicontribs.modelrepository/.settings/org.eclipse.jdt.core.prefs#L1-L5).

[^14]:
    [ELK Layered 0.12.2 manifest](https://github.com/eclipse-elk/elk/blob/cd287dc28adc79628ebaaee93d4e47b9e54f4622/plugins/org.eclipse.elk.alg.layered/META-INF/MANIFEST.MF#L4-L14);
    [ELK release p2 repository](https://download.eclipse.org/elk/updates/releases/0.12.2/).

[^15]:
    [OpenGroupXMLExchange archive notice](https://github.com/archimatetool/OpenGroupXMLExchange/blob/d9e5637adbd13e33647d04eb8668cfc20d0d62b6/README.md#L1-L7).

[^16]:
    [Archi editor manifest exports](https://github.com/archimatetool/archi/blob/33078fbfdd685bea844ca4ff9d9a4d43ac646851/com.archimatetool.editor/META-INF/MANIFEST.MF#L10-L48);
    [bounds command and undo](https://github.com/archimatetool/archi/blob/33078fbfdd685bea844ca4ff9d9a4d43ac646851/com.archimatetool.editor/src/com/archimatetool/editor/diagram/commands/SetConstraintObjectCommand.java#L38-L103).

[^17]:
    [Archi position action: locked objects and compound command](https://github.com/archimatetool/archi/blob/33078fbfdd685bea844ca4ff9d9a4d43ac646851/com.archimatetool.editor/src/com/archimatetool/editor/diagram/actions/ObjectPositionAction.java#L78-L103).

[^18]:
    [5.12.1 product profile](https://github.com/archimatetool/archi/blob/2e3c4235acce74aeeedba8026b7c721d16b0cf84/pom.xml#L60-L68);
    [site POM](https://github.com/archimatetool/archi/blob/2e3c4235acce74aeeedba8026b7c721d16b0cf84/com.archimatetool.editor.product/site/pom.xml#L13-L14);
    [site category](https://github.com/archimatetool/archi/blob/2e3c4235acce74aeeedba8026b7c721d16b0cf84/com.archimatetool.editor.product/site/category.xml#L2-L5);
    [feature editor entry](https://github.com/archimatetool/archi/blob/2e3c4235acce74aeeedba8026b7c721d16b0cf84/com.archimatetool.editor.feature/feature.xml#L47-L49)
    and
    [model entry](https://github.com/archimatetool/archi/blob/2e3c4235acce74aeeedba8026b7c721d16b0cf84/com.archimatetool.editor.feature/feature.xml#L71-L77).

[^19]:
    [Tycho 5.0.4 target-platform documentation](https://tycho.eclipseprojects.io/doc/5.0.4/TargetPlatform.html).

[^20]:
    [Archi 5.12.1 example plugin manifest](https://github.com/archimatetool/archi/blob/2e3c4235acce74aeeedba8026b7c721d16b0cf84/other/com.archimatetool.importexportexample/META-INF/MANIFEST.MF#L4-L11).

[^21]:
    [Archi model bundle manifest](https://github.com/archimatetool/archi/blob/33078fbfdd685bea844ca4ff9d9a4d43ac646851/com.archimatetool.model/META-INF/MANIFEST.MF#L4-L19).

[^22]:
    [Archi 5.12.1 model test imports](https://github.com/archimatetool/archi/blob/2e3c4235acce74aeeedba8026b7c721d16b0cf84/tests/com.archimatetool.model.tests/META-INF/MANIFEST.MF#L6-L14);
    [Tycho test suite selection](https://github.com/archimatetool/archi/blob/2e3c4235acce74aeeedba8026b7c721d16b0cf84/tests/pom.xml#L37-L47).

[^23]:
    [ELK Equinox discovery warning](https://github.com/eclipse-elk/elk/blob/cd287dc28adc79628ebaaee93d4e47b9e54f4622/plugins/org.eclipse.elk.core/src/org/eclipse/elk/core/data/LayoutMetaDataService.java#L74-L96);
    [plain Java registration example](https://github.com/eclipse-elk/elk/blob/b00ee8ada86fbb0ee19b107a4f26c81886d9da44/test/org.eclipse.elk.shared.test/src/org/eclipse/elk/shared/test/PlainLayoutTest.java#L39-L60);
    [ELK license notice](https://github.com/eclipse-elk/elk/blob/b00ee8ada86fbb0ee19b107a4f26c81886d9da44/features/org.eclipse.elk.algorithms.feature/feature.xml#L1-L14).

[^24]:
    [Archi source header](https://github.com/archimatetool/archi/blob/33078fbfdd685bea844ca4ff9d9a4d43ac646851/com.archimatetool.canvas/src/com/archimatetool/canvas/CanvasModelFactory.java#L1-L5);
    [sample class and Javadoc](https://github.com/archimatetool/archi/blob/33078fbfdd685bea844ca4ff9d9a4d43ac646851/com.archimatetool.canvas/src/com/archimatetool/canvas/CanvasModelFactory.java#L28-L55);
    [Archi license](https://github.com/archimatetool/archi/blob/33078fbfdd685bea844ca4ff9d9a4d43ac646851/License.txt#L1-L13).

[^25]:
    [5.12.1 marker processing](https://github.com/archimatetool/archi/blob/2e3c4235acce74aeeedba8026b7c721d16b0cf84/com.archimatetool.editor/src/com/archimatetool/editor/p2/DropinsPluginHandler.java#L241-L251);
    [development handler version cleanup](https://github.com/archimatetool/archi/blob/33078fbfdd685bea844ca4ff9d9a4d43ac646851/com.archimatetool.editor/src/com/archimatetool/editor/p2/DropinsPluginHandler.java#L238-L279).

[^26]:
    [Archi plugin handler selection](https://github.com/archimatetool/archi/blob/33078fbfdd685bea844ca4ff9d9a4d43ac646851/com.archimatetool.editor/src/com/archimatetool/editor/p2/P2.java#L18-L21);
    [manager action](https://github.com/archimatetool/archi/blob/33078fbfdd685bea844ca4ff9d9a4d43ac646851/com.archimatetool.editor/src/com/archimatetool/editor/p2/ManagePluginsActionHandler.java#L22-L31);
    [alternate local p2 ZIP handling](https://github.com/archimatetool/archi/blob/33078fbfdd685bea844ca4ff9d9a4d43ac646851/com.archimatetool.editor/src/com/archimatetool/editor/p2/P2InstallHandler.java#L119-L140).

[^27]:
    [Archi enterprise packaging guide](<https://github.com/archimatetool/archi/wiki/How-to-create-a-packaged-version-of-Archi-(including-configuration-and-plugins)>);
    [application version check implementation](https://github.com/archimatetool/archi/blob/33078fbfdd685bea844ca4ff9d9a4d43ac646851/com.archimatetool.editor/src/com/archimatetool/editor/actions/CheckForNewVersionAction.java#L68-L113).

[^28]:
    Recursive default-branch Git-tree inventories at
    `archimatetool/archi@eac0418fd6f439fc8c586aef14c7a5483fc69061`,
    `OpenGroupXMLExchange@d9e5637adbd13e33647d04eb8668cfc20d0d62b6`,
    `OWLExchange@2458a0ba9203073823f8c4158a9e42c97d5cc525`,
    `archi-modelrepository-plugin@15d1ed668e746941f7019921ae391bd8f6bfed80`,
    `archi-scripting-plugin@9d9fe22f203561a7d24732fd90ea8fb71ee0328b`,
    `archi-portico-plugin@99910da6906c8ea4b28e68a396907f3ac9de81e3`, and
    `archi-modelrepository-plugin2@434f02d94e83412c1f0cb20902e77afbac6d1737`; scans covered common
    agent, prompt, instruction and skill paths. Other branches and wikis were not exhaustively
    examined.
