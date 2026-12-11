#!/usr/bin/env bash
# Run deterministic route and compatibility checks without booting a Minecraft client.
# Requires a Java 17 JDK, or JAVA plus ECJ_JAR pointing to an Eclipse batch compiler.
set -euo pipefail
cd "$(dirname "$0")/.."
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/stubs/com/snowyrails" "$tmp/stubs/net/minecraft/resources" "$tmp/stubs/org/jetbrains/annotations" "$tmp/classes"
printf '%s\n' 'package com.snowyrails; public final class SnowyRailsMod { public static final String MOD_ID = "snowyrails"; }' > "$tmp/stubs/com/snowyrails/SnowyRailsMod.java"
printf '%s\n' 'package net.minecraft.resources; public class ResourceLocation { public ResourceLocation(String a, String b) {} }' > "$tmp/stubs/net/minecraft/resources/ResourceLocation.java"
printf '%s\n' 'package org.jetbrains.annotations; public @interface Nullable {}' > "$tmp/stubs/org/jetbrains/annotations/Nullable.java"
sources=("$tmp/stubs/com/snowyrails/SnowyRailsMod.java" "$tmp/stubs/net/minecraft/resources/ResourceLocation.java" "$tmp/stubs/org/jetbrains/annotations/Nullable.java" src/main/java/com/snowyrails/world/DepotLandscape.java src/main/java/com/snowyrails/world/DepotApproachLayout.java src/main/java/com/snowyrails/world/VillageLayout.java src/main/java/com/snowyrails/world/CityLayout.java src/main/java/com/snowyrails/world/MansionFieldMath.java src/main/java/com/snowyrails/world/MansionWoodlandLayout.java src/main/java/com/snowyrails/world/RouteConstants.java src/main/java/com/snowyrails/client/AuroraMath.java tests/RouteMathTest.java tests/AuroraMathTest.java)
if [[ -n "${ECJ_JAR:-}" ]]; then
    "${JAVA:-java}" -cp "$ECJ_JAR" org.eclipse.jdt.internal.compiler.batch.Main -17 -nowarn -d "$tmp/classes" "${sources[@]}"
else
    "${JAVAC:-javac}" --release 17 -d "$tmp/classes" "${sources[@]}"
fi
"${JAVA:-java}" -cp "$tmp/classes" RouteMathTest
"${JAVA:-java}" -cp "$tmp/classes" AuroraMathTest
