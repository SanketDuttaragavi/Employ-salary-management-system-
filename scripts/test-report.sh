#!/usr/bin/env bash
# Runs every test suite with machine-readable output, then writes docs/TEST_REPORT.md.
# Usage (from the repo root): ./scripts/test-report.sh
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$ROOT/reports"
rm -rf "$OUT" && mkdir -p "$OUT"

echo "▶ Backend: spotless + tests + JaCoCo"
(cd "$ROOT/backend" && ./mvnw -q -B spotless:check verify)

echo "▶ Frontend: lint + tests + coverage"
(cd "$ROOT/frontend" && npm run -s lint && npx vitest run \
  --reporter=default --reporter=json --outputFile="$OUT/vitest.json" \
  --coverage --coverage.include='src/**' --coverage.exclude='src/test/**' \
  --coverage.exclude='**/*.test.*' --coverage.exclude='src/main.tsx' --coverage.reporter=json-summary \
  --coverage.reportsDirectory="$OUT/frontend-coverage")

echo "▶ Writing docs/TEST_REPORT.md"
node "$ROOT/scripts/test-report.mjs" "$ROOT" "$OUT"
