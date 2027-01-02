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

## Invoice and product workflows

The invoice screen supports CSV and Excel `.xlsx` imports. The first row must
contain headers. Invoice files use one row per line and group lines with the
same `invoice_number`. Required columns are:

```text
invoice_number,customer_tin,description,quantity,unit_price,vat_rate_id,vat_percent
```

Optional columns are `issue_date`, `due_date`, `currency`, and `payment_terms`.
Dates may be ISO (`YYYY-MM-DD`) or Excel serial dates. Invoice imports validate
all rows and database references before committing; imported invoices remain
`DRAFT` for review and are not submitted automatically.

Product imports require `code,name,unit_price,vat_rate_id`. The `code` field is
used as the product/commodity code shown by the application. Existing matching
codes are updated; new codes are inserted. Both import types are transactional,
so a file with invalid data is not partially applied. Excel imports read the
first worksheet.

The invoice screen also has recurring schedules (weekly, monthly, quarterly,
and yearly). A schedule uses a customer TIN and one or more invoice lines. Use
**Generate due drafts** to create drafts for due periods; this is a manual
action, and generated invoices are not automatically submitted. The recurring
schedule tables are created when the recurring-invoice screen is opened.

The dashboard reports the share of invoices with status `SUBMITTED`, pending
and failed submission-queue counts, and products with an empty product code.
