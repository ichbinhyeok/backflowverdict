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
    docker compose -p "$project" up -d --force-recreate
  else
    docker compose -p "$project" stop
  fi
  exit 1
}
trap rollback ERR

printf 'DESK_RUN_UID=%s\nDESK_RUN_GID=%s\n' "$(id -u)" "$(id -g)" > .env
install -m 600 "$release/field-desk.jar" field-desk.jar.new
mv -f field-desk.jar.new field-desk.jar
install -m 600 "$release/compose.yml" compose.yml
docker compose -p "$project" up -d --force-recreate

methods=/workspace/api/auth/methods
curl --fail --silent --show-error --retry 20 --retry-all-errors --retry-delay 3 \
  -H 'X-Forwarded-Proto: https' "http://127.0.0.1:18394$methods" -o "$backup/methods.json"
python3 -c 'import json, sys; assert json.load(open(sys.argv[1]))["passwordRegistration"] is True' "$backup/methods.json"
nginx_attempted=true
sudo -n python3 "$updater" --workspace --backup-dir "$backup/nginx"
curl --fail --silent --show-error --retry 5 --retry-all-errors --retry-delay 2 \
  -H 'Host: backflowpath.com' -H 'CF-Visitor: {"scheme":"https"}' \
  "http://127.0.0.1$methods" -o "$backup/proxied-methods.json"
python3 -c 'import json, sys; assert json.load(open(sys.argv[1]))["passwordRegistration"] is True' "$backup/proxied-methods.json"
curl --fail --silent --show-error 'http://127.0.0.1:8093/healthz' >/dev/null
trap - ERR
