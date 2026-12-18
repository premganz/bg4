#!/usr/bin/env bash

set -euo pipefail

PROFILE="${1:-}"
INSTANCE_ID="${2:-${BG4_EC2_INSTANCE_ID:-}}"
REGION="${AWS_REGION:-${AWS_DEFAULT_REGION:-ap-southeast-1}}"

case "$PROFILE" in
  staging)
    PUBLIC_PORT=80
    ;;
  production)
    PUBLIC_PORT=80
    ;;
  *)
    echo "Usage: $0 <staging|production> [instance-id]" >&2
    exit 2
    ;;
esac

if [[ -z "$INSTANCE_ID" ]]; then
  echo "Instance ID is required as the second argument or BG4_EC2_INSTANCE_ID." >&2
  exit 2
fi

instance_details="$(
  aws ec2 describe-instances \
    --region "$REGION" \
    --instance-ids "$INSTANCE_ID" \
    --query 'Reservations[0].Instances[0].[VpcId,SecurityGroups[0].GroupId]' \
    --output text
)"
read -r _ security_group <<<"$instance_details"
if [[ -z "$security_group" || "$security_group" == None ]]; then
  echo "Cannot determine the EC2 security group." >&2
  exit 1
fi

if ! aws ec2 describe-security-groups \
    --region "$REGION" \
    --group-ids "$security_group" \
    --query "SecurityGroups[0].IpPermissions[?FromPort==\`${PUBLIC_PORT}\` && ToPort==\`${PUBLIC_PORT}\` && IpProtocol=='tcp' && IpRanges[?CidrIp=='0.0.0.0/0']] | length(@)" \
    --output text | grep -qx '[1-9][0-9]*'; then
  aws ec2 authorize-security-group-ingress \
    --region "$REGION" \
    --group-id "$security_group" \
    --protocol tcp \
    --port "$PUBLIC_PORT" \
    --cidr 0.0.0.0/0
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$SCRIPT_DIR"
ARCHIVE="$(mktemp --suffix=.tar.gz)"
trap 'rm -f "$ARCHIVE"' EXIT

tar \
  --exclude=target \
  --exclude=.git \
  -C "$PROJECT_DIR" \
  -czf "$ARCHIVE" .

revision="$(git -C "$PROJECT_DIR" rev-parse HEAD)"
account_id="$(aws sts get-caller-identity --query Account --output text)"
deploy_bucket="${BG4_DEPLOY_BUCKET:-bg4-deploy-${account_id}-${REGION}}"
key="bg4/$PROFILE/$revision-$(date +%s).tar.gz"

if ! aws s3api head-bucket --bucket "$deploy_bucket" \
    --region "$REGION" 2>/dev/null; then
  if [[ "$REGION" == us-east-1 ]]; then
    aws s3api create-bucket --bucket "$deploy_bucket" --region "$REGION"
  else
    aws s3api create-bucket --bucket "$deploy_bucket" --region "$REGION" \
      --create-bucket-configuration "LocationConstraint=$REGION"
  fi
fi
aws s3 cp "$ARCHIVE" "s3://$deploy_bucket/$key" --region "$REGION" >/dev/null
archive_url="$(
  aws s3 presign "s3://$deploy_bucket/$key" \
    --region "$REGION" --expires-in 3600
)"

tmp_script="$(mktemp)"
cat >"$tmp_script" <<REMOTE
#!/usr/bin/env bash
set -euo pipefail
profile='$PROFILE'
public_port='$PUBLIC_PORT'
revision='$revision'
release_dir="/home/ubuntu/leafycampus/releases/\$profile-\$revision"
mkdir -p "\$release_dir"
rm -rf "\$release_dir"
mkdir -p "\$release_dir"
cd "\$release_dir"
REMOTE

cat >>"$tmp_script" <<REMOTE
curl -fsSL '$archive_url' -o release.tar.gz
tar -xzf release.tar.gz
rm release.tar.gz
REMOTE

cat >>"$tmp_script" <<'REMOTE'
mvn -B package -DskipTests
cat >"/etc/systemd/system/bg4-$profile.service" <<UNIT
[Unit]
Description=bg4 $profile
After=network-online.target
Wants=network-online.target

[Service]
Type=simple
User=ubuntu
WorkingDirectory=$release_dir
Environment=BG4_PROFILE=$profile
ExecStart=$release_dir/startup-environment.sh $profile
Restart=on-failure
RestartSec=5
UMask=0027

[Install]
WantedBy=multi-user.target
UNIT
cat >"/etc/nginx/sites-available/bg4-$profile" <<NGINX
server {
    listen $public_port;
    listen [::]:$public_port;
    server_name _;
    location / {
        proxy_pass http://127.0.0.1:$([ "$profile" = staging ] && echo 8189 || echo 8089);
        proxy_http_version 1.1;
        proxy_set_header Host \$host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto \$scheme;
    }
}
NGINX
ln -sf "/etc/nginx/sites-available/bg4-$profile" "/etc/nginx/sites-enabled/bg4-$profile"
if [[ "$profile" == staging ]]; then
  rm -f /etc/nginx/sites-enabled/bg4-default \
    /etc/nginx/sites-enabled/bg4-production \
    /etc/nginx/sites-enabled/bg4
else
  rm -f /etc/nginx/sites-enabled/bg4-default \
    /etc/nginx/sites-enabled/bg4-staging \
    /etc/nginx/sites-enabled/bg4
fi
systemctl daemon-reload
systemctl enable "bg4-$profile"
systemctl restart "bg4-$profile"
nginx -t
systemctl reload nginx
for _ in {1..60}; do
  if systemctl is-active --quiet "bg4-$profile"; then
    status="$(
      curl -sS -o /dev/null -w '%{http_code}' \
        "http://127.0.0.1:$([ "$profile" = staging ] && echo 8189 || echo 8089)/" \
        2>/dev/null || true
    )"
    if [[ "$status" == 302 || "$status" == 401 ]]; then
      echo "DEPLOYMENT_OK profile=$profile revision=$revision"
      exit 0
    fi
  fi
  sleep 2
done
systemctl status "bg4-$profile" --no-pager
exit 1
REMOTE

encoded_script="$(base64 -w 0 "$tmp_script")"
parameters="$(printf '{"commands":["%s"]}' \
  "echo '$encoded_script' | base64 -d > /tmp/bg4-deploy-$PROFILE.sh && chmod 700 /tmp/bg4-deploy-$PROFILE.sh && /tmp/bg4-deploy-$PROFILE.sh")"
command_id="$(
  aws ssm send-command \
    --region "$REGION" \
    --instance-ids "$INSTANCE_ID" \
    --document-name AWS-RunShellScript \
    --parameters "$parameters" \
    --query 'Command.CommandId' \
    --output text
)"

aws ssm wait command-executed \
  --region "$REGION" \
  --command-id "$command_id" \
  --instance-id "$INSTANCE_ID"

aws ssm get-command-invocation \
  --region "$REGION" \
  --command-id "$command_id" \
  --instance-id "$INSTANCE_ID" \
  --query '[Status,StandardOutputContent,StandardErrorContent]' \
  --output text

public_ip="$(
  aws ec2 describe-instances \
    --region "$REGION" \
    --instance-ids "$INSTANCE_ID" \
    --query 'Reservations[0].Instances[0].PublicIpAddress' \
    --output text
)"
if [[ "$PROFILE" == staging ]]; then
  echo "Staging URL: http://$public_ip"
else
  echo "Production URL: http://$public_ip"
fi
