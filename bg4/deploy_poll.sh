#!/bin/bash

flag_url=https://raw.githubusercontent.com/premganz/bg4/robot/bg4/deploy.flag

if [ -f /home/ubuntu/leafycampus/.deploy.env ]; then
  . /home/ubuntu/leafycampus/.deploy.env
  export secret
fi

while true; do
  /home/ubuntu/leafycampus/deploy_script.sh
  interval=$(curl -fsSL "$flag_url" |
    sed -n 's/^POLL_INTERVAL=//p')
  case "$interval" in
    ''|*[!0-9]*) interval=600 ;;
  esac
  [ "$interval" -ge 60 ] || interval=600
  sleep "$interval"
done
