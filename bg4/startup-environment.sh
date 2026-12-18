#!/usr/bin/env bash

set -euo pipefail

PROFILE="${1:-}"
case "$PROFILE" in
  staging|production) ;;
  *)
    echo "Usage: $0 <staging|production>" >&2
    exit 2
    ;;
esac

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

if [[ "$PROFILE" == staging ]]; then
  : "${BG4_PRIMARY_PORT:=8189}"
  : "${BG4_SECONDARY_PORT:=8190}"
else
  : "${BG4_PRIMARY_PORT:=8089}"
  : "${BG4_SECONDARY_PORT:=8090}"
fi

export BG4_PROFILE="$PROFILE"
export BG4_PRIMARY_PORT
export BG4_SECONDARY_PORT
export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:--Xms64m -Xmx512m}"

exec java \
  -Dbg4.profile="$BG4_PROFILE" \
  -Dbg4.primaryPort="$BG4_PRIMARY_PORT" \
  -Dbg4.secondaryPort="$BG4_SECONDARY_PORT" \
  -Duser.dir="$SCRIPT_DIR" \
  --add-opens java.base/java.lang=ALL-UNNAMED \
  -cp 'target/classes:src/main/resources:target/lib/*' \
  org.spo.ifs.template.Main
