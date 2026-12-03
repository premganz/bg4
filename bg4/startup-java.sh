#!/usr/bin/env bash

set -e

DEBUG=false
if [[ "${1:-}" == "-d" ]]; then
  DEBUG=true
elif [[ $# -gt 0 ]]; then
  echo "Usage: $0 [-d]" >&2
  exit 2
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

mvn clean package

DEBUG_PORT="${BG4_DEBUG_PORT:-5005}"
JAVA_DEBUG_ARGS=()

if "$DEBUG"; then
  JAVA_DEBUG_ARGS+=("-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=127.0.0.1:${DEBUG_PORT}")
  echo "Debugger listening on localhost:$DEBUG_PORT"
fi

exec java \
  "${JAVA_DEBUG_ARGS[@]}" \
  -Duser.dir="$SCRIPT_DIR" \
  --add-opens java.base/java.lang=ALL-UNNAMED \
  -cp 'target/classes:src/main/resources:target/lib/*' \
  org.spo.ifs.template.Main