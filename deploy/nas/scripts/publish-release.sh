#!/usr/bin/env bash
set -euo pipefail
push_image() {
  local name=$1 sha=$2 file=$3 context=$4 meta="$RUNNER_TEMP/$1.json"
  local repository="ghcr.io/millerchu/$name"
  docker buildx build --platform linux/amd64 --push --metadata-file "$meta" \
    --label "org.opencontainers.image.revision=$sha" -t "$repository:$sha" -f "$file" "$context" >&2
  local digest
  digest=$(jq -er '."containerimage.digest" | select(test("^sha256:[0-9a-f]{64}$"))' "$meta") || return 1
  printf '%s@%s\n' "$repository" "$digest"
}
old_app=$GAK_APP_IMAGE
old_web=$GAK_WEB_IMAGE
if [[ $BUILD_APP == true ]]; then
  GAK_APP_IMAGE=$(set -e; push_image gak-app "$APP_SHA" deploy/nas/Dockerfile.prebuilt .)
fi
if [[ $BUILD_WEB == true ]]; then
  GAK_WEB_IMAGE=$(set -e; push_image gak-web "$WEB_SHA" frontend/Dockerfile.prebuilt frontend)
fi
export GAK_APP_IMAGE GAK_WEB_IMAGE
export POSTGRES_DB=gak POSTGRES_USER=gak POSTGRES_PASSWORD=ci-test REDIS_PASSWORD=ci-test
GAK_PASSWORD_MEMO_AES_KEY=$(openssl rand -base64 32)
export GAK_PASSWORD_MEMO_AES_KEY
compose=(docker compose -p nas-ci -f deploy/nas/docker-compose.yml)
trap '"${compose[@]}" down -v' EXIT
probe_pair() {
  local app_sha=$1 web_sha=$2
  "${compose[@]}" up -d
  [[ $(docker inspect -f '{{index .Config.Labels "org.opencontainers.image.revision"}}' gak-app) == "$app_sha" ]]
  [[ $(docker inspect -f '{{index .Config.Labels "org.opencontainers.image.revision"}}' gak-web) == "$web_sha" ]]
  bash deploy/nas/scripts/release-health.sh api http://127.0.0.1:18081
  docker exec gak-web nginx -t
  docker exec gak-web nginx -s reload
  bash deploy/nas/scripts/release-health.sh web http://127.0.0.1:18080
}

auto='[]'
if [[ -n $PREVIOUS ]]; then
  if [[ $REVIEWED == "$PREVIOUS/$APP_SHA/$WEB_SHA" ]]; then
    auto=$(jq -nc --arg tag "$PREVIOUS" '[$tag]')
  elif git merge-base --is-ancestor "$PREVIOUS_APP" "$APP_SHA" &&
       git -C frontend merge-base --is-ancestor "$PREVIOUS_WEB" "$WEB_SHA"; then
    backend_paths=$(git diff --name-only --no-renames "$PREVIOUS_APP" "$APP_SHA")
    web_paths=$(git -C frontend diff --name-only --no-renames "$PREVIOUS_WEB" "$WEB_SHA")
    risk='[.]sql$|migration|schema|initializer|runner[.]java$|storage|attachment|security|crypto|password|/mapper/|/domain/|/resources/|^deploy/|^Dockerfile|pom[.]xml$|^[.]github/|^[.]mvn|^[.]env'
    web_risk='^Dockerfile|nginx[.]conf|^deploy|^package|^vite[.]|^[.]env|storage|persist|indexeddb|service-worker'
    backend_changes=$(git diff --no-ext-diff --unified=0 "$PREVIOUS_APP" "$APP_SHA" -- '*.java')
    web_changes=$(git -C frontend diff --no-ext-diff --unified=0 "$PREVIOUS_WEB" "$WEB_SHA" -- 'src/**')
    if ! grep -Ei "$risk" <<< "$backend_paths" >/dev/null &&
       ! grep -Ei "$web_risk" <<< "$web_paths" >/dev/null &&
       ! grep -Ei '^[-+].*(ApplicationRunner|CommandLineRunner|@PostConstruct|JdbcTemplate|ALTER TABLE|CREATE TABLE|DROP TABLE|Files[.]write|Cipher[.])' <<< "$backend_changes" >/dev/null &&
       ! grep -Ei '^[-+].*(localStorage|indexedDB|sessionStorage)' <<< "$web_changes" >/dev/null; then
      auto=$(jq -nc --arg tag "$PREVIOUS" '[$tag]')
    fi
  fi
fi
if [[ $auto == '[]' ]]; then
  probe_pair "$APP_SHA" "$WEB_SHA"
else
  # Initialize yesterday's schema, then exercise today's production SQL mode both ways.
  candidate_app=$GAK_APP_IMAGE
  candidate_web=$GAK_WEB_IMAGE
  export GAK_APP_IMAGE=$old_app GAK_WEB_IMAGE=$old_web
  probe_pair "$PREVIOUS_APP" "$PREVIOUS_WEB"
  export GAK_APP_IMAGE=$candidate_app GAK_WEB_IMAGE=$candidate_web SPRING_SQL_INIT_MODE=never
  probe_pair "$APP_SHA" "$WEB_SHA"
  export GAK_APP_IMAGE=$old_app GAK_WEB_IMAGE=$old_web
  probe_pair "$PREVIOUS_APP" "$PREVIOUS_WEB"
  export GAK_APP_IMAGE=$candidate_app GAK_WEB_IMAGE=$candidate_web
fi
tag="nas-$GITHUB_RUN_ID-$GITHUB_RUN_ATTEMPT"
manifest="$RUNNER_TEMP/nas-release.json"
jq -n --arg tag "$tag" --arg app "$APP_SHA" --arg web "$WEB_SHA" \
  --arg ai "$GAK_APP_IMAGE" --arg wi "$GAK_WEB_IMAGE" --argjson auto "$auto" \
  '{schema:1,release:$tag,backend:{sha:$app,image:$ai},frontend:{sha:$web,image:$wi},autoFrom:$auto}' > "$manifest"
gh release create "$tag" --draft --target "$APP_SHA" --title "$tag" --notes "backend $APP_SHA / frontend $WEB_SHA" "$manifest"
gh release download "$tag" -p nas-release.json -O "$RUNNER_TEMP/verified.json"
cmp "$manifest" "$RUNNER_TEMP/verified.json"
gh release edit "$tag" --draft=false --latest=false
