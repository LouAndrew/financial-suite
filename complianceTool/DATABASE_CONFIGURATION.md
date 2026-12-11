# Database configuration

The application connects to the local PostgreSQL database `postgres` by
default. Set the credentials for your PostgreSQL installation in
`~/.farmsms-compliance.properties`:

```properties
compliance.db.url=jdbc:postgresql://localhost:5432/postgres
compliance.db.user=postgres
compliance.db.password=replace-with-your-postgres-password
```

Replace the example password with the password configured for that PostgreSQL
user. Keep this file private and out of source control; on Linux, restrict access
with `chmod 600 ~/.farmsms-compliance.properties`.

Alternatively, supply `COMPLIANCE_DB_URL`, `COMPLIANCE_DB_USER`, and
`COMPLIANCE_DB_PASSWORD` as environment variables, or use Java properties
`compliance.db.url`, `compliance.db.user`, and `compliance.db.password`.
System properties take precedence over environment variables, which take
precedence over the settings file.
