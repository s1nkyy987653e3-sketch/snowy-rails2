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

# Discover asset regressions automatically: new tests must not silently be omitted.
for test in tests/test-*.py; do
  run "$(basename "$test")" python3 -B "$test"
done
run "route math, layouts, aurora" bash tests/test-route-math.sh
run "radio distance and filtering" bash tests/test-radio-acoustics.sh
run "tv effects and speaker filter" bash tests/test-tv-effects.sh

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
