#!/usr/bin/env bash

set -u

deploy_root="${DEPLOY_ROOT:-/home/ubuntu/leafycampus}"
flag_url="${DEPLOY_FLAG_URL:-https://raw.githubusercontent.com/premganz/bg4/robot/bg4/deploy.flag}"
deploy_script="$deploy_root/deploy_script.sh"

while true; do
  if ! "$deploy_script"; then
    echo "Deployment check failed at $(date -Is)." >&2
  fi

  interval="$(
    curl -fsSL "$flag_url" 2>/dev/null |
      sed -n 's/^POLL_INTERVAL=//p' |
      head -n 1
  )"
  case "$interval" in
    ''|*[!0-9]*) interval=600 ;;
  esac
  (( interval >= 60 )) || interval=600
  sleep "$interval"
done
