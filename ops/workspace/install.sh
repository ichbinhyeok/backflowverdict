#!/usr/bin/env bash
set -Eeuo pipefail
umask 077

app="$HOME/deploy/backflowpath-workspace"
release="$app/release/ops/workspace"
runtime="$app/runtime"
backup="$app/backups/$(date -u +%Y%m%dT%H%M%S)-$$"
updater="$app/release/ops/nginx/apply-upload-limit.py"
project=backflowpath-workspace
nginx_attempted=false

mkdir -p "$runtime/store" "$backup"
cd "$release"
sha256sum --check field-desk.sha256
cd "$runtime"

if [[ -e field-desk.jar ]]; then
  cp field-desk.jar compose.yml "$backup/"
  if [[ -f .env ]]; then cp .env "$backup/"; fi
elif ss -Hlt 'sport = :18394' | grep -q .; then
  echo 'Workspace port 18394 is already in use.' >&2
  exit 1
fi

rollback() {
  set +e
  if $nginx_attempted; then
    sudo -n python3 "$updater" --restore --backup-dir "$backup/nginx"
  fi
  if [[ -f "$backup/field-desk.jar" ]]; then
    cp "$backup/field-desk.jar" "$backup/compose.yml" "$runtime/"
    if [[ -f "$backup/.env" ]]; then cp "$backup/.env" "$runtime/.env"; fi
    docker compose -p "$project" up -d --force-recreate
  else
    docker compose -p "$project" stop
  fi
  exit 1
}
trap rollback ERR

acquisition_token_hash=$(printf %s "${APP_OPS_VERIFICATION_TOKEN:?}" | sha256sum)
printf 'DESK_RUN_UID=%s\nDESK_RUN_GID=%s\nDESK_ACQUISITION_TOKEN_SHA256=%s\n' \
  "$(id -u)" "$(id -g)" "${acquisition_token_hash%% *}" > .env
if [[ -n "${DESK_RESEND_API_KEY:-}" ]]; then
  [[ "$DESK_RESEND_API_KEY" =~ ^re_[a-zA-Z0-9_]+$ ]]
  [[ "${DESK_RESEND_FROM:-}" =~ ^[a-zA-Z0-9._+-]+@[a-zA-Z0-9.-]+$ ]]
  [[ "${DESK_MAIL_TEAMS:-}" =~ ^[a-fA-F0-9,-]*$ ]]
  printf 'DESK_RESEND_API_KEY=%s\nDESK_RESEND_FROM=%s\nDESK_MAIL_TEAMS=%s\n' \
    "$DESK_RESEND_API_KEY" "$DESK_RESEND_FROM" "${DESK_MAIL_TEAMS:-}" >> .env
fi
install -m 600 "$release/field-desk.jar" field-desk.jar.new
mv -f field-desk.jar.new field-desk.jar
install -m 600 "$release/compose.yml" compose.yml
docker compose -p "$project" up -d --force-recreate

methods=/workspace/api/auth/methods
curl --fail --silent --show-error --retry 20 --retry-all-errors --retry-delay 3 \
  -H 'X-Forwarded-Proto: https' "http://127.0.0.1:18394$methods" -o "$backup/methods.json"
python3 -c 'import json, sys; methods=json.load(open(sys.argv[1])); assert any(methods.get(k) is True for k in ("passwordRegistration","emailCode","google"))' "$backup/methods.json"
summary=http://127.0.0.1:18394/workspace/api/ops/acquisition
test "$(curl --silent --show-error -H 'X-Forwarded-Proto: https' "$summary" -o /dev/null -w '%{http_code}')" = 401
curl --fail --silent --show-error -H 'X-Forwarded-Proto: https' \
  -H "Authorization: Bearer $APP_OPS_VERIFICATION_TOKEN" "$summary" -o "$backup/acquisition.json"
python3 -c 'import json, sys; assert isinstance(json.load(open(sys.argv[1])), list)' "$backup/acquisition.json"
bash "$release/install-origin-tls.sh"
nginx_attempted=true
sudo -n python3 "$updater" --workspace --backup-dir "$backup/nginx"
for attempt in {1..6}; do
  status=$(curl --silent --show-error -H 'Host: backflowpath.com' -H 'CF-Visitor: {"scheme":"https"}' \
    "http://127.0.0.1$methods" -o /dev/null -w '%{http_code}')
  if [[ "$status" == 403 ]]; then break; fi
  sleep 2
done
[[ "$status" == 403 ]]
curl --fail --silent --show-error 'http://127.0.0.1:8093/healthz' >/dev/null
trap - ERR
