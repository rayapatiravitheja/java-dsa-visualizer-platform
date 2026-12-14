#!/usr/bin/env bash
set -euo pipefail

# AlgoViz Java — Live Deployment Smoke Test Suite
# Usage: ./scripts/smoke-test.sh [BASE_URL]
# Example: ./scripts/smoke-test.sh https://algoviz.example.com

BASE_URL="${1:-http://localhost}"
BASE_URL="${BASE_URL%/}"
SUFFIX="$(date +%s)"
SMOKE_USER="smoke_${SUFFIX}"
SMOKE_EMAIL="smoke_${SUFFIX}@algoviz.local"
SMOKE_PASS="SmokePass123!"

json_extract() {
  local json="$1"
  local field="$2"
  if command -v python3 >/dev/null 2>&1; then
    python3 -c 'import json,sys; d=json.loads(sys.argv[1]); print(d.get(sys.argv[2], ""))' "${json}" "${field}"
  elif command -v jq >/dev/null 2>&1; then
    printf '%s' "${json}" | jq -r ".${field} // empty"
  else
    printf '%s' "${json}" | sed -nE "s/.*\"${field}\"[[:space:]]*:[[:space:]]*\"([^\"]*)\".*/\1/p" | head -n 1
  fi
}

echo "=== AlgoViz Java Smoke Test against ${BASE_URL} ==="

echo "[1/6] Checking public application health endpoint..."
HEALTH_BODY="$(curl -fsS "${BASE_URL}/api/v1/health")"
echo "${HEALTH_BODY}" | grep -q '"status"[[:space:]]*:[[:space:]]*"UP"'

echo "[2/6] Checking Spring Actuator probe & production detail redaction..."
ACTUATOR_BODY="$(curl -fsS "${BASE_URL}/actuator/health")"
echo "${ACTUATOR_BODY}" | grep -q '"UP"'
if echo "${ACTUATOR_BODY}" | grep -q '"components"'; then
  echo "ERROR: /actuator/health leaked detailed components in prod profile!" >&2
  exit 1
fi

echo "[3/6] Verifying student registration & JWT authentication..."
REG_STATUS="$(curl -sS -o /dev/null -w '%{http_code}' -X POST "${BASE_URL}/api/v1/auth/register" \
  -H 'Content-Type: application/json' \
  -d "{\"email\":\"${SMOKE_EMAIL}\",\"username\":\"${SMOKE_USER}\",\"displayName\":\"Smoke Runner\",\"password\":\"${SMOKE_PASS}\"}")"
if [[ "${REG_STATUS}" != "201" ]]; then
  echo "ERROR: Expected HTTP 201 from register, got ${REG_STATUS}" >&2
  exit 1
fi

LOGIN_BODY="$(curl -fsS -X POST "${BASE_URL}/api/v1/auth/login" \
  -H 'Content-Type: application/json' \
  -d "{\"identifier\":\"${SMOKE_EMAIL}\",\"password\":\"${SMOKE_PASS}\"}")"
ACCESS_TOKEN="$(json_extract "${LOGIN_BODY}" "accessToken")"
if [[ -z "${ACCESS_TOKEN}" ]]; then
  echo "ERROR: Failed to extract accessToken from login response." >&2
  exit 1
fi

echo "[4/6] Checking seeded curriculum & RBAC protection..."
COURSES_BODY="$(curl -fsS "${BASE_URL}/api/v1/courses" -H "Authorization: Bearer ${ACCESS_TOKEN}")"
echo "${COURSES_BODY}" | grep -q 'java-dsa-foundations'

ADMIN_STATUS="$(curl -sS -o /dev/null -w '%{http_code}' "${BASE_URL}/api/v1/admin/users" \
  -H "Authorization: Bearer ${ACCESS_TOKEN}")"
if [[ "${ADMIN_STATUS}" != "403" ]]; then
  echo "ERROR: RBAC check failed — student received HTTP ${ADMIN_STATUS} on /api/v1/admin/users" >&2
  exit 1
fi

echo "[5/6] Verifying Bubble Sort trace engine..."
TRACE_BODY="$(curl -fsS -X POST "${BASE_URL}/api/v1/algorithms/bubble-sort/trace" \
  -H "Authorization: Bearer ${ACCESS_TOKEN}" \
  -H 'Content-Type: application/json' \
  -d '{"arrayInput":[5,1,4,2]}')"
echo "${TRACE_BODY}" | grep -q '"operationType"[[:space:]]*:[[:space:]]*"DONE"'

echo "[6/6] Verifying isolated Java 21 sandbox execution..."
SUBMIT_BODY="$(curl -fsS -X POST "${BASE_URL}/api/v1/executions" \
  -H "Authorization: Bearer ${ACCESS_TOKEN}" \
  -H 'Content-Type: application/json' \
  -d '{"sourceCode":"public class Main { public static void main(String[] args) { System.out.println(\"SMOKE_OK\"); } }","stdinPayload":""}')"
JOB_ID="$(json_extract "${SUBMIT_BODY}" "jobId")"
if [[ -z "${JOB_ID}" ]]; then
  echo "ERROR: Sandbox submission did not return jobId." >&2
  exit 1
fi

FINAL_STATUS=""
for _ in $(seq 1 20); do
  JOB_BODY="$(curl -fsS "${BASE_URL}/api/v1/executions/${JOB_ID}" \
    -H "Authorization: Bearer ${ACCESS_TOKEN}")"
  FINAL_STATUS="$(json_extract "${JOB_BODY}" "status")"
  if [[ "${FINAL_STATUS}" == "COMPLETED" ]]; then
    echo "${JOB_BODY}" | grep -q 'SMOKE_OK'
    echo "Sandbox job ${JOB_ID} succeeded with stdout SMOKE_OK."
    echo "=== ALL 6 SMOKE CHECKS PASSED ==="
    exit 0
  elif [[ "${FINAL_STATUS}" == "COMPILE_ERROR" || "${FINAL_STATUS}" == "WRONG_ANSWER" || "${FINAL_STATUS}" == "RUNTIME_ERROR" || "${FINAL_STATUS}" == "TIMEOUT" || "${FINAL_STATUS}" == "SECURITY_VIOLATION" ]]; then
    echo "ERROR: Sandbox smoke job terminated with status=${FINAL_STATUS}: ${JOB_BODY}" >&2
    exit 1
  fi
  sleep 1
done

echo "ERROR: Sandbox smoke job ${JOB_ID} timed out waiting for terminal status (last=${FINAL_STATUS})." >&2
exit 1
