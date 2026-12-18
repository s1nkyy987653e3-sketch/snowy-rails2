#!/usr/bin/env bash
# Exercise the pure TV picture maths on a plain JVM (no Minecraft, no AWT).
# Uses ECJ when available (the sandbox ships one), otherwise javac.
set -euo pipefail
cd "$(dirname "$0")/.."
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/classes"
sources=(
    src/main/java/com/snowyrails/client/tv/TvEffectMath.java
    src/main/java/com/snowyrails/client/audio/TvPcmFilter.java
    src/main/java/com/snowyrails/client/tv/TvYuvConverter.java
    tests/TvEffectTest.java
)
if [[ -n "${ECJ_JAR:-}" ]]; then
    "${JAVA:-java}" -cp "$ECJ_JAR" org.eclipse.jdt.internal.compiler.batch.Main -17 -nowarn -d "$tmp/classes" "${sources[@]}"
else
    "${JAVAC:-javac}" --release 17 -d "$tmp/classes" "${sources[@]}"
fi
"${JAVA:-java}" -cp "$tmp/classes" TvEffectTest
