#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
fixture="$(mktemp -d "${TMPDIR:-/tmp}/verify-archi-test.XXXXXXXX")"
trap 'rm -rf -- "$fixture"' EXIT

mkdir -p "$fixture/scripts" "$fixture/bin"
cp "$root/scripts/verify-archi.sh" "$root/scripts/VerifyJacocoSources.java" "$fixture/scripts/"
site="$fixture/.archi-deps/archi/com.archimatetool.editor.product"
mkdir -p "$site/site/target/repository" "$site/target/products"
touch "$site/site/target/repository/content.jar" "$site/target/products/Archi-linux.gtk.x86_64.zip"
printf '<project>\n<version>1.0</version>\n</project>\n' > "$fixture/pom.xml"

cat > "$fixture/bin/git" <<'EOF'
#!/usr/bin/env bash
printf '%s\n' 2e3c4235acce74aeeedba8026b7c721d16b0cf84
EOF
cat > "$fixture/bin/mvn" <<'EOF'
#!/usr/bin/env bash
mkdir -p "$FIXTURE/layout-archi/target" "$FIXTURE/target"
touch "$FIXTURE/layout-archi/target/archi-layout-1.0-archiplugin.zip"
printf 'coverage' > "$FIXTURE/target/jacoco.exec"
EOF
chmod +x "$fixture/bin/git" "$fixture/bin/mvn"

for module in layout-core layout-elk layout-archi; do
    sources="$fixture/$module/src/main/java"
    mkdir -p "$sources/org/example" "$sources/org/other" "$fixture/$module/target/site/jacoco"
    touch "$sources/org/example/First.java" "$sources/org/example/Second.java"
    touch "$sources/org/other/Third.java" "$sources/org/example/First & Second.java" "$sources/Default.java"
    printf '%s\n' '<?xml version="1.0"?><!DOCTYPE report SYSTEM "http://127.0.0.1:9/report.dtd"><report name="test"><package name="org/example"><sourcefile name="First.java"/><sourcefile name="Second.java"/><sourcefile name="First &amp; Second.java"/></package><package name="org/other"><sourcefile name="Third.java"/></package><package name=""><sourcefile name="Default.java"/></package></report>' \
        > "$fixture/$module/target/site/jacoco/jacoco.xml"
done

export FIXTURE="$fixture" PATH="$fixture/bin:$PATH"
bash "$fixture/scripts/verify-archi.sh"

touch "$fixture/layout-core/src/main/java/org/other/First.java"
if bash "$fixture/scripts/verify-archi.sh" > "$fixture/output" 2>&1; then
    printf 'Verification accepted a source missing from the JaCoCo report\n' >&2
    exit 1
fi
if ! grep -Fq 'Java source is missing from the JaCoCo report:' "$fixture/output" \
    || ! grep -Eq 'org[/\\]other[/\\]First.java' "$fixture/output"; then
    cat "$fixture/output" >&2
    exit 1
fi
rm "$fixture/layout-core/src/main/java/org/other/First.java"

report="$fixture/layout-core/target/site/jacoco/jacoco.xml"
sed 's:</report>::' "$report" > "$fixture/malformed.xml"
mv "$fixture/malformed.xml" "$report"
if bash "$fixture/scripts/verify-archi.sh" > "$fixture/output" 2>&1; then
    printf 'Verification accepted a malformed JaCoCo report\n' >&2
    exit 1
fi
if ! grep -Fq 'JaCoCo report' "$fixture/output"; then
    cat "$fixture/output" >&2
    exit 1
fi
printf 'JaCoCo source verification tests passed\n'
