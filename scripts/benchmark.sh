#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${1:-http://localhost:8080}"
REQUESTS="${REQUESTS:-120}"
CONCURRENCY="${CONCURRENCY:-12}"
DB_MS="${DB_MS:-40}"
ORDER_MS="${ORDER_MS:-80}"
RECEIPT_MS="${RECEIPT_MS:-20}"

if ! command -v curl >/dev/null 2>&1; then
  echo "curl is required"
  exit 1
fi

if ! command -v awk >/dev/null 2>&1; then
  echo "awk is required"
  exit 1
fi

run_case() {
  local label="$1"
  local path="$2"
  local tmp
  local sorted
  local avg_s
  local approx_rps

  tmp="$(mktemp)"
  sorted="$(mktemp)"

  echo ""
  echo "== ${label} =="
  echo "target: ${BASE_URL}${path}"
  echo "requests=${REQUESTS} concurrency=${CONCURRENCY}"

  seq "${REQUESTS}" | xargs -I{} -P "${CONCURRENCY}" \
    sh -c "curl -s -o /dev/null -w '%{time_total}\n' '${BASE_URL}${path}'" > "${tmp}"

  sort -n "${tmp}" > "${sorted}"

  avg_s="$(awk '{ sum += $1 } END { if (NR == 0) { print 0 } else { print sum / NR } }' "${sorted}")"
  approx_rps="$(awk -v c="${CONCURRENCY}" -v avg="${avg_s}" 'BEGIN { if (avg == 0) { print 0 } else { print c / avg } }')"

  awk -v avg="${avg_s}" -v rps="${approx_rps}" '
    {
      values[NR] = $1
    }
    END {
      if (NR == 0) {
        print "no measurements"
        exit 1
      }
      p95 = int((NR * 95 + 99) / 100)
      if (p95 < 1) {
        p95 = 1
      }
      printf "avg=%.2f ms\n", avg * 1000
      printf "p95=%.2f ms\n", values[p95] * 1000
      printf "max=%.2f ms\n", values[NR] * 1000
      printf "approx_throughput=%.2f req/s\n", rps
    }
  ' "${sorted}"

  rm -f "${tmp}" "${sorted}"
}

run_case "blocking receipt chain" "/bench/blocking/receipt/42?dbMs=${DB_MS}&orderMs=${ORDER_MS}&receiptMs=${RECEIPT_MS}"
run_case "reactive receipt chain" "/bench/reactive/receipt/42?dbMs=${DB_MS}&orderMs=${ORDER_MS}&receiptMs=${RECEIPT_MS}"

echo ""
echo "Single request fanout comparison (server-side elapsedMs):"
curl -s "${BASE_URL}/bench/blocking/fanout?orders=20&perOrderMs=15"
echo ""
curl -s "${BASE_URL}/bench/reactive/fanout?orders=20&perOrderMs=15"
echo ""
