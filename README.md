# Demo Spring Boot Book API

Requires JDK 25 and Maven (project compiles with `--release 25`).

Run in dev (H2 in-memory):

```
mvn -DskipTests package
java -jar target/demo-0.0.1-SNAPSHOT.jar
```

Run in prod (use application-prod.properties - edit DB settings):

```
mvn -DskipTests package
java -Dspring.profiles.active=prod -jar target/demo-0.0.1-SNAPSHOT.jar
```

OpenAPI/Swagger UI is available at `/swagger-ui.html` (springdoc) when app is running.

