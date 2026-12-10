#!/usr/bin/env bash
# Быстрые проверки без сети и без Gradle.
#
# Зачем: в песочнице Arena нет доступа к services.gradle.org и
# maven.minecraftforge.net, поэтому ./gradlew build там не запускается.
# Полную сборку делает GitHub Actions — там сеть есть.
#
# Этот скрипт гоняет всё, что можно проверить локально офлайн.
# Запуск: bash tests/quick-check.sh
set -uo pipefail
cd "$(dirname "$0")/.." || exit 1

fail=0
skip=0
run() {
  name="$1"; shift
  printf '%-46s' "$name"
  if out="$("$@" 2>&1)"; then
    echo "OK"
    return
  fi
  # Тесты, которым нужен javac, в песочнице без JDK не считаются падением:
  # их всё равно прогоняет CI на раннере с JDK 17.
  if printf '%s' "$out" | grep -q 'javac: command not found\|JAVAC: command not found\|org.eclipse.jdt.internal.compiler.batch.Main'; then
    echo "SKIP (нет javac — прогонит CI)"
    skip=$((skip + 1))
    return
  fi
  echo "FAIL"
  printf '%s\n' "$out" | tail -n 15 | sed 's/^/    /'
  fail=1
}

run "route math, layouts, aurora"      bash tests/test-route-math.sh
run "frost texture visibility"         python3 tests/test-frost-textures.py
run "station one models and textures"  python3 tests/test-station-one-assets.py
run "station two models and textures"  python3 tests/test-station-two-assets.py
run "abandoned rural assets and stock" python3 tests/test-rural-assets.py
run "station three models and textures" python3 tests/test-station-three-assets.py
run "yeti boss artwork and UV atlas"    python3 tests/test-yeti-assets.py
run "radio distance and filtering"     bash tests/test-radio-acoustics.sh
run "tv effects and speaker filter"    bash tests/test-tv-effects.sh
run "tv models, sounds and lang"       python3 tests/test-tv-assets.py
run "northern depot furniture and audio" python3 tests/test-depot-assets.py
run "Dubles notes and currency loot" python3 tests/test-currency-assets.py
run "automatic rifle model and recipe" python3 tests/test-automatic-rifle-assets.py

echo
if [ "$skip" -ne 0 ]; then
  echo "Пропущено из-за отсутствия javac: $skip. Это не падение, но эти тесты
здесь не проверены — их прогонит CI. Если менял Java-код, дождись зелёного CI."
  echo
fi
if [ "$fail" -ne 0 ]; then
  echo "Есть падения. Пушить НЕЛЬЗЯ, чини."
  exit 1
fi
echo "Быстрые проверки зелёные. Можно пушить: полную сборку сделает CI."
echo "Если ./gradlew build локально не запускается (нет сети/JDK) — это НЕ блокер."
