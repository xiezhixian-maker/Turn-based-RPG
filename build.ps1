# Builds the Turn-based RPG into ./out using plain javac (no build tool needed).
$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$srcDir = Join-Path $root "src"
$outDir = Join-Path $root "out"

if (-not (Get-Command javac -ErrorAction SilentlyContinue)) {
    Write-Error "javac was not found on PATH. Install JDK 17 or newer first."
}

if (Test-Path $outDir) {
    Remove-Item -Recurse -Force $outDir
}
New-Item -ItemType Directory -Path $outDir | Out-Null

$sources = Get-ChildItem -Path $srcDir -Recurse -Filter *.java | ForEach-Object { $_.FullName }
Write-Host ("Compiling " + $sources.Count + " source files ...")
javac -encoding UTF-8 -d $outDir $sources
if ($LASTEXITCODE -ne 0) {
    Write-Error "Compilation failed."
}

Write-Host "Build finished. Run the game with:"
Write-Host "  java -cp out rpg.app.Main"
