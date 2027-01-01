#!/usr/bin/env bash

# Smoke-tests an Archi Layout plugin archive in a clean Linux Archi product.
# Usage: bash scripts/smoke-archiplugin.sh PLUGIN_ARCHIVE ARCHI_PRODUCT_ARCHIVE [TIMEOUT_SECONDS]
# Requires unzip, Xvfb (including xvfb-run), and GNU timeout.

set -euo pipefail

if [[ $# -lt 2 || $# -gt 3 ]]; then
    echo "Usage: bash scripts/smoke-archiplugin.sh PLUGIN_ARCHIVE ARCHI_PRODUCT_ARCHIVE [TIMEOUT_SECONDS]" >&2
    exit 1
fi

if [[ "$(uname -s)" != "Linux" ]]; then
    echo "The distribution startup smoke test requires Linux and Xvfb" >&2
    exit 1
fi

archive="$(realpath -e -- "$1")"
product="$(realpath -e -- "$2")"
startup_timeout="${3:-45}"
if [[ ! "$startup_timeout" =~ ^[0-9]+$ ]]; then
    echo "The startup timeout must be a non-negative number of seconds" >&2
    exit 1
fi

temp_root="$(mktemp -d "${TMPDIR:-/tmp}/archi-layout-smoke-XXXXXXXX")"
trap 'rm -rf -- "$temp_root"' EXIT
install_root="$temp_root/product"
home="$temp_root/home"
workspace="$temp_root/workspace"
launch_output="$temp_root/launcher.log"
entries="$temp_root/entries"
expected_bundles=(
    org.archilayout.core
    org.archilayout.elk
    org.archilayout.archi
    org.eclipse.elk.graph
    org.eclipse.elk.core
    org.eclipse.elk.alg.common
    org.eclipse.elk.alg.layered
    org.eclipse.xtext.xbase.lib
)

mkdir -p "$install_root" "$home" "$workspace"
unzip -q "$product" -d "$install_root"
archi_home="$install_root/Archi"
launcher="$archi_home/Archi"
if [[ ! -f "$launcher" ]]; then
    echo "Archi launcher is missing from the product archive: $launcher" >&2
    exit 1
fi

unzip -Z -1 "$archive" > "$entries"
marker_found=false
while IFS= read -r entry || [[ -n "$entry" ]]; do
    if [[ "$entry" == "archi-plugin" ]]; then
        marker_found=true
    elif [[ "$entry" == */* || "$entry" == *\\* ]]; then
        echo "Unexpected nested archive entry: $entry" >&2
        exit 1
    fi
done < "$entries"
if [[ "$marker_found" != true ]]; then
    echo "The plugin archive does not contain the root archi-plugin marker" >&2
    exit 1
fi

dropins="$home/.archi/dropins"
mkdir -p "$dropins"
unzip -oq "$archive" -d "$dropins"
rm -- "$dropins/archi-plugin"
chmod +x "$launcher"

# Archi's launcher configures its OSGi state and drop-ins under Java's user.home.
printf '\n-Duser.home=%s\n' "$home" >> "$archi_home/Archi.ini"

if xvfb-run -a timeout --kill-after=5s "${startup_timeout}s" \
    "$launcher" -noSplash -consoleLog -data "$workspace" > "$launch_output" 2>&1; then
    launch_exit_code=0
else
    launch_exit_code=$?
fi
if [[ "$launch_exit_code" != 0 && "$launch_exit_code" != 124 ]]; then
    echo "Archi startup failed with exit code $launch_exit_code:" >&2
    cat "$launch_output" >&2
    exit 1
fi

workspace_log="$workspace/.metadata/.log"
if [[ -f "$workspace_log" ]]; then
    cat "$workspace_log" >> "$launch_output"
fi

bundle_info="$home/.archi/config/org.eclipse.equinox.simpleconfigurator/bundles.info"
if [[ ! -f "$bundle_info" ]]; then
    echo "Archi did not generate its OSGi bundle inventory: $bundle_info" >&2
    cat "$launch_output" >&2
    exit 1
fi
for bundle in "${expected_bundles[@]}"; do
    if ! awk -F, -v bundle="$bundle" 'tolower($1) == tolower(bundle) { found = 1 } END { exit !found }' "$bundle_info"; then
        echo "Archi did not discover the packaged bundle $bundle" >&2
        cat "$launch_output" >&2
        exit 1
    fi
done

if grep -Eiq 'Could not resolve module:[[:space:]]*(org\.archilayout\.(core|elk|archi)|org\.eclipse\.elk\.(graph|core|alg\.common|alg\.layered)|org\.eclipse\.xtext\.xbase\.lib)' "$launch_output"; then
    echo "Archi reported an unresolved bundle from the plugin archive" >&2
    cat "$launch_output" >&2
    exit 1
fi
echo "Archi discovered all packaged bundles and completed the startup smoke test."
