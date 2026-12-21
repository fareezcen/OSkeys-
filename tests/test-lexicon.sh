#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
temp="$(mktemp -d)"
trap 'rm -rf "$temp"' EXIT
javac -d "$temp" app/src/main/java/id/oskeys/keyboard/Lexicon.java tests/LexiconTest.java
java -cp "$temp" id.oskeys.keyboard.LexiconTest
