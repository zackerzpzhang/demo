# AGENTS.md

## Build & run (Maven only)

- Maven-only project (`pom.xml`); no Gradle files. Build with `mvn`.
- Compilation targets Java 25 via `--release 25`; the compiler uses `${java25.home}` (defaults to current `java.home`). Maven must run on JDK 25 (Temurin 25 is installed at `/Users/zhangzhiping/opencode/temurin-25.jdk/Contents/Home`, with a symlink at `~/Library/Java/JavaVirtualMachines/temurin-25.jdk` and is the system default).
- Build jar: `mvn -DskipTests package` -> `target/demo-0.0.1-SNAPSHOT.jar`
- Run with default H2 profile: `java -jar target/demo-0.0.1-SNAPSHOT.jar`
- Put JVM `-D` flags **before** `-jar`: `java -Dspring.profiles.active=postgres -jar target/demo-0.0.1-SNAPSHOT.jar` (after `-jar` the JVM treats the next token as the jar filename).
- `postgres` profile reads `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` (see `application-postgres.properties`).
- `prod` profile (`application-prod.properties`) only overrides JPA settings and leaves the H2 datasource from `application.properties` active unless you configure a real DB there.

## Tests

- `mvn test` runs the suite. Single test: `mvn -Dtest=BookApiIntegrationTest test`
- Surefire `<includes>` is only `**/*Test.java`, so `DemoApplicationTests` (ends in `Tests`) is compiled but **never executed**.
- `BookApiIntegrationTest` boots Spring Boot on a random port with in-memory H2 (no Docker/Postgres required) and runs a DTO-based CRUD + search smoke test; `BookService.init()` seeds 2 books when the table is empty.

## Architecture

- Single module, root package `com.example.demo`; Spring Boot 4.2.0, Spring Data JPA + H2, Spring Modulith 2.2.0, springdoc 3.3.0.
- `book/`: `BookController` exposes `/api/books` (paged list, `?q=` search, get, create, update, delete); `BookService` has business logic; `BookEntity` is the JPA entity (`books` table, `ddl-auto=update`); `BookRepository` is the Spring Data repo.
- API I/O uses `book/dto/BookRequest` and `BookResponse` (including in `BookApiIntegrationTest`); `BookEntity` is the only book model.
- `book/mapper/BookMapper` is a MapStruct interface; `BookMapperImpl` is generated into `target/generated-sources/annotations`. Edit the interface, never generated code.
- `health/StartupIndicator` writes `target/startup-indicator.txt` on `ApplicationReadyEvent`. `GlobalExceptionHandler` is a `@RestControllerAdvice` returning JSON error bodies.
- Endpoints: `/health`, `/swagger-ui.html`, H2 console `/h2-console`. Default profile enables Hibernate SQL debug logging and disables Spring Boot Docker Compose auto-start (`spring.docker.compose.enabled=false`).

## Gotchas

- `compose.yaml` is empty (`services: {}`) and shadows `docker-compose.yml`, which defines the `postgres` service. Start Postgres with `docker compose -f docker-compose.yml up -d`.
- `scripts/run_with_postgres.sh` is not executable (run `bash scripts/run_with_postgres.sh`), needs `mvn` and `jq`, and calls plain `docker compose` which hits the empty `compose.yaml`. Prefer starting the DB with `-f docker-compose.yml` and running the jar manually.
- Lombok is not on the default compile classpath; it exists only in the optional `-Pwith-lombok` Maven profile and current source does not use it. Write plain Java unless deliberately enabling that profile.
- No linter, formatter, or CI config exists. Root `build*.log`, `rebuild*.log`, and `test-run*.log` are stale debugging artifacts (old checkout paths), not authoritative docs.
