# Castro Modulith Hello World

A minimal Spring Boot application with a Spring Modulith `hello` module. The module keeps its controller, Thymeleaf template, JavaScript, and CSS together under `src/main/java/com/castro/castro_modulith/hello`.

## Requirements

- Java 17 or newer
- Node.js 18.20.8 and npm 10.8.2 (the Maven build installs these versions locally)

## Dev

Start dev server and then start application with `-Dspring.profiles.active=dev`

```bash
# generate needed manifest.json
bun run build

# run in dev mode
bun dev
```

Cleans and packs into an uber-jar

```bash
mvn clean package && java -jar .\target\castro_modulith-0.0.1-SNAPSHOT.jar
```


## Build and run

The Maven build installs Node.js, runs the Vite production build, copies the module's template and generated assets into the application, and then packages everything:

```powershell
.\mvnw.cmd clean package
```

Run the application with:

```powershell
.\mvnw.cmd spring-boot:run
```

Open <http://localhost:8080> to see the Thymeleaf-rendered page.

Login sessions are stored in the SQLite database at `data/castro.db` and survive application restarts while the session is unexpired and the browser retains its session cookie. Logging out invalidates the session; closing the browser may discard the cookie. The database path is relative to the application's working directory.

## Email

You should configure email settings on an .env file

```properties
MAIL_HOST=
MAIL_PORT=
MAIL_USERNAME=
MAIL_PASSWORD=
```

## Sentry

Set `SENTRY_DSN` in `.env` to the DSN for your Sentry or GlitchTip project. 

With no DSN, reporting is disabled. 

Remember to add https to server if server has none!


## Vite development server

Install frontend dependencies and start Vite in one terminal:

```powershell
npm ci
npm run dev
```

Start Spring Boot in another terminal with the Vite development URL configured:

```powershell
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.arguments=--app.vite.dev-server-url=http://127.0.0.1:5173'
```

The page then loads the module-local JavaScript and CSS from Vite, including hot module replacement. Without this property, it uses the built assets packaged by Maven.

Shared frontend files live in `src/main/resources/static`: `css/global.css` and `js/global.js` are served by Spring in both development and production. Keep page-specific styles and scripts beside their modules under `src/main/java/com/castro/castro_modulith`; those files are built and hot-reloaded by Vite. The shared static files do not use Vite HMR, so after editing them, rebuild/copy application resources (for example, run `mvn resources:resources`) and refresh the browser.

## Icons

Current SVG icons come from Lucide - https://lucide.dev/icons/
