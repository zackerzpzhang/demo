-- Create user and database for the demo application
-- Run as a superuser (e.g. psql -U postgres -f create_postgres.sql)

CREATE USER demo_user WITH PASSWORD 'secret';
CREATE DATABASE demo OWNER demo_user;
GRANT ALL PRIVILEGES ON DATABASE demo TO demo_user;

-- After starting the app (with spring.jpa.hibernate.ddl-auto=update) the 'books' table will be created automatically.

