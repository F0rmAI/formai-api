#!/usr/bin/env bash
# Prepares a local FormAI demo against a running API:
#   1. an administrator, a trainer and one active client (credentials printed at the end);
#   2. the 5 recognizable machines with reference photos, usage guide and animation, published;
#   3. each global machine exercise linked to its machine;
#   4. the recognition model version registered and activated.
#
# It is idempotent: existing accounts, published machines and the active version are reused.
#
# Usage:
#   scripts/demo/demo-setup.sh <assets dir from make_animations.py> <model version dir> [version number]
#
# The model version dir holds model.onnx, labels.json and metrics.json; it is copied to
# ${FORMAI_RECOGNITION_MODELS_DIR:-var/models}/v<number>/ before registering it.
# Environment (all optional): API_URL, ADMIN_EMAIL, TRAINER_EMAIL, CLIENT_EMAIL, DEMO_PASSWORD.
# Demo credentials only: never reuse them outside a local or academic demo.

set -euo pipefail

ASSETS_DIR=${1:?assets dir required}
MODEL_SRC=${2:?model version dir required}
VERSION=${3:-4}
API_URL=${API_URL:-http://localhost:8080/api/v1}
ADMIN_EMAIL=${ADMIN_EMAIL:-admin@formai.demo}
TRAINER_EMAIL=${TRAINER_EMAIL:-entrenador@formai.demo}
CLIENT_EMAIL=${CLIENT_EMAIL:-cliente@formai.demo}
DEMO_PASSWORD=${DEMO_PASSWORD:-FormAI-Demo-2026}
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACHINES_JSON="$ROOT/scripts/demo/machines.json"
JARS="$(mktemp -d)"
trap 'rm -rf "$JARS"' EXIT

# Loads DB_* settings from .env so psql reaches the compose database.
set -a; [ -f "$ROOT/.env" ] && . "$ROOT/.env"; set +a

log() { printf '› %s\n' "$*"; }

# Sends a JSON request with a role's cookie jar; prints the body, fails on HTTP >= 400 unless allowed.
call() {
  local jar=$1 method=$2 path=$3 body=${4:-} allow=${5:-}
  local out status
  out=$(mktemp)
  status=$(curl -sS -o "$out" -w '%{http_code}' -X "$method" "$API_URL$path" \
    -b "$JARS/$jar" -c "$JARS/$jar" -H 'Content-Type: application/json' \
    ${body:+--data "$body"})
  if [ "$status" -ge 400 ] && [[ " $allow " != *" $status "* ]]; then
    echo "✗ $method $path → $status: $(cat "$out")" >&2
    rm -f "$out"
    exit 1
  fi
  cat "$out"
  rm -f "$out"
}

sign_up() { call none POST /authentication/sign-up "$(jq -nc --arg n "$1" --arg e "$2" --arg p "$DEMO_PASSWORD" '{fullName:$n,email:$e,password:$p}')" 409 >/dev/null; }
sign_in() { call "$1" POST /authentication/sign-in "$(jq -nc --arg e "$2" --arg p "$DEMO_PASSWORD" --arg a "$3" '{email:$e,password:$p,application:$a}')" >/dev/null; }

log "Administrator $ADMIN_EMAIL"
sign_up "Administración FormAI" "$ADMIN_EMAIL"
docker compose -f "$ROOT/docker-compose.yml" exec -T postgres psql -q -U "${DB_USER:-quedena}" -d "${DB_NAME:-formai_db}" -c \
  "INSERT INTO iam.user_roles (user_id, role) SELECT id, 'ADMINISTRATOR' FROM iam.users WHERE email = '$ADMIN_EMAIL' ON CONFLICT DO NOTHING;" >/dev/null
sign_in admin "$ADMIN_EMAIL" WEB_PLATFORM

published=$(call admin GET '/machines?status=PUBLISHED')
count=$(jq 'length' "$MACHINES_JSON")
for index in $(seq 0 $((count - 1))); do
  machine=$(jq -c ".[$index]" "$MACHINES_JSON")
  slug=$(jq -r '.slug' <<<"$machine")
  name=$(jq -r '.name' <<<"$machine")
  id=$(jq -r --arg n "$name" '(if type == "array" then . else .content end) | map(select(.name == $n)) | .[0].id // empty' <<<"$published")
  if [ -z "$id" ]; then
    seconds=$(jq -r '.seconds' "$ASSETS_DIR/$slug/animation.json")
    payload=$(jq -c --argjson s "$seconds" '{name, muscleGroup, animationSeconds: $s, keySteps, commonMistakes}' <<<"$machine")
    photos=()
    for photo in "$ASSETS_DIR/$slug"/reference/*.jpg; do photos+=(-F "referencePhotos=@$photo;type=image/jpeg"); done
    id=$(curl -sS -f -b "$JARS/admin" -c "$JARS/admin" -X POST "$API_URL/machines" \
      -F "machine=$payload;type=application/json" "${photos[@]}" \
      -F "animation=@$ASSETS_DIR/$slug/animation.mp4;type=video/mp4" | jq -r '.id')
    call admin POST "/machines/$id/publications" >/dev/null
    log "Published $name"
  else
    log "Already published $name"
  fi
  exercise=$(jq -r '.globalExerciseId' <<<"$machine")
  call admin PUT "/exercises/$exercise/machine-link" "$(jq -nc --arg m "$id" '{machineId:$m}')" >/dev/null
done

MODELS_DIR=${FORMAI_RECOGNITION_MODELS_DIR:-$ROOT/${FORMAI_FILES_ROOT:-var}/models}
mkdir -p "$MODELS_DIR/v$VERSION"
cp "$MODEL_SRC/model.onnx" "$MODEL_SRC/labels.json" "$MODELS_DIR/v$VERSION/"
MODEL_ID=00000000-0000-0000-0000-000000000001
top1=$(jq '.top1' "$MODEL_SRC/metrics.json")
top3=$(jq '.top3' "$MODEL_SRC/metrics.json")
trained=$(date -u -r "$MODEL_SRC/model.onnx" +%Y-%m-%dT%H:%M:%SZ)
call admin POST "/recognition-models/$MODEL_ID/versions" \
  "$(jq -nc --argjson v "$VERSION" --argjson t1 "$top1" --argjson t3 "$top3" --arg at "$trained" '{number:$v,topOneAccuracy:$t1,topThreeAccuracy:$t3,trainedAt:$at}')" "409 422" >/dev/null
call admin POST "/recognition-models/$MODEL_ID/activations" "{\"versionNumber\":$VERSION}" >/dev/null
log "Model v$VERSION active (top-1 $top1 %, top-3 $top3 %)"

log "Trainer $TRAINER_EMAIL"
sign_up "Entrenador Demo" "$TRAINER_EMAIL"
sign_in trainer "$TRAINER_EMAIL" WEB_PLATFORM
client_status=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$API_URL/authentication/sign-in" -H 'Content-Type: application/json' \
  --data "$(jq -nc --arg e "$CLIENT_EMAIL" --arg p "$DEMO_PASSWORD" '{email:$e,password:$p,application:"MOBILE_APP"}')")
if [ "$client_status" = 200 ]; then
  log "Client $CLIENT_EMAIL already active"
else
  code=$(call trainer POST /clients '{"fullName":"Cliente Demo"}' | jq -r '.activationCode')
  call none POST /account-activations "$(jq -nc --arg c "$code" --arg e "$CLIENT_EMAIL" --arg p "$DEMO_PASSWORD" '{activationCode:$c,email:$e,password:$p,consentAccepted:true,consentVersion:"1.0"}')" >/dev/null
  log "Client $CLIENT_EMAIL activated"
fi

cat <<EOF

Demo ready on $API_URL
  Administrator (web):  $ADMIN_EMAIL / $DEMO_PASSWORD
  Trainer (web):        $TRAINER_EMAIL / $DEMO_PASSWORD
  Client (mobile app):  $CLIENT_EMAIL / $DEMO_PASSWORD
EOF
