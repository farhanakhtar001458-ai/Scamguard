#!/usr/bin/env bash
# Compiles and runs the full :detection JUnit suite locally with kotlinc + JDK,
# without Gradle/Maven (those hosts are blocked in this sandbox — see docs/DEVELOPMENT_STATUS.md).
# CI runs the identical suite through Gradle with real JUnit.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
export JAVA_HOME="${JAVA_HOME_OVERRIDE:-$ROOT/tools/jdk/jdk4py/java-runtime}"
export PATH="$JAVA_HOME/bin:$PATH"
KOTLINC="$ROOT/tools/kotlinc/node_modules/kotlin-compiler/bin/kotlinc"
OUT="$ROOT/tools/local_test/out"

rm -rf "$OUT"
mkdir -p "$OUT/stub" "$OUT/main" "$OUT/test"

echo "== [1/4] compile JUnit stub (local mirror) =="
"$KOTLINC" "$ROOT/tools/local_test/stub" -jvm-target 17 -d "$OUT/stub" -nowarn

echo "== [2/4] compile detection engine =="
"$KOTLINC" "$ROOT/detection/src/main/kotlin" -jvm-target 17 -d "$OUT/main" -nowarn

echo "== [3/4] compile detection tests + runner =="
"$KOTLINC" "$ROOT/detection/src/test/kotlin" "$ROOT/tools/local_test/runner" \
  -cp "$OUT/stub:$OUT/main" -jvm-target 17 -d "$OUT/test" -nowarn

echo "== [4/4] run tests (corpus on classpath) =="
java -cp "$OUT/stub:$OUT/main:$OUT/test:$ROOT/detection/src/test/resources:$ROOT/tools/kotlinc/node_modules/kotlin-compiler/lib/kotlin-stdlib.jar" \
  kavachcall.tools.LocalTestRunnerKt \
  com.kavachcall.detection.NormalizerTest \
  com.kavachcall.detection.MatchingTest \
  com.kavachcall.detection.ScoringGateTest \
  com.kavachcall.detection.WindowDuplicateTest \
  com.kavachcall.detection.BenignContextTest \
  com.kavachcall.detection.EdgeCaseTest \
  com.kavachcall.detection.CorpusMetricsTest
