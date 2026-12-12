#!/usr/bin/env bash
set -Eeuo pipefail
umask 077

release="$HOME/deploy/backflowpath-workspace/release/ops/workspace"
origin="$HOME/deploy/backflowpath-workspace/origin"
ca="$release/origin-ca-root.pem"
cert="$release/backflowpath-origin.pem"
key="$origin/apex.key"
nginx_path=/etc/nginx/conf.d/backflowpath-workspace-tls.conf
tls_dir=/etc/nginx/backflowpath-workspace-tls
host=backflowpath.com

openssl verify -CAfile "$ca" -verify_hostname "$host" "$cert"
diff -q <(openssl pkey -in "$key" -pubout) <(openssl x509 -in "$cert" -pubkey -noout)

dump=$(sudo -n nginx -T 2>/dev/null)
if ! printf '%s\n' "$dump" | grep -F 'include /etc/nginx/conf.d/*.conf;' >/dev/null; then
  echo 'The live nginx configuration does not include conf.d.' >&2
  exit 1
fi

backup=$(mktemp -d)
if sudo -n test -f "$nginx_path"; then
  sudo -n cp "$nginx_path" "$backup/previous.conf"
  sudo -n cp "$tls_dir/origin.pem" "$backup/previous.pem"
fi
rollback() {
  set +e
  if sudo -n test -f "$backup/previous.conf"; then
    sudo -n install -m 644 "$backup/previous.conf" "$nginx_path"
    sudo -n install -m 644 "$backup/previous.pem" "$tls_dir/origin.pem"
  else
    sudo -n mv "$nginx_path" "$backup/failed.conf"
  fi
  sudo -n nginx -t && sudo -n systemctl reload nginx
  exit 1
}

sudo -n install -d -m 700 "$tls_dir"
sudo -n install -m 600 "$key" "$tls_dir/origin.key"
trap rollback ERR
sudo -n install -m 644 "$cert" "$tls_dir/origin.pem"
sudo -n install -m 644 "$release/nginx-tls.conf" "$nginx_path"
sudo -n nginx -t
sudo -n systemctl reload nginx

curl --fail --silent --show-error --retry 4 --retry-all-errors --retry-delay 2 \
  --cacert "$ca" --resolve "$host:443:127.0.0.1" -H 'CF-Visitor: {"scheme":"https"}' \
  "https://$host/workspace/api/auth/methods" -D "$backup/tls.headers" -o "$backup/methods.json"
grep -Fi 'X-Desk-Origin-Transport: https' "$backup/tls.headers"
python3 - "$backup/methods.json" "${1:-false}" <<'PY'
import json
import sys

with open(sys.argv[1]) as response:
    methods = json.load(response)
eligible = ("emailCode",) if sys.argv[2] == "true" else ("passwordRegistration", "emailCode", "google")
if not any(methods.get(method) is True for method in eligible):
    raise SystemExit("Origin HTTPS did not expose the expected registration method.")
PY
trap - ERR
