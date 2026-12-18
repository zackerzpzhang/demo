PostgreSQL setup for demo application

1) Local Postgres using psql (example)

# Create a database and user (run as a postgres superuser):
psql -U postgres -c "CREATE USER demo_user WITH PASSWORD 'secret';"
psql -U postgres -c "CREATE DATABASE demo OWNER demo_user;"
psql -U postgres -c "GRANT ALL PRIVILEGES ON DATABASE demo TO demo_user;"

# Export env vars for the app (example):
export DB_HOST=localhost
export DB_PORT=5432
export DB_NAME=demo
export DB_USER=demo_user
export DB_PASSWORD=secret

2) Docker Compose (quickstart)

version: '3.8'
services:
  db:
    image: postgres:15
    environment:
      POSTGRES_DB: demo
      POSTGRES_USER: demo_user
      POSTGRES_PASSWORD: secret
    ports:
      - "5432:5432"
    volumes:
      - pgdata:/var/lib/postgresql/data

volumes:
  pgdata:

# Run it:
# docker compose up -d

3) Run the Spring Boot app with the "postgres" profile

# Using environment variables (recommended):
SPRING_PROFILES_ACTIVE=postgres java -jar target/demo-0.0.1-SNAPSHOT.jar

# Or with system property and exported DB_* env vars:
# mvn -DskipTests package
# DB_HOST=localhost DB_PORT=5432 DB_NAME=demo DB_USER=demo_user DB_PASSWORD=secret mvn spring-boot:run -Dspring-boot.run.profiles=postgres

4) Verify

# Check /api/books to create a book and ensure it persists after app restarts.
curl -sS http://localhost:8080/api/books | jq .

# Connect via psql to check rows:
psql -h localhost -U demo_user -d demo -c "select * from books;"

