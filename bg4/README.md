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
It runs for pushes to `main` or `master`, and can also be started manually from
the Actions tab. This is GitHub's equivalent of a root `.gitlab-ci.yml`; unlike
GitLab CI, GitHub Actions workflow files live under `.github/workflows/`.

After the Maven build succeeds, the workflow updates `bg4/deploy.flag` with the
first 20 characters of SHA-256 over the deployment secret and the current hour
in the `Asia/Calcutta` timezone. This matches the trigger checked by the
existing EC2 `deploy_script.sh`. Commits that change only `deploy.flag` are
ignored by the workflow to prevent a trigger loop.

Add a repository or `production` environment secret named `DEPLOY_SECRET`. It
must have exactly the same value as the lower-case `secret` environment variable
used by `deploy_script.sh` on EC2. Do not commit the secret itself.

The EC2 machine continues to control when it downloads and deploys the
repository, so inbound port 22 does not need to be opened for GitHub Actions.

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

In GitHub Codespaces, development mode automatically makes ports 8089 and 8090
public after they become available. VS Code port prompts are silenced for these
ports. The debug port is not forwarded or published.
