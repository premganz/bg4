#!/usr/bin/env bash

set -euo pipefail

RUN_DIR="${UTILITY_RUN_DIR:-/tmp/bg4-utility-starter}"
PID_FILE="${UTILITY_PID_FILE:-${RUN_DIR}/utility-starter.pid}"

if [[ ! -f "$PID_FILE" ]]; then
  echo "Utility services are not running (PID file not found)." >&2
  exit 1
fi

pid="$(cat "$PID_FILE")"
if [[ ! "$pid" =~ ^[0-9]+$ ]]; then
  echo "Invalid utility PID file: $PID_FILE" >&2
  exit 1
fi

if ! kill -0 "$pid" 2>/dev/null; then
  rm -f "$PID_FILE"
  echo "Utility services were already stopped."
  exit 0
fi

kill "$pid"

for _ in {1..40}; do
  if ! kill -0 "$pid" 2>/dev/null; then
    break
  fi
  sleep 0.25
done

if kill -0 "$pid" 2>/dev/null; then
  echo "Utility services did not stop after 10 seconds." >&2
  exit 1
fi

echo "Utility services stopped."
