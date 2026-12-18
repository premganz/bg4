#!/usr/bin/env bash

set -euo pipefail

DISPLAY_NUMBER="${UTILITY_DISPLAY:-99}"
DISPLAY=":${DISPLAY_NUMBER}"
VNC_PORT="${UTILITY_VNC_PORT:-5900}"
NOVNC_PORT="${UTILITY_NOVNC_PORT:-6080}"
CHROME_URL="${1:-${UTILITY_URL:-}}"
SCREEN_SIZE="${UTILITY_SCREEN_SIZE:-1920x1080x24}"
PROFILE_DIR="${UTILITY_CHROME_PROFILE:-${HOME}/.config/bg4-utility-chrome}"
RUN_DIR="${UTILITY_RUN_DIR:-/tmp/bg4-utility-starter}"
NOVNC_ROOT="${UTILITY_NOVNC_ROOT:-/usr/share/novnc}"
PID_FILE="${UTILITY_PID_FILE:-${RUN_DIR}/utility-starter.pid}"

PIDS=()

require_command() {
  if ! command -v "$1" >/dev/null 2>&1; then
    echo "Required command not found: $1" >&2
    exit 1
  fi
}

stop_processes() {
  local pid
  for pid in "${PIDS[@]}"; do
    if kill -0 "$pid" 2>/dev/null; then
      kill "$pid" 2>/dev/null || true
    fi
  done
  wait 2>/dev/null || true
  rm -f "$PID_FILE"
}

trap stop_processes EXIT INT TERM

if [[ -z "$CHROME_URL" ]]; then
  echo "Usage: $0 <url>" >&2
  echo "Or set UTILITY_URL to the AWS/public site URL." >&2
  exit 2
fi

require_command Xvfb
require_command x11vnc
require_command websockify
require_command google-chrome

mkdir -p "$RUN_DIR" "$PROFILE_DIR"

if [[ -f "$PID_FILE" ]]; then
  existing_pid="$(cat "$PID_FILE" 2>/dev/null || true)"
  if [[ "$existing_pid" =~ ^[0-9]+$ ]] && kill -0 "$existing_pid" 2>/dev/null; then
    echo "Utility browser is already running with PID $existing_pid." >&2
    exit 1
  fi
  rm -f "$PID_FILE"
fi
printf '%s\n' "$$" >"$PID_FILE"

if pgrep -f "Xvfb ${DISPLAY}" >/dev/null 2>&1; then
  echo "Display ${DISPLAY} is already in use." >&2
  exit 1
fi

if pgrep -f "x11vnc.*-rfbport ${VNC_PORT}" >/dev/null 2>&1; then
  echo "VNC port ${VNC_PORT} is already in use." >&2
  exit 1
fi

if pgrep -f "websockify.*${NOVNC_PORT}" >/dev/null 2>&1; then
  echo "noVNC port ${NOVNC_PORT} is already in use." >&2
  exit 1
fi

if [[ ! -f "$NOVNC_ROOT/vnc.html" ]]; then
  echo "noVNC web files not found at: $NOVNC_ROOT" >&2
  exit 1
fi

Xvfb "$DISPLAY" -screen 0 "$SCREEN_SIZE" \
  -nolisten tcp -ac >"$RUN_DIR/xvfb.log" 2>&1 &
PIDS+=("$!")

for _ in {1..40}; do
  if DISPLAY="$DISPLAY" xdpyinfo >/dev/null 2>&1; then
    break
  fi
  if ! kill -0 "${PIDS[0]}" 2>/dev/null; then
    echo "Xvfb failed to start. See $RUN_DIR/xvfb.log" >&2
    exit 1
  fi
  sleep 0.25
done

if command -v openbox >/dev/null 2>&1; then
  DISPLAY="$DISPLAY" openbox >"$RUN_DIR/openbox.log" 2>&1 &
  PIDS+=("$!")
fi

x11vnc -display "$DISPLAY" -rfbport "$VNC_PORT" -localhost -forever -shared \
  -nopw -noxdamage >"$RUN_DIR/x11vnc.log" 2>&1 &
PIDS+=("$!")

websockify --web="$NOVNC_ROOT" \
  "$NOVNC_PORT" "127.0.0.1:${VNC_PORT}" >"$RUN_DIR/novnc.log" 2>&1 &
PIDS+=("$!")

if [[ -n "${CODESPACE_NAME:-}" ]] && command -v gh >/dev/null 2>&1; then
  gh codespace ports visibility "${NOVNC_PORT}:private" \
    -c "$CODESPACE_NAME" >/dev/null 2>&1 || true
fi

DISPLAY="$DISPLAY" google-chrome \
  --no-sandbox \
  --disable-dev-shm-usage \
  --disable-gpu \
  --user-data-dir="$PROFILE_DIR" \
  "$CHROME_URL" >"$RUN_DIR/chrome.log" 2>&1 &
PIDS+=("$!")

CHROME_PID="${PIDS[-1]}"

echo "Utility browser started."
echo "  Chrome URL: $CHROME_URL"
echo "  Display:    $DISPLAY"
echo "  VNC port:   $VNC_PORT (loopback only)"
echo "  noVNC URL:  http://localhost:${NOVNC_PORT}/vnc.html?autoconnect=true"
if [[ -n "${CODESPACE_NAME:-}" ]]; then
  echo "  Remote URL: https://${CODESPACE_NAME}-${NOVNC_PORT}.app.github.dev/vnc.html?autoconnect=true"
fi
echo "  Logs:       $RUN_DIR"
echo "Press Ctrl+C to stop Xvfb, VNC, noVNC, and Chrome."

wait "$CHROME_PID"
