#!/usr/bin/env bash

# Verifies the project against the pinned Archi 5.12.1 source.
#
# Usage: bash scripts/verify-archi.sh
# The script clones or reuses the Archi source under .archi-deps, builds its p2 repository,
# runs the Maven reactor with the archi profile, and checks JaCoCo source coverage.

set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
source="$root/.archi-deps/archi"
site="$source/com.archimatetool.editor.product/site/target/repository"
commit="2e3c4235acce74aeeedba8026b7c721d16b0cf84"

invoke_maven() {
    mvn "$@"
}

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

if [[ ! -f "$site/content.jar" ]]; then
    invoke_maven -B -ntp -f "$source/pom.xml" \
        -Pproduct -DskipTests -Dmaven.resolver.validation=mild clean verify
fi

if [[ ! -f "$site/content.jar" ]]; then
    printf 'The Archi p2 repository is missing: %s\n' "$site" >&2
    exit 1
fi

if command -v cygpath >/dev/null 2>&1; then
    repository_path="$(cygpath -m "$site")"
else
    repository_path="$site"
fi
repository="file:///$repository_path"

invoke_maven -B -ntp -Parchi "-Darchi.p2.repository=$repository" \
    -Dmaven.resolver.validation=mild -Dtycho.localArtifacts=ignore clean verify

coverage="$root/target/jacoco.exec"
if [[ ! -f "$coverage" ]] || [[ ! -s "$coverage" ]]; then
    printf 'JaCoCo execution data is missing: %s\n' "$coverage" >&2
    exit 1
fi

invoke_maven -B -ntp -Parchi -pl layout-core,layout-elk,layout-archi \
    "-Darchi.p2.repository=$repository" -Dmaven.resolver.validation=mild \
    -Dtycho.localArtifacts=ignore jacoco:report jacoco:check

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
        if ! awk '
            /<package name="/ {
                package = $0
                sub(/^.*<package name="/, "", package)
                sub(/".*$/, "", package)
            }
            /<sourcefile name="/ {
                source = $0
                sub(/^.*<sourcefile name="/, "", source)
                sub(/".*$/, "", source)
                print package "/" source
            }
        ' "$report" | grep -Fqx "$relative"; then
            printf 'Java source is missing from the JaCoCo report: %s\n' "$source_file" >&2
            exit 1
        fi
    done < <(find "$sources" -type f -name '*.java' -print0)
done
