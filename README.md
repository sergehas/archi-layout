# Archi Layout

Archi Layout is an in-progress diagram layout plugin for Archi. It targets Archi 5.12.1 and uses the
official Eclipse Layout Kernel (ELK). See the [design report](docs/archi-layout-design-report.md)
for the intended behavior.

## Prerequisites

- JDK 21, including `java` and `javac`; set `JAVA_HOME` to the JDK.
- Apache Maven 3.10.3 on `PATH`.
- Git and PowerShell 7 (`pwsh`) or Git Bash.
- Network access to Maven Central, the Eclipse p2 repositories, and GitHub for dependencies and the
  Archi 5.12.1 source. The build does not download or install a JDK or Maven.

For example, on a machine with this Scoop installation:

```powershell
$env:JAVA_HOME = "c:\<path>\openjdk21\current"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
java -version
mvn -version
```

## Build and test

Run the complete current verification from the repository root:

```powershell
pwsh -File scripts/verify-archi.ps1
```

The Git Bash alternative runs the same verification:

```bash
bash scripts/verify-archi.sh
```

On its first run, the script clones the pinned Archi 5.12.1 source under `.archi-deps`, builds its
p2 repository, and then runs the Archi and ELK OSGi tests. Subsequent runs reuse that repository.
The source build and the Archi profile use Maven's `maven.resolver.validation=mild` setting because
Archi bundles contain nested JAR classpath entries that Maven 3.10's stricter resolver rejects. The
script checks JaCoCo branch and method coverage at 90% per Java source file and fails if coverage
data or a source-file report is missing.

To format all Java modules with the shared Eclipse profile, first run verification to create the
local Archi p2 repository, then run:

```powershell
$site = Resolve-Path .archi-deps/archi/com.archimatetool.editor.product/site/target/repository
$repository = [System.Uri]::new($site.Path + [System.IO.Path]::DirectorySeparatorChar).AbsoluteUri
mvn -Parchi "-Darchi.p2.repository=$repository" "-Dmaven.resolver.validation=mild" spotless:apply
```

The Archi-specific modules are enabled through the `archi` Maven profile; the verification script
provides its local p2 repository. The default Maven reactor only covers the core and ELK modules.

## CI

The GitHub Actions workflow uses the hosted runner's JDK 21 and provisions Maven 3.10.3 with a setup
action. The action downloads Maven on the runner if it is not cached; local builds still require
Maven to be installed separately. The workflow checks the Maven version before building. The
three-platform workflow has not yet been verified on GitHub Actions. It builds and tests the
scaffold; it does not publish an installable plugin.

## Current status

The repository currently contains a small core graph API, an ELK layered-layout adapter, and an
Archi model adapter. The tests exercise all four directions and run Archi model and ELK bundles
together in an OSGi test runtime.

The diagram menu, selection handling, undoable application, tree layout and installable distribution
are not implemented yet. The OSGi test runtime is not an installed Archi application.
