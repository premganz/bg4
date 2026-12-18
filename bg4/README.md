# bg4

## Start

Build and start both application instances:

```sh
./startup-java.sh
```

The application listens on ports 8089 and 8090.

Pass `-d` to expose a local JVM debugger on port 5005:

```sh
./startup-java.sh -d
```

Then run **Attach to bg4** from the VS Code Run and Debug view. Override the
port when needed:

```sh
BG4_DEBUG_PORT=5006 ./startup-java.sh -d
```

## Deploy to an AWS EC2 instance

The GitHub Actions pipeline is defined in
[`../.github/workflows/deploy-ec2.yml`](../.github/workflows/deploy-ec2.yml).
It runs for pushes to `robot`, and can also be started manually from the
Actions tab. This is GitHub's equivalent of a root `.gitlab-ci.yml`; unlike
GitLab CI, GitHub Actions workflow files live under `.github/workflows/`.

Enable the repository pre-commit checks after cloning:

```sh
git config core.hooksPath .githooks
```

After the Maven build succeeds, the workflow updates `bg4/deploy.flag` as a
property file:

```properties
DEPLOY_ENABLED=1
DEPLOY_HASH=<20-character hash>
DEPLOY_REVISION=<git commit revision>
POLL_INTERVAL=600
```

`DEPLOY_ENABLED=1` permits deployment; change it to `0` to pause automatic
deployments. `DEPLOY_HASH` is the first 20 characters of SHA-256 over the deployment secret
and the current hour in the `Asia/Calcutta` timezone. `DEPLOY_REVISION` uniquely
identifies the triggering commit, so multiple pushes in one hour each deploy.
`POLL_INTERVAL` controls
the EC2 polling delay in seconds. Changes to `deploy.flag` also run the
workflow, so toggling `DEPLOY_ENABLED` takes effect immediately. The workflow
does not create another commit when the generated flag is unchanged.

Add a repository or `production` environment secret named `DEPLOY_SECRET`. It
must have exactly the same value as the lower-case `secret` environment variable
used by `deploy_script.sh` on EC2. Do not commit the secret itself.

Set the optional GitHub repository variable `DEPLOY_POLL_INTERVAL` to change
the polling delay. It defaults to `600` and cannot be less than `60`.

The EC2 machine continues to control when it downloads and deploys the
repository, so inbound port 22 does not need to be opened for GitHub Actions.
Keep the deployment polling scripts in `/home/ubuntu/leafycampus` and create a
private environment file containing the same secret:

```sh
cd /home/ubuntu/leafycampus
printf 'secret=%q\n' 'replace-with-deploy-secret' > .deploy.env
chmod 600 .deploy.env
```

Copy the updated `deploy_script.sh` and `deploy_poll.sh` from the repository to
that directory once during initial setup, then restart `deploy_poll.sh`.
After that, successful deployments automatically refresh these scripts from
the downloaded revision.

Run the poller manually with the following command. It checks every 10 minutes
by default:

```sh
nohup ./deploy_poll.sh > deploy-poll.log 2>&1 &
```

The poller requires no crontab. It calls `deploy_script.sh`, which deploys only
when the flag is valid for the current `Asia/Calcutta` hour. The last processed
flag is stored in `/home/ubuntu/leafycampus/last-deploy.flag`, so one flag is
not deployed repeatedly during polling. After each check, the poller reads
`POLL_INTERVAL` from the same `deploy.flag` file.

Successful deployments replace the EC2 copies of `deploy_script.sh` and
`deploy_poll.sh` with the versions from the downloaded revision. Changes to
the poller take effect on the next restart. Built revisions remain under
`/home/ubuntu/leafycampus/releases`, and `bg4.pid` ensures only that
application process is stopped.

Each deployment uses the CMS tree downloaded at
`bg4-robot/bg4/src/main/resources/data-cms`. The deployment script does not run
`CmsUtils` or recreate files from the schema.

## Development mode

Start the development watcher from the `bg4` project directory:

```sh
./startup-dev.sh
```

Pass `-d` to retain debugging across watcher-triggered restarts. VS Code may
need to be reattached after a Java/Groovy change:

```sh
./startup-dev.sh -d
```

Development mode serves web resources directly from `src/main/resources/webapp`
and disables Thymeleaf template caching, so HTML, CSS, JavaScript, and CMS
resource changes are available after refreshing the browser. Java, Groovy, and
`pom.xml` changes trigger an incremental Maven build and an application restart.

The watcher requires Linux `inotifywait`.

Runtime environment selection is controlled with `BG4_PROFILE`. Development is
the default and has no authentication:

```sh
BG4_PROFILE=development ./startup-dev.sh
```

`production` uses ports 8089 and 8090, while `staging` defaults to 8189 and
8190. Override ports and CMS repository paths when needed:

```sh
BG4_PROFILE=staging \
BG4_PRIMARY_PORT=8189 \
BG4_SECONDARY_PORT=8190 \
BG4_CMS1_DIR=/srv/bg4/staging/cms1 \
BG4_CMS2_DIR=/srv/bg4/staging/cms2 \
java ...
```

Staging and production require every request to authenticate against
`security-staging.properties` or `security-production.properties`. The only
accepted username is `admin`. It is defined in code and not stored in the
properties files. Each file contains generic `authN` entries whose values are
the full SHA-256 hash of the password or only its first ten hexadecimal
characters:

```sh
printf '%s' 'PASSWORD' | sha256sum | awk '{print $1}'
```

The result must be placed in the selected profile file as:

```properties
auth1=<64-character-sha256-hash>
```

Development remains unrestricted. The application accepts either a 10- or
64-character value but compares only the first 10 characters.

## Staging and production deployment

GitHub Actions credentials must be configured separately from Codespace
secrets. In **GitHub repository Settings > Secrets and variables > Actions**,
create these repository secrets:

- `AWS_ACCESS_KEY`
- `AWS_ACCESS_KEY_SECRET`

Secrets added under Codespaces are injected only into Codespaces and are not
available to GitHub Actions. The staging workflow maps the two Actions secrets
to AWS's standard `AWS_ACCESS_KEY_ID` and `AWS_SECRET_ACCESS_KEY` variables.

Deploy the current project tree to the EC2 instance through AWS SSM:

```sh
./deploy-environment.sh staging i-0f1df43aaaac5b72c
./deploy-environment.sh production i-0f1df43aaaac5b72c
```

Staging uses ports 8189/8190 behind public HTTP port 8080. Production uses
8089/8090 behind public HTTP port 80. The application services are named
`bg4-staging` and `bg4-production`.

In GitHub Codespaces, development mode automatically makes ports 8089 and 8090
public after they become available. VS Code port prompts are silenced for these
ports. The debug port is not forwarded or published.
