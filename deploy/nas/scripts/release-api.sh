#!/usr/bin/env bash
# Sourced by the NAS updater and Actions. Credentials stay scoped to api.github.com.
release_api=https://api.github.com/repos/Millerchu/GnomishArmyKnife/releases
github_get() {
  local accept=$1 url=$2
  local headers=(-H "Accept: $accept")
  if [[ -n ${GH_TOKEN:-} ]]; then headers+=(-H "Authorization: Bearer $GH_TOKEN"); fi
  curl --fail --silent --show-error --location --proto '=https' --proto-redir '=https' \
    --connect-timeout 10 --max-time 90 --retry 2 "${headers[@]}" "$url"
}

latest_release() {
  local page=1 batch all='[]'
  while :; do
    batch=$(github_get application/vnd.github+json "$release_api?per_page=100&page=$page") || return 1
    all=$(jq -cn --argjson old "$all" --argjson batch "$batch" \
      '$old + [$batch[] | select(.draft == false and .prerelease == false and (.tag_name | test("^nas-[0-9]+-[0-9]+\\z"))) | {tag_name,published_at,id}]') || return 1
    [[ $(jq length <<< "$batch") == 100 ]] || break
    page=$((page+1))
  done
  jq -r 'max_by(.published_at,.id).tag_name // empty' <<< "$all"
}

release_manifest() {
  local tag=$1 metadata asset
  [[ $tag =~ ^nas-[0-9]+-[0-9]+$ ]] || return 1
  metadata=$(github_get application/vnd.github+json "$release_api/tags/$tag") || return 1
  asset=$(jq -er --arg tag "$tag" 'select(.tag_name==$tag and .draft==false and .prerelease==false)
    | [.assets[] | select(.name=="nas-release.json" and .state=="uploaded")]
    | select(length==1) | .[0].id | numbers' <<< "$metadata") || return 1
  github_get application/octet-stream "$release_api/assets/$asset" | jq -e --arg tag "$tag" '
    select(.schema==1 and .release==$tag and
      (.backend.sha | test("^[0-9a-f]{40}\\z")) and (.frontend.sha | test("^[0-9a-f]{40}\\z")) and
      (.backend.image | test("^ghcr[.]io/millerchu/gak-app@sha256:[a-f0-9]{64}\\z")) and
      (.frontend.image | test("^ghcr[.]io/millerchu/gak-web@sha256:[a-f0-9]{64}\\z")) and
      (.autoFrom | type=="array" and all(.[]; type=="string" and test("^nas-[0-9]+-[0-9]+\\z"))))'
}
