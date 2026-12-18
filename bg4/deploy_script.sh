#!/usr/bin/env bash

set -euo pipefail

deploy_root="${DEPLOY_ROOT:-/home/ubuntu/leafycampus}"
flag_url="${DEPLOY_FLAG_URL:-https://raw.githubusercontent.com/premganz/bg4/robot/bg4/deploy.flag}"
archive_url="${DEPLOY_ARCHIVE_URL:-https://github.com/premganz/bg4/archive/refs/heads/robot.zip}"
last_deploy="$deploy_root/last-deploy.flag"
app_pid_file="$deploy_root/bg4.pid"
lock_file="$deploy_root/deploy.lock"

if [[ -f "$deploy_root/.deploy.env" ]]; then
  # shellcheck disable=SC1091
  . "$deploy_root/.deploy.env"
fi
secret="${secret:-${DEPLOY_SECRET:-}}"

if ! command -v flock >/dev/null 2>&1; then
  echo "Required command not found: flock" >&2
  exit 1
fi

exec 9>"$lock_file"
if ! flock -n 9; then
  echo "Another deployment is already running."
  exit 0
fi

flag_file="$(curl -fsSL "$flag_url")"
deploy_enabled="$(
  printf '%s\n' "$flag_file" | sed -n 's/^DEPLOY_ENABLED=//p' | head -n 1
)"
current_flag="$(
  printf '%s\n' "$flag_file" | sed -n 's/^DEPLOY_HASH=//p' | head -n 1
)"
current_revision="$(
  printf '%s\n' "$flag_file" | sed -n 's/^DEPLOY_REVISION=//p' | head -n 1
)"

case "$deploy_enabled" in
  1) ;;
  0|"")
    echo "Deployment is disabled in deploy.flag."
    exit 0
    ;;
  *)
    echo "Invalid DEPLOY_ENABLED value in deploy.flag: $deploy_enabled" >&2
    exit 1
    ;;
esac

if [[ -z "$secret" ]]; then
  echo "Missing deployment secret in $deploy_root/.deploy.env." >&2
  exit 1
fi

deploy_hour="$(TZ="Asia/Calcutta" date +%Y%m%d%H)"
expected_flag="$(
  printf '%s' "${secret}${deploy_hour}" | sha256sum | cut -c1-20
)"

if [[ "$current_flag" != "$expected_flag" && "${1:-}" != "force" ]]; then
  echo "Deployment flag is not valid for the current hour."
  exit 0
fi

deployment_id="${current_revision:-$current_flag}"
case "$deployment_id" in
  *[!0-9a-fA-F]*|"")
    echo "Invalid deployment revision in deploy.flag." >&2
    exit 1
    ;;
esac
if [[ "${1:-}" != "force" ]] &&
  grep -Fxq "$deployment_id" "$last_deploy" 2>/dev/null; then
  echo "Deployment already completed for the current flag."
  exit 0
fi

work_dir="$(mktemp -d "$deploy_root/deploy.XXXXXX")"
trap 'rm -rf "$work_dir"' EXIT

archive="$work_dir/robot.zip"
curl -fsSL "$archive_url" -o "$archive"
unzip -q "$archive" -d "$work_dir"

source_dir="$work_dir/bg4-robot/bg4"
cd "$source_dir"
mvn -B clean install -P fatjar

install -m 755 deploy_script.sh "$deploy_root/deploy_script.sh"
install -m 755 deploy_poll.sh "$deploy_root/deploy_poll.sh"

if [[ -f "$app_pid_file" ]]; then
  old_pid="$(cat "$app_pid_file" 2>/dev/null || true)"
  if [[ "$old_pid" =~ ^[0-9]+$ ]] && kill -0 "$old_pid" 2>/dev/null; then
    kill "$old_pid"
    for _ in {1..40}; do
      kill -0 "$old_pid" 2>/dev/null || break
      sleep 0.25
    done
  fi
  rm -f "$app_pid_file"
fi

# Migrate instances started by the old script, which did not record a PID.
legacy_pids="$(pgrep -f '[o]rg\.spo\.ifs\.template\.Main' || true)"
for legacy_pid in $legacy_pids; do
  if [[ "$legacy_pid" =~ ^[0-9]+$ ]] && kill -0 "$legacy_pid" 2>/dev/null; then
    kill "$legacy_pid"
  fi
done

releases_dir="$deploy_root/releases"
release_dir="$releases_dir/$deployment_id"
mkdir -p "$releases_dir"
rm -rf "$release_dir"
mv "$source_dir" "$release_dir"

(
  cd "$release_dir"
  exec java \
    -Duser.dir="$release_dir" \
    --add-opens java.base/java.lang=ALL-UNNAMED \
    -cp 'target/bg4-b1.6.2.jar:src/main/resources/*:target/lib/*' \
    org.spo.ifs.template.Main
) >>"$deploy_root/bg4.log" 2>&1 &
new_pid="$!"
printf '%s\n' "$new_pid" >"$app_pid_file"

sleep 5
if ! kill -0 "$new_pid" 2>/dev/null; then
  echo "Application exited during startup. See $deploy_root/bg4.log." >&2
  exit 1
fi

printf '%s\n' "$deployment_id" >"$last_deploy.tmp"
mv "$last_deploy.tmp" "$last_deploy"
echo "Deployment completed."
