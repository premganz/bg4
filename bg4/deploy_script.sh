#!/bin/bash

set -u

deploy_root=/home/ubuntu/leafycampus
deploy_hour=$(TZ="Asia/Calcutta" date +%Y%m%d%H)
secret=${secret:-${DEPLOY_SECRET:-}}
hash=$(echo -n "${secret}${deploy_hour}" | sha256sum | cut -c1-20)
last_deploy="$deploy_root/last-deploy.flag"

echo "$hash"

flag_file=$(curl -fsSL \
  https://raw.githubusercontent.com/premganz/bg4/robot/bg4/deploy.flag)
current_flag=$(printf '%s\n' "$flag_file" |
  sed -n 's/^DEPLOY_HASH=//p')

if [ "$current_flag" = "$hash" ] || [ "${1:-}" = "7" ]; then
  if [ "${1:-}" != "7" ] && grep -q "^${current_flag}$" "$last_deploy" 2>/dev/null; then
    echo "Deployment already completed for the current flag."
    exit 0
  fi

  echo "Found flag."
  cd "$deploy_root" || exit 1
  rm -rf master.zip bg4-robot
  wget https://github.com/premganz/bg4/archive/refs/heads/robot.zip -O master.zip
  unzip master.zip

  cd bg4-robot/bg4 || exit 1
  mvn clean install -P fatjar || exit 1

  killall java 2>/dev/null
  sleep 5
  java -cp \
    target/bg4-b1.6.2.jar:src/main/resources/*:target/lib/* \
    org.spo.ifs.template.Main >> "$deploy_root/bg4.log" 2>&1 &

  echo "$current_flag" > "$last_deploy"
fi

echo "Done"
