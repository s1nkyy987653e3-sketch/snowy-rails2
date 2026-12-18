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
mkdir -p "$tmp/stubs/com/mojang/blaze3d/audio"
cat > "$tmp/stubs/com/mojang/blaze3d/audio/OggAudioStream.java" <<'EOF'
package com.mojang.blaze3d.audio;
import java.io.*;import java.nio.*;import javax.sound.sampled.*;
public final class OggAudioStream implements net.minecraft.client.sounds.AudioStream {
    public OggAudioStream(InputStream in)throws IOException {throw new IOException("Ogg stub: WAV tests only");}
    public AudioFormat getFormat(){return null;}
    public ByteBuffer read(int capacity)throws IOException {throw new IOException("Ogg stub");}
    public void close(){}
}
EOF
sources=("$tmp/stubs/net/minecraft/client/sounds/AudioStream.java" "$tmp/stubs/org/lwjgl/BufferUtils.java"
    src/main/java/com/snowyrails/client/audio/RadioAcousticsMath.java
    src/main/java/com/snowyrails/client/audio/RadioPcmFilter.java
    src/main/java/com/snowyrails/client/audio/FilteredRadioAudioStream.java
    "$tmp/stubs/com/mojang/blaze3d/audio/OggAudioStream.java"
    src/main/java/com/snowyrails/client/audio/CustomRadioAudioStream.java
    src/main/java/com/snowyrails/client/audio/CompletionAudioStream.java
    tests/RadioCompletionTest.java
    tests/CustomWavTest.java
    tests/RadioAcousticsTest.java)
if [[ -n "${ECJ_JAR:-}" ]]; then
    "${JAVA:-java}" -cp "$ECJ_JAR" org.eclipse.jdt.internal.compiler.batch.Main -17 -nowarn -d "$tmp/classes" "${sources[@]}"
else
    "${JAVAC:-javac}" --release 17 -d "$tmp/classes" "${sources[@]}"
fi
"${JAVA:-java}" -cp "$tmp/classes" com.snowyrails.client.audio.RadioAcousticsTest

"${JAVA:-java}" -Djava.awt.headless=true -cp "$tmp/classes" com.snowyrails.client.audio.CustomWavTest

"${JAVA:-java}" -cp "$tmp/classes" com.snowyrails.client.audio.RadioCompletionTest
