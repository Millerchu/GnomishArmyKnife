#!/usr/bin/env bash
set -euo pipefail
umask 077
cd "$(dirname "$0")/.."
# shellcheck source=deploy/nas/scripts/release-api.sh
source scripts/release-api.sh
mode=${1:-check}
tag=${2:-}
case "$mode" in
  check|apply|rollback) [[ $# -le 1 ]] ;;
  adopt|approve) [[ $# == 2 && $tag =~ ^nas-[0-9]+-[0-9]+$ ]] ;;
  *) echo 'Usage: update-from-release.sh check|apply|rollback|adopt TAG|approve TAG' >&2; exit 2 ;;
esac
die() { echo "$*" >&2; exit 1; }
state=.nas-release
mkdir -p "$state/logs"
exec 9>"$state/lock"
flock -n 9 || die 'Another release operation is active'
exec > >(tee -a "$state/logs/$(date +%F).log") 2>&1
log_exit() { printf '%s exit=%s\n' "$(date -Is)" "$1"; }
trap 'log_exit "$?"' EXIT
printf '%s %s %s\n' "$(date -Is)" "$mode" "$tag"
find "$state/logs" -type f -name '*.log' -mtime +30 -delete
project=$(docker inspect -f '{{index .Config.Labels "com.docker.compose.project"}}' gak-postgres)
directory=$(docker inspect -f '{{index .Config.Labels "com.docker.compose.project.working_dir"}}' gak-postgres)
[[ -n $project && $directory == "$(pwd -P)" ]] || die 'Unexpected Compose project directory'
base=(docker compose -p "$project" --env-file .env)
unset GAK_APP_IMAGE GAK_WEB_IMAGE
compose() {
  if [[ -f $state/images.env ]]; then
    "${base[@]}" --env-file "$state/images.env" -f docker-compose.yml "$@"
  else
    "${base[@]}" -f docker-compose.yml "$@"
  fi
}
put() { # Replace a state file on the same filesystem.
  local tmp
  tmp=$(mktemp "$state/.write.XXXXXX")
  cat > "$tmp" && mv -f "$tmp" "$state/$1"
}
image_id() { docker image inspect -f '{{.Id}}' "$1"; }
live_id() { docker inspect -f '{{.Image}}' "$1"; }
matches() {
  local pair=$1 a w
  a=$(live_id gak-app) && w=$(live_id gak-web) &&
    [[ $a == "$(jq -er .backend.id <<< "$pair")" && $w == "$(jq -er .frontend.id <<< "$pair")" ]]
}
probe() {
  local mode=$1 service=$2 port=$3 mapping
  mapping=$(compose port "$service" "$port") || return 1
  mapping=${mapping%%$'\n'*}
  [[ ${mapping##*:} =~ ^[0-9]+$ ]] || return 1
  bash scripts/release-health.sh "$mode" "http://127.0.0.1:${mapping##*:}"
}
healthy() {
  [[ $(docker inspect -f '{{.State.Health.Status}}' gak-postgres) == healthy ]] &&
    docker exec gak-web nginx -t && probe web gak-web 80
}
switch_to() {
  local pair=$1 ai wi aid wid resolved backend_changed=false
  ai=$(jq -er .backend.image <<< "$pair") && wi=$(jq -er .frontend.image <<< "$pair") || return 1
  aid=$(image_id "$ai") && wid=$(image_id "$wi") || return 1
  [[ $aid == "$(jq -r .backend.id <<< "$pair")" && $wid == "$(jq -r .frontend.id <<< "$pair")" ]] || return 1
  printf 'GAK_APP_IMAGE=%s\nGAK_WEB_IMAGE=%s\n' "$ai" "$wi" | put images.env || return 1
  resolved=$(compose config --format json) || return 1
  jq -e --arg a "$ai" --arg w "$wi" '.services["gak-app"].image==$a and .services["gak-web"].image==$w' \
    <<< "$resolved" >/dev/null || return 1
  if [[ $(live_id gak-app) != "$aid" ]]; then
    compose up -d --no-deps --pull never gak-app || return 1
    backend_changed=true
  fi
  probe api gak-app 8080 || return 1
  if [[ $(live_id gak-web) != "$wid" ]]; then
    compose up -d --no-deps --pull never gak-web || return 1
  elif [[ $backend_changed == true || -f $state/pending.json ]]; then
    docker exec gak-web nginx -s reload || return 1
  fi
  matches "$pair" && healthy
}
record_failure() {
  jq -r .release <<< "$1" | put blocked
}
recover() {
  local before after
  before=$(jq -ec .before "$state/pending.json")
  after=$(jq -ec .after "$state/pending.json")
  echo "Restoring $(jq -r .release <<< "$before")"
  if ! switch_to "$before"; then
    : > "$state/halted"
    die 'Recovery failed. Repair the cause and run rollback to retry recovery.'
  fi
  put current.json <<< "$before"
  if jq -e .previous "$state/pending.json" >/dev/null; then
    jq .previous "$state/pending.json" | put previous.json
  else
    rm -f "$state/previous.json"
  fi
  record_failure "$after"
  rm -f "$state/pending.json" "$state/halted"
}
if [[ -f $state/pending.json ]]; then
  [[ $mode != check ]] || die 'Interrupted transition requires recovery'
  [[ ! -f $state/halted || $mode == rollback ]] || die 'Automatic recovery halted; operator rollback required'
  recover
  exit 1
fi
current=''
if [[ -f $state/current.json ]]; then
  current=$(cat "$state/current.json")
  matches "$current" || die 'Running images differ from recorded deployment'
fi
if [[ $mode == rollback ]]; then
  [[ -n $current && -f $state/previous.json ]] || die 'No previous deployment'
  target=$(cat "$state/previous.json")
  if [[ -f $state/blocked && $(cat "$state/blocked") == "$(jq -r .release <<< "$target")" ]]; then die 'Previous deployment is blocked'; fi
else
  if [[ -r $state/github.token ]]; then GH_TOKEN=$(cat "$state/github.token"); fi
  if [[ -z $tag ]]; then tag=$(latest_release); fi
  [[ -n $tag ]] || { echo 'No published NAS release'; exit 0; }
  target=$(release_manifest "$tag")
  echo "Candidate $tag"
  if [[ -n $current && $(jq -r .release <<< "$current") == "$tag" ]]; then
    echo 'Already deployed'; exit 0
  fi
  if [[ $mode != approve && -f $state/blocked && $(cat "$state/blocked") == "$tag" ]]; then
    die 'Candidate previously rolled back; explicit review required'
  fi
  if [[ -z $current ]]; then
    if [[ $mode == check ]]; then echo 'First deployment requires explicit adopt TAG'; exit 0; fi
    [[ $mode == adopt ]] || die 'First deployment requires explicit adopt TAG'
    healthy || die 'Baseline probe failed'
    stamp=$(date +%Y%m%d%H%M%S)
    ai=$(live_id gak-app)
    wi=$(live_id gak-web)
    docker image tag "$ai" "gak-app:baseline-$stamp"
    docker image tag "$wi" "gak-web:baseline-$stamp"
    current=$(jq -nc --arg tag "baseline-$stamp" --arg a "$ai" --arg w "$wi" \
      '{release:$tag,backend:{image:("gak-app:"+$tag),id:$a},frontend:{image:("gak-web:"+$tag),id:$w}}')
  else
    if [[ $mode == adopt ]]; then die 'Baseline already registered; use approve for a reviewed retry'; fi
    if [[ $mode != approve ]] && ! jq -e --arg prev "$(jq -r .release <<< "$current")" '.autoFrom | index($prev)!=null' <<< "$target" >/dev/null; then
      die 'Manual compatibility review required'
    fi
  fi
  [[ $mode != check ]] || { echo 'Candidate is eligible'; exit 0; }
  for key in backend frontend; do
    ref=$(jq -r ".$key.image" <<< "$target")
    docker pull --platform linux/amd64 "$ref"
    id=$(image_id "$ref")
    revision=$(docker image inspect -f '{{index .Config.Labels "org.opencontainers.image.revision"}}' "$ref")
    [[ $revision == "$(jq -r ".$key.sha" <<< "$target")" ]] || die 'Revision label mismatch'
    target=$(jq --arg key "$key" --arg id "$id" '.[$key].id=$id' <<< "$target")
  done
fi
for key in backend frontend; do
  ref=$(jq -er ".$key.image" <<< "$current")
  [[ $(image_id "$ref") == "$(jq -r ".$key.id" <<< "$current")" ]] || die 'Rollback image unavailable'
done
# Validate the installed production Compose before writing any desired-state override.
desired_app=$(jq -er .backend.image <<< "$target")
desired_web=$(jq -er .frontend.image <<< "$target")
GAK_APP_IMAGE=$desired_app GAK_WEB_IMAGE=$desired_web "${base[@]}" -f docker-compose.yml config --format json |
  jq -e --arg a "$desired_app" --arg w "$desired_web" '.services["gak-app"].image==$a and .services["gak-web"].image==$w' >/dev/null ||
  die 'Installed Compose does not resolve digest overrides'
# Reserve the mkdir lock used by archived offline bundles for the entire managed lifetime.
if [[ ! -f .gak-release-lock/digest-managed ]]; then
  mkdir .gak-release-lock || die 'Legacy deployment lock exists'
  : > .gak-release-lock/digest-managed
fi
previous=null
if [[ -f $state/previous.json ]]; then previous=$(cat "$state/previous.json"); fi
jq -n --argjson before "$current" --argjson after "$target" --argjson previous "$previous" \
  '{before:$before,after:$after,previous:$previous}' | put pending.json
if ! switch_to "$target"; then
  echo 'Candidate verification failed'
  docker logs --tail 60 gak-app > "$state/logs/$(date +%F)-app.log" 2>&1 || true
  docker logs --tail 60 gak-web > "$state/logs/$(date +%F)-web.log" 2>&1 || true
  recover
  exit 1
fi
put previous.json <<< "$current"
put current.json <<< "$target"
if [[ $mode == rollback ]]; then record_failure "$current"; else rm -f "$state/blocked"; fi
rm "$state/pending.json"
echo "Verified $(jq -r .release <<< "$target")"
