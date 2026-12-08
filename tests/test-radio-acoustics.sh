#!/usr/bin/env bash
# Exercise real radio DSP/stream code without Minecraft, LWJGL or an audio device.
set -euo pipefail
cd "$(dirname "$0")/.."
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/stubs/net/minecraft/client/sounds" "$tmp/stubs/org/lwjgl" "$tmp/classes"
cat > "$tmp/stubs/net/minecraft/client/sounds/AudioStream.java" <<'EOF'
package net.minecraft.client.sounds;
import java.io.Closeable;
import java.io.IOException;
import java.nio.ByteBuffer;
import javax.sound.sampled.AudioFormat;
public interface AudioStream extends Closeable {
    AudioFormat getFormat();
    ByteBuffer read(int capacity) throws IOException;
}
EOF
cat > "$tmp/stubs/org/lwjgl/BufferUtils.java" <<'EOF'
package org.lwjgl;
import java.nio.ByteBuffer;
public final class BufferUtils {
    public static ByteBuffer createByteBuffer(int bytes) { return ByteBuffer.allocateDirect(bytes); }
}
EOF
sources=("$tmp/stubs/net/minecraft/client/sounds/AudioStream.java" "$tmp/stubs/org/lwjgl/BufferUtils.java"
    src/main/java/com/snowyrails/client/audio/RadioAcousticsMath.java
    src/main/java/com/snowyrails/client/audio/RadioPcmFilter.java
    src/main/java/com/snowyrails/client/audio/FilteredRadioAudioStream.java
    tests/RadioAcousticsTest.java)
if [[ -n "${ECJ_JAR:-}" ]]; then
    "${JAVA:-java}" -cp "$ECJ_JAR" org.eclipse.jdt.internal.compiler.batch.Main -17 -nowarn -d "$tmp/classes" "${sources[@]}"
else
    "${JAVAC:-javac}" --release 17 -d "$tmp/classes" "${sources[@]}"
fi
"${JAVA:-java}" -cp "$tmp/classes" com.snowyrails.client.audio.RadioAcousticsTest
