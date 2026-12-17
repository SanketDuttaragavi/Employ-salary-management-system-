#!/usr/bin/env bash
# Latency of read endpoints over real HTTP against a running server with the 10k seed.
# Usage: ./scripts/benchmark.sh [base-url]     (default http://localhost:8000)
# The first 30 requests per endpoint are warm-up (JIT compilation) and are not measured.
set -euo pipefail
BASE="${1:-http://localhost:8000}"
RUNS=30
PATHS=(
  "/api/insights/overview"
  "/api/insights/by-country"
  "/api/insights/by-job-title?country=IN"
  "/api/insights/by-job-title"
  "/api/insights/by-department"
  "/api/insights/distribution"
  "/api/employees?page=1"
  "/api/employees?search=sharma&sort=salary_usd&order=desc"
  "/api/employees?country=US&job_title=Software%20Engineer&page=5"
  "/api/meta"
)
for path in "${PATHS[@]}"; do
  for _ in $(seq 1 30); do curl -sf -o /dev/null "$BASE$path"; done
  times=$(for _ in $(seq 1 "$RUNS"); do
    curl -sf -o /dev/null -w '%{time_total}\n' "$BASE$path"
  done | sort -n)
  p50=$(echo "$times" | sed -n "$((RUNS / 2))p")
  max=$(echo "$times" | tail -1)
  awk -v p="$path" -v a="$p50" -v b="$max" \
    'BEGIN { printf "%-66s p50=%6.1fms  max=%6.1fms\n", p, a * 1000, b * 1000 }'
done
