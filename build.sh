#!/usr/bin/env bash
# Builds the Turn-based RPG into ./out using plain javac (no build tool needed).
set -euo pipefail

cd "$(dirname "$0")"

if ! command -v javac >/dev/null 2>&1; then
    echo "javac was not found on PATH. Install JDK 17 or newer first." >&2
    exit 1
fi

rm -rf out
mkdir -p out

mapfile -t sources < <(find src -name '*.java' | sort)
echo "Compiling ${#sources[@]} source files ..."
javac -encoding UTF-8 -d out "${sources[@]}"

echo "Build finished. Run the game with:"
echo "  java -cp out rpg.app.Main"
