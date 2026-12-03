# PostgreSQL with one database per microservice created at first start.
# The init script is copied into the image (no bind mount: avoids Windows path/mount issues).
FROM postgres:16-alpine
COPY init-databases.sql /docker-entrypoint-initdb.d/01-init-databases.sql
