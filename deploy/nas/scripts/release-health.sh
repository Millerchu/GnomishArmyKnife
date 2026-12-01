#!/usr/bin/env bash
set -eu -o pipefail
mode=${1:?api or web}
base=${2:?base URL}
http() { curl --noproxy '*' -fsS --max-time 5 "$@"; }
probe() {
  local api="$base" body asset
  if [[ $mode == web ]]; then
    api="$base/api"
    body=$(http "$base/index.html") || return 1
    [[ $body == *'id="app"'* ]] || return 1
    for ext in js css; do
      asset=$(grep -Eo "(src|href)=\"/assets/[A-Za-z0-9._-]+[.]$ext\"" <<< "$body" | sed -n '1s/^[^"]*"\([^"]*\)"/\1/p') || return 1
      [[ -n $asset ]] && http "$base$asset" >/dev/null || return 1
    done
    [[ $(curl --noproxy '*' -sS --max-time 5 -o /dev/null -w '%{http_code}' "$base/assets/__deployment_check_missing__.js") == 404 ]] || return 1
    body=$(curl --noproxy '*' -sS --max-time 5 -w '\n%{http_code}' "$api/auth/profile") || return 1
    [[ ${body##*$'\n'} == 401 ]] && jq -e '.code=="401"' <<< "${body%$'\n'*}" >/dev/null || return 1
  fi
  http "$api/auth/password-public-key" | jq -e '.code=="0" and (.data.publicKey | type=="string" and length>0)' >/dev/null
}
[[ $mode == web || $mode == api ]]
until probe; do
  if (( SECONDS >= 120 )); then echo "Health check failed: $base" >&2; exit 1; fi
  sleep 2
done
