# Archi Layout

Archi Layout is an in-progress diagram layout plugin for Archi. It targets Archi 5.12.1 and uses the
official Eclipse Layout Kernel (ELK). See the [design report](docs/archi-layout-design-report.md)
for the intended behavior.

## Prerequisites

- JDK 21, including `java` and `javac`; set `JAVA_HOME` to the JDK.
- Apache Maven 3.10.3 on `PATH`.
- Node.js 26 and npm on `PATH` for Spotless Markdown formatting.
- Git and Bash. Use PowerShell 7 (`pwsh`) on Windows.
- Network access to Maven Central, npm, the Eclipse p2 repositories, and GitHub for dependencies and
  the Archi 5.12.1 source. The build does not install a JDK, Maven, or Node.js.

For example, on a machine with this Scoop installation:

```powershell
$env:JAVA_HOME = "c:\<path>\openjdk21\current"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
java -version
mvn -version
node --version
npm --version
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
The Archi profile also assembles `layout-archi/target/archi-layout-<version>.archiplugin`; the
release workflow smoke-tests this archive but does not publish it. The source build and the Archi
profile use Maven's `maven.resolver.validation=mild` setting because Archi bundles contain nested
JAR classpath entries that Maven 3.10's stricter resolver rejects. The script checks JaCoCo branch
and method coverage at 90% per Java source file and fails if coverage data or a source-file report
is missing.

To build local plugin artifacts without the tests and coverage checks:

```powershell
pwsh -File scripts/verify-archi.ps1 -DistributionOnly
```

```bash
bash scripts/verify-archi.sh --distribution-only
```

The build produces:

- The Archi bundle JAR at `layout-archi/target/org.archilayout.archi-<version>.jar`.
- The local plugin archive at `layout-archi/target/archi-layout-<version>.archiplugin`.

The SWT dialog tests require a graphical display. On headless Linux, provide Xvfb and run
`xvfb-run -a bash scripts/verify-archi.sh`.

To format Java, XML, and Markdown files, first run verification to create the local Archi p2
repository, then run:

```powershell
$site = Resolve-Path .archi-deps/archi/com.archimatetool.editor.product/site/target/repository
$repository = [System.Uri]::new($site.Path + [System.IO.Path]::DirectorySeparatorChar).AbsoluteUri
mvn -Parchi "-Darchi.p2.repository=$repository" "-Dmaven.resolver.validation=mild" spotless:apply
```

Spotless uses Eclipse formatters for Java and XML, excluding generated `target` directories, the
local `.archi-deps` checkout, and `test-data` fixtures from XML formatting. It uses Prettier for
Markdown and targets a 100-character prose width. This is not a hard line-length limit, and Prettier
does not format Mermaid diagrams. Spotless downloads its pinned Prettier version from npm when
necessary. For automatic discovery, the Node.js executable must be next to the npm executable found
on `PATH`.

On Windows, if `mvn spotless:apply` reports that it cannot find Node.js even though `node --version`
works, an earlier `npm.cmd` on `PATH` may be in a different directory. Put the directory containing
both `node.exe` and `npm.cmd` first on `PATH` in the same PowerShell session before running Maven:

```powershell
$nodeDir = Split-Path (Get-Command node.exe).Source
Test-Path (Join-Path $nodeDir "npm.cmd")
$env:PATH = "$nodeDir;$env:PATH"
mvn spotless:apply
```

The `Test-Path` command must return `True`. If it does not, use the directory of a Node.js
installation that contains both executables.

The Archi-specific modules are enabled through the `archi` Maven profile; the verification script
provides its local p2 repository. The default Maven reactor only covers the core and ELK modules.

## CI

Pushes, pull requests, and manual releases call the same reusable checks workflow. It provisions JDK
21, Maven 3.10.3, and Node.js 26, checks formatting, runs the build and integration tests on three
platforms, and runs CodeQL in no-build mode because Tycho uses the Eclipse compiler. CodeQL
dependency inference may be incomplete. The required-checks job fails if any of these checks fail or
are skipped. To block merges, configure branch protection to require that job. CodeQL requires
GitHub code scanning to be available and enabled.

The macOS job also fails during SWT test setup on `macos-latest`; changing the runner label did not
resolve the `Invalid thread access` error. The integration tests are not an installed-Archi
end-to-end test.

The push and release workflows also build a `.archiplugin` and run a Linux startup smoke test in a
clean Archi 5.12.1 product. The smoke test stages the archive contents in `dropins` and checks OSGi
bundle discovery; it does not exercise the plugin manager, layout execution, undo/redo, upgrade or
removal.

On Linux, run the same smoke test locally with Java 21, Bash, `unzip`, Xvfb (`xvfb-run` and
`xauth`), and GNU `timeout`:

```bash
bash scripts/smoke-archiplugin.sh \
  layout-archi/target/archi-layout-0.1.0-SNAPSHOT.archiplugin \
  .archi-deps/archi/com.archimatetool.editor.product/target/products/Archi-linux.gtk.x86_64.zip
```

The optional third argument sets the startup timeout in seconds (default: 45). The test uses a
temporary product, Archi home, and workspace; it does not modify an existing Archi installation.

## Installation

A verified installable release archive is not available yet. Packaging and dependency verification
are tracked in the [distribution specification](docs/specs/distribution/SPEC.md).

Once a reviewed `.archiplugin` archive is available, the intended Archi 5.12.1 installation path is:

1. In Archi, select **Help > Manage Plug-ins...**.
2. Select **Install...** and choose the archive.
3. Restart Archi when prompted.
4. Open a diagram and look for **Diagram Layout** in its context menu.

These steps are based on the Archi 5.12.1 source and have not yet been verified with this plugin in
an installed host. Upgrade, removal, and the handling of shared dependencies also remain unverified.

## License and dependencies

The project is licensed under [MIT](LICENSE). See the
[distribution specification](docs/specs/distribution/SPEC.md) for third-party distribution
requirements.

## Releases

Run the Release workflow on `main` and select a patch, minor, or major increment. The Apache Maven
Release Plugin creates the release commit and tag, then commits the next development version to
`main`. Tycho synchronizes the OSGi bundle versions for both commits. The workflow verifies the
tagged release and publishes a source archive and the three project bundles. These bundles are not
an installable Archi plugin distribution.

Patch releases remove `-SNAPSHOT` from the current version. Minor and major releases increment the
selected version component, including when it is zero. For example, from `0.1.0-SNAPSHOT`, patch
produces `0.1.0`, minor produces `0.2.0`, and major produces `1.0.0`.

The workflow needs permission to push the version commit and tag to `main`. If branch protection
blocks the workflow token, configure `RELEASE_TOKEN` with the required bypass permission.

## Current status

The repository contains host-independent grid, star and cluster layouts, ELK layered and spanning
forest tree layouts, and an in-progress Archi integration. An initial diagram action offers all five
modes for flat diagrams, selected siblings in a narrow class of unlabeled rectangular groups, and
explicitly selected containers with bounded, unlocked subtrees. Automatic dimensions in those
subtrees require stable figure measurements. It applies bounds through Archi's undo stack. General
nesting, container resizing, and optional route recomputation are not supported yet. It preserves
existing bendpoints by default and is not ready for general use.

An installable distribution and installed-Archi end-to-end tests are not yet available. See the
[feature roadmap](docs/specs/README.md) for progress and outstanding work.
