# TeacherUtils

Standalone teacher utility project.

This project contains the grade CSV upload utility extracted from `KtorFramework`. It accepts CSV input and generates a styled HTML grade sheet. It is a normal IntelliJ Gradle project: open this folder directly and use Java 21 as the Gradle JVM.

## Layout

```text
backend/   Small Kotlin/Ktor backend for health checks, static frontend hosting, and /api/generateHTML plus /api/generateCSV
webapp/    Angular grade calculator frontend
deploy/    Generated package output from packageTeacherUtils
```

## Local Development

Install frontend dependencies once:

```powershell
cd webapp
npm install
```

Run the frontend dev server:

```powershell
npm run start
```

Run backend tests:

```powershell
.\gradlew.bat backend:test --console=plain
```

Package frontend and backend together:

```powershell
.\gradlew.bat packageTeacherUtils --console=plain
```

The package task writes:

```text
deploy/teacher-utils.jar
deploy/app/browser/
```

Run the packaged backend from `deploy`:

```powershell
cd deploy
java -jar teacher-utils.jar
```

## Runtime Config

Optional config keys can be provided as environment variables, JVM system properties, or in `config.properties`:

```text
APP_ENV=production
CORS_ALLOWED_ORIGINS=https://teacher.maximilian-seewald.de
GRADE_UPLOAD_MAX_BYTES=1048576
GRADE_UPLOAD_MAX_ROWS=10000
GRADE_UPLOAD_MAX_POINTS=10000
RATE_LIMIT_WINDOW_SECONDS=60
RATE_LIMIT_MAX_REQUESTS=120
```

## GitHub Actions Deployment

The `CI` workflow builds and packages only TeacherUtils. After `CI` succeeds on `master`, `Deploy TeacherUtils Web Server` deploys the package to the shared web server.

Required repository variables:

```text
WEB_DEPLOY_HOST
WEB_DEPLOY_PORT
TEACHER_DEPLOY_DIR
TEACHER_BACKEND_HOST
TEACHER_BACKEND_PORT
```

Required repository secrets:

```text
WEB_DEPLOY_USERNAME
WEB_DEPLOY_PASSWORD
```

`TEACHER_BACKEND_PORT` should be `8092` for the planned Apache configuration.
