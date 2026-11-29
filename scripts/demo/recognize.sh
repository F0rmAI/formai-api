#!/usr/bin/env bash
# Simulates the mobile scan: signs in as the demo client and sends each JPEG to
# POST /recognition-attempts, exactly as the app does after taking or picking a photo.
#
# Usage:
#   scripts/demo/recognize.sh <photo.jpg> [more photos...]
# Environment (optional): API_URL, CLIENT_EMAIL, DEMO_PASSWORD (same defaults as demo-setup.sh).

set -euo pipefail

API_URL=${API_URL:-http://localhost:8080/api/v1}
CLIENT_EMAIL=${CLIENT_EMAIL:-cliente@formai.demo}
DEMO_PASSWORD=${DEMO_PASSWORD:-FormAI-Demo-2026}
JAR="$(mktemp)"
trap 'rm -f "$JAR"' EXIT

curl -sS -f -o /dev/null -c "$JAR" -H 'Content-Type: application/json' -X POST "$API_URL/authentication/sign-in" \
  --data "$(jq -nc --arg e "$CLIENT_EMAIL" --arg p "$DEMO_PASSWORD" '{email:$e,password:$p,application:"MOBILE_APP"}')"

for photo in "$@"; do
  curl -sS -f -b "$JAR" -X POST "$API_URL/recognition-attempts?reuseAuthorized=false" \
    -F "photo=@$photo;type=image/jpeg" |
    jq -r --arg f "$photo" '"\($f | split("/") | .[-2:] | join("/")): \(.result) → \(.machineName // "-") (\((.confidence // 0) * 100 | floor) %) | top-3: \([.candidates[] | "\(.machineName) \((.confidence * 100) | floor) %"] | join(", "))"'
done
