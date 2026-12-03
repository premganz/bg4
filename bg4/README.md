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
