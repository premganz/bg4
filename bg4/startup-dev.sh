#!/usr/bin/env bash

set -euo pipefail

DEBUG=false
if [[ "${1:-}" == "-d" ]]; then
  DEBUG=true
elif [[ $# -gt 0 ]]; then
  echo "Usage: $0 [-d]" >&2
  exit 2
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

APP_PID=
DEBUG_PORT="${BG4_DEBUG_PORT:-5005}"
PROFILE="${BG4_PROFILE:-development}"
case "$PROFILE" in
  staging)
    DEFAULT_PRIMARY_PORT=8189
    DEFAULT_SECONDARY_PORT=8190
    ;;
  development|dev|production)
    DEFAULT_PRIMARY_PORT=8089
    DEFAULT_SECONDARY_PORT=8090
    ;;
  *)
    echo "Unsupported BG4_PROFILE: $PROFILE" >&2
    exit 2
    ;;
esac
PRIMARY_PORT="${BG4_PRIMARY_PORT:-$DEFAULT_PRIMARY_PORT}"
SECONDARY_PORT="${BG4_SECONDARY_PORT:-$DEFAULT_SECONDARY_PORT}"
JAVA_DEBUG_ARGS=()

stop_app() {
  if [[ -n "$APP_PID" ]] && kill -0 "$APP_PID" 2>/dev/null; then
    kill "$APP_PID"
    wait "$APP_PID" 2>/dev/null || true
  fi
  APP_PID=
}

start_app() {
  java \
    "${JAVA_DEBUG_ARGS[@]}" \
    -Dbg4.dev=true \
    -Dbg4.webapp.resourceBase="$SCRIPT_DIR/src/main/resources/webapp" \
    -Duser.dir="$SCRIPT_DIR" \
    --add-opens java.base/java.lang=ALL-UNNAMED \
    -cp 'target/classes:src/main/resources:target/lib/*' \
    org.spo.ifs.template.Main &
  APP_PID=$!
}

wait_for_app() {
  for _ in {1..40}; do
    if ! kill -0 "$APP_PID" 2>/dev/null; then
      wait "$APP_PID" 2>/dev/null || true
      echo "Application exited during startup." >&2
      return 1
    fi

    if (exec 3<>"/dev/tcp/127.0.0.1/${PRIMARY_PORT}") 2>/dev/null \
        && (exec 3<>"/dev/tcp/127.0.0.1/${SECONDARY_PORT}") 2>/dev/null; then
      return 0
    fi
    sleep 0.5
  done

  echo "Application did not open ports ${PRIMARY_PORT} and ${SECONDARY_PORT}." >&2
  return 1
}

publish_web_ports() {
  if [[ -z "${CODESPACE_NAME:-}" ]]; then
    return 0
  fi
  if ! command -v gh >/dev/null 2>&1; then
    echo "Warning: gh is unavailable; ports 8089 and 8090 cannot be published." >&2
    return 1
  fi

  for _ in {1..20}; do
    if (exec 3<>"/dev/tcp/127.0.0.1/${PRIMARY_PORT}") 2>/dev/null \
        && (exec 3<>"/dev/tcp/127.0.0.1/${SECONDARY_PORT}") 2>/dev/null; then
      if gh codespace ports visibility \
          "${PRIMARY_PORT}:public" "${SECONDARY_PORT}:public" \
          -c "$CODESPACE_NAME" >/dev/null 2>&1; then
        local visibility
        visibility="$(
          gh codespace ports -c "$CODESPACE_NAME" --json sourcePort,visibility \
            --jq ".[] | select(.sourcePort == ${PRIMARY_PORT} or .sourcePort == ${SECONDARY_PORT}) | \"\\(.sourcePort):\\(.visibility)\"" \
            2>/dev/null
        )"
        if ! grep -qx "${PRIMARY_PORT}:public" <<<"$visibility" \
            || ! grep -qx "${SECONDARY_PORT}:public" <<<"$visibility"; then
          echo "Warning: ports did not retain public visibility; retrying." >&2
          sleep 1
          continue
        fi
        echo "Ports ${PRIMARY_PORT} and ${SECONDARY_PORT} are public."
        return 0
      fi
      echo "Warning: could not make ports ${PRIMARY_PORT} and ${SECONDARY_PORT} public; retrying." >&2
    fi
    sleep 1
  done

  echo "Error: application ports could not be published." >&2
  return 1
}

cleanup() {
  stop_app
}
trap cleanup EXIT INT TERM

echo "Building application..."
if ! mvn package -DskipTests; then
  echo "Build failed; application was not started." >&2
  exit 1
fi

if "$DEBUG"; then
  JAVA_DEBUG_ARGS+=("-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=127.0.0.1:${DEBUG_PORT}")
  echo "Debugger listening on localhost:$DEBUG_PORT"
fi
start_app
if ! wait_for_app; then
  exit 1
fi
if ! publish_web_ports; then
  exit 1
fi

echo "Development mode is running on ports ${PRIMARY_PORT} and ${SECONDARY_PORT}."
echo "Web resources reload on refresh; Java, Groovy, and POM changes rebuild and restart."

exec 3< <(
  inotifywait -m -q -r \
    -e close_write,create,delete,move \
    src/main/java src/main/groovy pom.xml
)

while read -r _ _ _ <&3; do
  while read -r -t 0.2 _ _ _ <&3; do
    :
  done

  echo "Backend change detected; rebuilding..."
  stop_app
  if mvn package -DskipTests; then
    start_app
    if ! wait_for_app; then
      exit 1
    fi
    if ! publish_web_ports; then
      exit 1
    fi
    if "$DEBUG"; then
      echo "Application restarted; reattach the VS Code debugger if needed."
    fi
  else
    echo "Build failed; fix the error and save again to retry." >&2
    exit 1
  fi
done
