#!/usr/bin/env bash

# Verifies the project against the pinned Archi 5.12.1 source.
#
# The script clones or reuses the Archi source under .archi-deps, builds its p2 repository,
# runs the Maven reactor with the archi profile, and checks JaCoCo source coverage.
#
# Usage: bash scripts/verify-archi.sh [--distribution-only]

set -euo pipefail

# Distribution-only builds the plugin without running tests or coverage checks.
distribution_only=false
if [[ $# -gt 1 ]]; then
    printf 'Usage: bash scripts/verify-archi.sh [--distribution-only]\n' >&2
    exit 1
fi
if [[ $# -eq 1 && "$1" == "--distribution-only" ]]; then
    distribution_only=true
elif [[ $# -eq 1 ]]; then
    printf 'Usage: bash scripts/verify-archi.sh [--distribution-only]\n' >&2
    exit 1
fi

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
source="$root/.archi-deps/archi"
site="$source/com.archimatetool.editor.product/site/target/repository"
linux_product="$source/com.archimatetool.editor.product/target/products/Archi-linux.gtk.x86_64.zip"
# Pin the source as well as the release branch to keep the target platform reproducible.
commit="2e3c4235acce74aeeedba8026b7c721d16b0cf84"

# Run Maven with the supplied arguments and propagate its exit status.
invoke_maven() {
    mvn "$@"
}

# Reuse the local Archi checkout only if it matches the pinned commit.
if [[ ! -d "$source" ]]; then
    mkdir -p "$(dirname "$source")"
    git clone --depth 1 --branch release_5.12.1 \
        https://github.com/archimatetool/archi.git "$source"
fi

actual="$(git -C "$source" rev-parse HEAD)"
if [[ "$actual" != "$commit" ]]; then
    printf 'Archi source must be at commit %s: %s\n' "$commit" "$source" >&2
    exit 1
fi

# Build the p2 repository and Linux product if either required artifact is missing.
if [[ ! -f "$site/content.jar" || ! -f "$linux_product" ]]; then
    invoke_maven -B -ntp -f "$source/pom.xml" \
        -Pproduct -DskipTests -Dmaven.resolver.validation=mild clean verify
fi

if [[ ! -f "$site/content.jar" ]]; then
    printf 'The Archi p2 repository is missing: %s\n' "$site" >&2
    exit 1
fi
if [[ ! -f "$linux_product" ]]; then
    printf 'The Archi Linux product archive is missing: %s\n' "$linux_product" >&2
    exit 1
fi

# Maven needs a file URI; convert Cygwin paths to Windows paths when available.
if command -v cygpath >/dev/null 2>&1; then
    repository_path="$(cygpath -m "$site")"
    repository="file:///$repository_path"
else
    repository_path="$site"
    repository="file://$repository_path"
fi

# Use the local Archi target platform and ignore artifacts from the local Tycho cache.
build_arguments=(-B -ntp -Parchi "-Darchi.p2.repository=$repository"
    -Dmaven.resolver.validation=mild -Dtycho.localArtifacts=ignore)
if [[ "$distribution_only" == true ]]; then
    build_arguments+=(-DskipTests clean verify)
else
    build_arguments+=(clean verify)
fi
invoke_maven "${build_arguments[@]}"

# Rename the Maven assembly to the extension expected by Archi.
version="$(sed -n '/<project/{n;p;}' "$root/pom.xml" | sed -n 's:.*<version>\([^<]*\)</version>.*:\1:p' | head -n 1)"
if [[ -z "$version" ]]; then
    version="$(awk -F '[<>]' '/<version>/{print $3; exit}' "$root/pom.xml")"
fi
archive_zip="$root/layout-archi/target/archi-layout-$version-archiplugin.zip"
archive="$root/layout-archi/target/archi-layout-$version.archiplugin"
if [[ ! -f "$archive_zip" ]]; then
    printf 'The Maven assembly did not produce an archive: %s\n' "$archive_zip" >&2
    exit 1
fi
mv -f "$archive_zip" "$archive"

if [[ "$distribution_only" == true ]]; then
    exit 0
fi

# Generate reports and enforce the JaCoCo coverage rules for production modules.
coverage="$root/target/jacoco.exec"
if [[ ! -f "$coverage" ]] || [[ ! -s "$coverage" ]]; then
    printf 'JaCoCo execution data is missing: %s\n' "$coverage" >&2
    exit 1
fi

invoke_maven -B -ntp -Parchi -pl layout-core,layout-elk,layout-archi \
    "-Darchi.p2.repository=$repository" -Dmaven.resolver.validation=mild \
    -Dtycho.localArtifacts=ignore jacoco:report jacoco:check

# Verify that the coverage reports include every Java source, including uncovered files.
for module in layout-core layout-elk layout-archi; do
    sources="$root/$module/src/main/java"
    report="$root/$module/target/site/jacoco/jacoco.xml"
    if [[ ! -f "$report" ]]; then
        printf 'JaCoCo report is missing: %s\n' "$report" >&2
        exit 1
    fi

    while IFS= read -r -d '' source_file; do
        relative="${source_file#"$sources"/}"
        relative="${relative//\\//}"
        # JaCoCo emits compact XML, so split on tag starts instead of relying on line breaks.
        if ! awk -v wanted="$relative" '
            BEGIN { RS = "<" }
            /^package name="/ {
                package = $0
                sub(/^package name="/, "", package)
                sub(/".*$/, "", package)
            }
            /^sourcefile name="/ {
                source = $0
                sub(/^sourcefile name="/, "", source)
                sub(/".*$/, "", source)
                path = package == "" ? source : package "/" source
                if (path == wanted) {
                    found = 1
                }
            }
            END { exit !found }
        ' "$report"; then
            printf 'Java source is missing from the JaCoCo report: %s\n' "$source_file" >&2
            exit 1
        fi
    done < <(find "$sources" -type f -name '*.java' -print0)
done
