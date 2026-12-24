Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$source = Join-Path $root ".archi-deps" "archi"
$site = Join-Path $source "com.archimatetool.editor.product" "site" "target" "repository"
$commit = "2e3c4235acce74aeeedba8026b7c721d16b0cf84"
function Invoke-Maven {
    param([string[]] $Arguments)

    & mvn @Arguments
    if ($LASTEXITCODE -ne 0) {
        throw "Maven failed with exit code $LASTEXITCODE"
    }
}

if (-not (Test-Path -LiteralPath $source)) {
    New-Item -ItemType Directory -Force -Path (Split-Path -Parent $source) | Out-Null
    & git clone --depth 1 --branch release_5.12.1 https://github.com/archimatetool/archi.git $source
    if ($LASTEXITCODE -ne 0) {
        throw "Could not clone the Archi 5.12.1 source"
    }
}

$actual = & git -C $source rev-parse HEAD
if ($LASTEXITCODE -ne 0 -or $actual -ne $commit) {
    throw "Archi source must be at commit ${commit}: $source"
}

if (-not (Test-Path -LiteralPath (Join-Path $site "content.jar"))) {
    Invoke-Maven -Arguments @("-B", "-ntp", "-f", (Join-Path $source "pom.xml"),
        "-Pproduct", "-DskipTests", "-Dmaven.resolver.validation=mild", "clean", "verify")
}
if (-not (Test-Path -LiteralPath (Join-Path $site "content.jar"))) {
    throw "The Archi p2 repository is missing: $site"
}

$repository = [System.Uri]::new((Resolve-Path -LiteralPath $site).Path + [System.IO.Path]::DirectorySeparatorChar).AbsoluteUri
Invoke-Maven -Arguments @("-B", "-ntp", "-Parchi", "-Darchi.p2.repository=$repository",
    "-Dmaven.resolver.validation=mild", "-Dtycho.localArtifacts=ignore", "clean", "verify")

$coverage = Join-Path $root "target" "jacoco.exec"
if (-not (Test-Path -LiteralPath $coverage) -or (Get-Item -LiteralPath $coverage).Length -eq 0) {
    throw "JaCoCo execution data is missing: $coverage"
}
Invoke-Maven -Arguments @("-B", "-ntp", "-Parchi", "-pl", "layout-core,layout-elk,layout-archi",
    "-Darchi.p2.repository=$repository", "-Dmaven.resolver.validation=mild",
    "-Dtycho.localArtifacts=ignore", "jacoco:report", "jacoco:check")

foreach ($module in @("layout-core", "layout-elk", "layout-archi")) {
    $sources = Join-Path $root $module "src" "main" "java"
    $report = Join-Path $root $module "target" "site" "jacoco" "jacoco.xml"
    if (-not (Test-Path -LiteralPath $report)) {
        throw "JaCoCo report is missing: $report"
    }
    [xml] $xml = Get-Content -LiteralPath $report -Raw
    $reported = @{}
    foreach ($package in $xml.SelectNodes("/report/package")) {
        foreach ($file in $package.SelectNodes("sourcefile")) {
            $reported["$($package.GetAttribute('name'))/$($file.GetAttribute('name'))"] = $true
        }
    }
    foreach ($file in Get-ChildItem -LiteralPath $sources -Filter "*.java" -Recurse -File) {
        $relative = [System.IO.Path]::GetRelativePath($sources, $file.FullName).Replace('\', '/')
        if (-not $reported.ContainsKey($relative)) {
            throw "Java source is missing from the JaCoCo report: $($file.FullName)"
        }
    }
}
