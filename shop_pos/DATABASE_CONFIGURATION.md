# PostgreSQL configuration

`shop_pos` connects to the existing `shop_db` database. It does not create or
modify the schema automatically.

Connection settings are read in this order:

1. Java system properties (`shop.db.url`, `shop.db.user`, `shop.db.password`)
2. Environment variables (`SHOP_DB_URL`, `SHOP_DB_USER`, `SHOP_DB_PASSWORD`)
3. `~/.shop_pos.properties`
4. Existing PostgreSQL credentials in `~/.farmsms-compliance.properties` (user/password only)
5. Defaults: `jdbc:postgresql://localhost:5432/shop_db` and user `postgres`

For example, the private properties file can contain:

```properties
shop.db.url=jdbc:postgresql://localhost:5432/shop_db
shop.db.user=postgres
shop.db.password=your-local-password
```

Keep this file outside the repository and restrict its permissions. The same
settings can be supplied through environment variables instead. If no
shop-specific user or password is configured, the app reuses credentials from
the existing ComplianceTool settings file when present; its database URL is
never reused.

The project includes the PostgreSQL JDBC driver in `lib/postgresql-42.7.13.jar`.
Product `selling_price` values are treated as VAT-inclusive. The POS stores the
tax-exclusive subtotal and included VAT separately, while `sale.total` and
`sale_item.line_total` remain the price paid.
