<#
.SYNOPSIS
Builds and verifies the project against the pinned Archi 5.12.1 source.

.DESCRIPTION
Clones or reuses the pinned Archi source in .archi-deps, builds the required p2 repository,
runs the Maven reactor with the archi profile, assembles the .archiplugin archive, and checks
JaCoCo coverage unless distribution-only mode is selected.

.PARAMETER DistributionOnly
Build the distribution archive without running tests or checking JaCoCo coverage.

.EXAMPLE
pwsh -File scripts/verify-archi.ps1

.EXAMPLE
pwsh -File scripts/verify-archi.ps1 -DistributionOnly
#>
param(
    [switch] $DistributionOnly
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$source = Join-Path $root ".archi-deps" "archi"
$site = Join-Path $source "com.archimatetool.editor.product" "site" "target" "repository"
$linuxProduct = Join-Path $source "com.archimatetool.editor.product" "target" "products" "Archi-linux.gtk.x86_64.zip"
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

if (-not (Test-Path -LiteralPath (Join-Path $site "content.jar")) -or
    -not (Test-Path -LiteralPath $linuxProduct)) {
    Invoke-Maven -Arguments @("-B", "-ntp", "-f", (Join-Path $source "pom.xml"),
        "-Pproduct", "-DskipTests", "-Dmaven.resolver.validation=mild", "clean", "verify")
}
if (-not (Test-Path -LiteralPath (Join-Path $site "content.jar"))) {
    throw "The Archi p2 repository is missing: $site"
}
if (-not (Test-Path -LiteralPath $linuxProduct)) {
    throw "The Archi Linux product archive is missing: $linuxProduct"
}

$repository = [System.Uri]::new((Resolve-Path -LiteralPath $site).Path + [System.IO.Path]::DirectorySeparatorChar).AbsoluteUri
$buildArguments = @("-B", "-ntp", "-Parchi", "-Darchi.p2.repository=$repository",
    "-Dmaven.resolver.validation=mild", "-Dtycho.localArtifacts=ignore")
if ($DistributionOnly) {
    $buildArguments += @("-DskipTests", "clean", "verify")
}
else {
    $buildArguments += @("clean", "verify")
}
Invoke-Maven -Arguments $buildArguments

$version = [regex]::Match((Get-Content -LiteralPath (Join-Path $root "pom.xml") -Raw),
    '(?m)^\s*<version>([^<]+)</version>').Groups[1].Value
if (-not $version) {
    throw "The root Maven project version is missing"
}
$archiveZip = Join-Path $root "layout-archi" "target" "archi-layout-${version}-archiplugin.zip"
$archive = Join-Path $root "layout-archi" "target" "archi-layout-${version}.archiplugin"
if (-not (Test-Path -LiteralPath $archiveZip)) {
    throw "The Maven assembly did not produce an archive: $archiveZip"
}
Move-Item -LiteralPath $archiveZip -Destination $archive

if ($DistributionOnly) {
    return
}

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
