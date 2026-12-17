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
self_service_closeout=${DESK_MAIL_SELF_SERVICE_CLOSEOUT:-false}
[[ "$self_service_closeout" == true || "$self_service_closeout" == false ]]
if [[ -n "${DESK_RESEND_WEBHOOK_SECRET:-}" ]]; then
  [[ "$DESK_RESEND_WEBHOOK_SECRET" =~ ^whsec_[A-Za-z0-9+/]+={0,2}$ && -n "${DESK_RESEND_API_KEY:-}" ]]
fi
if [[ -n "${DESK_RESEND_REPLY_DOMAIN:-}${DESK_RESEND_RECEIVING_KEY:-}" ]]; then
  [[ "${DESK_RESEND_REPLY_DOMAIN:-}" =~ ^[a-z0-9-]+(\.[a-z0-9-]+)+$ ]]
  [[ "${DESK_RESEND_RECEIVING_KEY:-}" =~ ^re_[a-zA-Z0-9_-]+$ && -n "${DESK_RESEND_WEBHOOK_SECRET:-}" ]]
  [[ "$DESK_RESEND_RECEIVING_KEY" != "$DESK_RESEND_API_KEY" ]]
fi

mkdir -p "$runtime/store" "$backup"
cd "$release"
sha256sum --check field-desk.sha256
cd "$runtime"

if [[ -n "${DESK_RESEND_API_KEY:-}" ]]; then
  [[ "$DESK_RESEND_API_KEY" =~ ^re_[a-zA-Z0-9_-]+$ ]]
  [[ "${DESK_RESEND_FROM:-}" =~ ^[a-zA-Z0-9._+-]+@[a-zA-Z0-9.-]+$ ]]
  [[ "${DESK_MAIL_TEAMS:-}" =~ ^[a-fA-F0-9,-]*$ ]]
  python3 - <<'PY'
import os
import json
from pathlib import Path
from urllib.error import HTTPError
from urllib.request import HTTPRedirectHandler, Request, build_opener
from uuid import UUID, uuid4

api_key = os.environ["DESK_RESEND_API_KEY"]
sender = os.environ.get("DESK_RESEND_FROM", "")
prior = Path(".env")
if prior.is_file():
    values = prior.read_text().splitlines()
    if f"DESK_RESEND_API_KEY={api_key}" in values and f"DESK_RESEND_FROM={sender}" in values:
        raise SystemExit(0)

class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None

req = Request("https://api.resend.com/emails", method="POST",
    headers={"Authorization": "Bearer " + api_key, "Content-Type": "application/json",
             "User-Agent": "BackflowPath/1.0",
             "Idempotency-Key": "backflowpath-deploy-" + str(uuid4())},
    data=json.dumps({"from": sender, "to": ["delivered@resend.dev"],
        "subject": "BackflowPath deployment verification", "text": "Resend delivery simulator."}).encode())
try:
    with build_opener(NoRedirect()).open(req, timeout=12) as response:
        UUID(json.load(response)["id"])
except HTTPError as error:
    reason = ""
    if error.headers.get_content_type() == "application/json":
        try:
            name = json.loads(error.read(2048)).get("name", "")
            if isinstance(name, str) and 0 < len(name) <= 50 and name.replace("_", "").isascii() and name.replace("_", "").isalpha():
                reason = f", {name}"
        except (ValueError, OSError, AttributeError):
            pass
    raise SystemExit(f"Resend preflight rejected the request (HTTP {error.code}{reason}).") from None
except (OSError, ValueError, KeyError):
    raise SystemExit("Resend preflight could not confirm acceptance.") from None
print("Resend accepted the delivery simulator request.")
PY
fi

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
    (
      unset DESK_RESEND_API_KEY DESK_RESEND_WEBHOOK_SECRET DESK_RESEND_RECEIVING_KEY DESK_RESEND_REPLY_DOMAIN \
        DESK_RESEND_FROM DESK_MAIL_TEAMS DESK_MAIL_SELF_SERVICE_CLOSEOUT
      docker compose -p "$project" up -d --force-recreate
    )
  else
    docker compose -p "$project" stop
  fi
  exit 1
}
trap rollback ERR

acquisition_token_hash=$(printf %s "${APP_OPS_VERIFICATION_TOKEN:?}" | sha256sum)
printf 'DESK_RUN_UID=%s\nDESK_RUN_GID=%s\nDESK_ACQUISITION_TOKEN_SHA256=%s\nDESK_MAIL_SELF_SERVICE_CLOSEOUT=%s\n' \
  "$(id -u)" "$(id -g)" "${acquisition_token_hash%% *}" "$self_service_closeout" > .env
resend_enabled=false
if [[ -n "${DESK_RESEND_API_KEY:-}" ]]; then
  resend_enabled=true
  printf 'DESK_RESEND_API_KEY=%s\nDESK_RESEND_FROM=%s\nDESK_MAIL_TEAMS=%s\n' \
    "$DESK_RESEND_API_KEY" "$DESK_RESEND_FROM" "${DESK_MAIL_TEAMS:-}" >> .env
fi
if [[ -n "${DESK_RESEND_WEBHOOK_SECRET:-}" ]]; then
  printf 'DESK_RESEND_WEBHOOK_SECRET=%s\n' "$DESK_RESEND_WEBHOOK_SECRET" >> .env
fi
if [[ -n "${DESK_RESEND_REPLY_DOMAIN:-}" ]]; then
  printf 'DESK_RESEND_REPLY_DOMAIN=%s\nDESK_RESEND_RECEIVING_KEY=%s\n' \
    "$DESK_RESEND_REPLY_DOMAIN" "$DESK_RESEND_RECEIVING_KEY" >> .env
fi
install -m 600 "$release/field-desk.jar" field-desk.jar.new
mv -f field-desk.jar.new field-desk.jar
install -m 600 "$release/compose.yml" compose.yml
docker compose -p "$project" up -d --force-recreate
if [[ "$self_service_closeout" == true ]]; then
  [[ "$resend_enabled" == true ]]
  test "$(docker compose -p "$project" exec -T desk printenv DESK_MAIL_SELF_SERVICE_CLOSEOUT)" = true
fi

methods=/workspace/api/auth/methods
curl --fail --silent --show-error --retry 20 --retry-all-errors --retry-delay 3 \
  -H 'X-Forwarded-Proto: https' "http://127.0.0.1:18394$methods" -o "$backup/methods.json"
python3 -c 'import json, sys; methods=json.load(open(sys.argv[1])); assert any(methods.get(k) is True for k in ("passwordRegistration","emailCode","google"))' "$backup/methods.json"
if [[ -n "${DESK_RESEND_WEBHOOK_SECRET:-}" ]]; then
  webhook=http://127.0.0.1:18394/workspace/api/resend/webhook
  test "$(curl --silent --show-error -H 'X-Forwarded-Proto: https' -H 'Content-Type: application/json' \
    -d '{}' "$webhook" -o /dev/null -w '%{http_code}')" = 401
fi
summary=http://127.0.0.1:18394/workspace/api/ops/acquisition
test "$(curl --silent --show-error -H 'X-Forwarded-Proto: https' "$summary" -o /dev/null -w '%{http_code}')" = 401
curl --fail --silent --show-error -H 'X-Forwarded-Proto: https' \
  -H "Authorization: Bearer $APP_OPS_VERIFICATION_TOKEN" "$summary" -o "$backup/acquisition.json"
python3 -c 'import json, sys; assert isinstance(json.load(open(sys.argv[1])), list)' "$backup/acquisition.json"
bash "$release/install-origin-tls.sh" "$resend_enabled"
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
