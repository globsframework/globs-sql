# globs-sql cookbook

`org.globsframework:globs-sql` (repo `globs-db`) — relational databases driven by GlobTypes: tables,
columns and rows come from types, fields and Globs, and no SQL is written by hand. Read the core cookbook
first. Every snippet is executed by `src/test/java/org/globsframework/sql/doc/CookbookTest.java`: keep the
two in sync.

```java
import org.globsframework.sql.SelectBuilder;
import org.globsframework.sql.SelectQuery;
import org.globsframework.sql.SqlConnection;
import org.globsframework.sql.SqlService;
import org.globsframework.sql.TableRef;
import org.globsframework.sql.annotations.DbFieldName;           // table / column names: globs-sql, not core
import org.globsframework.sql.annotations.DbTableName;
import org.globsframework.sql.annotations.DbMaxCharSize;         // size of a text column
import org.globsframework.sql.constraints.Constraints;
import org.globsframework.sql.drivers.jdbc.JdbcSqlService;
import org.globsframework.sql.exceptions.UniqueConstraintViolation;
import org.globsframework.core.streams.GlobStream;               // core: row-by-row reading
import org.globsframework.core.streams.accessors.Accessor;
import org.globsframework.core.utils.exceptions.ItemNotFound;    // core: executeUnique() found no row
```

## Connect and run in a transaction

```java
SqlService sql = new JdbcSqlService("jdbc:hsqldb:mem:db", "sa", "");   // url, user, password

sql.runInTransaction(db -> db.createTable(Customer.TYPE));          // commit on return, rollback on exception
int n = sql.inTransaction(db -> …);                                 // same, returning a value
List<Glob> rows = sql.read(db -> …);                                // auto-commit connection, for queries
```

Lower level: `SqlConnection db = sql.getDb();` then `db.commit()` and `db.close()` yourself.

The JDBC driver is **not** a dependency of globs-sql: add the one of your database (`org.hsqldb:hsqldb`,
`org.postgresql:postgresql`, …) to your project. `JdbcSqlService` picks the dialect from the URL and must
be `close()`d (it owns a connection pool when HikariCP is on the classpath).

## Create and fill tables

```java
db.createTable(Customer.TYPE);       // one column per field, key fields as primary key; no-op if it exists
db.populate(List.of(c1, c2, p1));    // one row per Glob (types may be mixed); only set fields are written
db.getCreateBuilder(Customer.TYPE)   // one row, field by field
        .set(Customer.ID, 3).set(Customer.NAME, "Bea")
        .getRequest().execute();     // execute() runs it and returns the row count
```

Inserting an existing key throws `UniqueConstraintViolation`.

- A `StringField` becomes a `VARCHAR(255)`: inserting a longer value fails with a `SqlException`. Annotate the
  field with `DbMaxCharSize.create(2000)` for another size, or `DbMaxCharSize.create(-1)` for an unbounded text
  column. Core's `MaxSize` annotation has no effect on the column.
- `GlobField`, `GlobArrayField`, unions and array fields have no SQL equivalent: they are stored as JSON
  text in a string column and read back as Globs/arrays.
- Upsert: `db.getCreateBuilder(TYPE).set(…).onConflictUpdate().getRequest().execute()` updates the other
  columns when the key exists; `onConflictDoNothing()` keeps the existing row.

## Map onto an existing table

The table is named after the type and the columns after the fields. When an existing table has other
names, annotate the type and the fields (`org.globsframework.sql.annotations`); the Java fields keep their
own names, and queries, constraints and builders keep using them:

```java
GlobTypeBuilder builder = GlobTypeBuilderFactory.create("Supplier");
builder.addAnnotation(DbTableName.create("T_SUPPLIER"));
CODE = builder.declareStringField("code", KeyField.ZERO, DbFieldName.create("SUP_CODE"));
LABEL = builder.declareStringField("label", DbFieldName.create("SUP_LABEL"));
TYPE = builder.build();
```

## Evolve a table

`createTable` does nothing when the table exists, so it never adds a field declared later. `addColumn`
adds those of its fields that have no column yet and skips the others: run both at every startup.

```java
sql.runInTransaction(db -> {
    db.createTable(Supplier.TYPE);           // first start: the whole table
    db.addColumn(Supplier.COUNTRY);          // later versions: the new columns, existing rows get null
});
```

## Query

```java
List<Glob> paris = db.getQueryBuilder(Customer.TYPE, Constraints.equal(Customer.CITY, "Paris"))
        .selectAll()                  // required: a query that selects nothing fails
        .orderAsc(Customer.NAME)      // orderDesc, top(n), skip(n)
        .getQuery()
        .executeAsGlobs();            // Globs of Customer.TYPE
```

- `select(field)` instead of `selectAll()` reads only some columns: the other fields are left unset.
- `executeAsGlobStream()` gives a lazy `Stream<Glob>` (close it); `execute()` gives a `GlobStream` read
  row by row through accessors (below).
- `getQuery()` gives a query that runs **once**: a second execution throws `Query closed`. To execute
  the same query again, use `getNotAutoCloseQuery()` and close it yourself:

```java
try (SelectQuery query = db.getQueryBuilder(Customer.TYPE).selectAll().getNotAutoCloseQuery()) {
    List<Glob> first = query.executeAsGlobs();
    List<Glob> again = query.executeAsGlobs();
}
```

## Constraints

`Constraints.equal`, `notEqual`, `lessThan` (`<`), `lessOrEqual` (`<=`), `greaterThan` (`>`),
`greaterOrEqual` (`>=`), `between`, `in(field, set)`, `notIn`, `isNull`, `isNotNull`, `contains`,
`startWith`, `endWith` (and `…IgnoreCase`, `not…`), `and(…)`, `or(…)`, `not(…)`. There is no `like`.
The comparison names are the SQL operators they render. Every operator takes a typed value, a second
`Field` (field-to-field) or an `Accessor`.

```java
Constraints.and(Constraints.equal(Customer.CITY, "Paris"), Constraints.startWith(Customer.NAME, "Z"))
```

- `between(field, min, max)` includes both bounds.
- Every comparison has a typed overload for Integer, Long, Double, String, `LocalDate` (`DateField`)
  and `ZonedDateTime` (`DateTimeField`); `equal` / `notEqual` also for Boolean. Pass the boxed type of
  the field: `equal(longField, 5)` does not compile, write `5L`.
- Generic code holding a `Field` and an `Object` uses the `…Unchecked` form: `equalUnchecked`,
  `notEqualUnchecked`, `lessThanUnchecked`, `lessOrEqualUnchecked`, `greaterThanUnchecked`,
  `greaterOrEqualUnchecked`, `betweenUnchecked`. The value must still be of the field's value class
  (`Long` for a `LongField`), or the call throws `IllegalArgumentException` right away.
- `in` / `notIn` take a `Set`: `Constraints.in(Customer.ID, new HashSet<>(ids))`. Check for an empty
  collection before building the query.
- `isNull(field)` tests SQL `NULL`; `containsIgnoreCase(field, "ab")` matches anywhere, ignoring case.

```java
Constraints.lessOrEqual(Customer.SINCE, ZonedDateTime.now())          // SINCE <= now
Constraints.between(Customer.BIRTH, LocalDate.of(2000, 1, 1), LocalDate.of(2000, 12, 31))
Constraints.in(Customer.ID, Set.of(1, 3))
```

## One row, or one column

```java
Glob one = db.getQueryBuilder(Customer.TYPE, Constraints.equal(Customer.ID, 1))
        .selectAll().getQuery().executeUnique();      // ItemNotFound when no row, TooManyItems when several
Optional<Glob> maybe = db.getQueryBuilder(Customer.TYPE, Constraints.equal(Customer.ID, 9))
        .selectAll().getQuery().executeOne();         // empty when no row
List<String> names = db.getQueryBuilder(Customer.TYPE)
        .select(Customer.NAME).orderAsc(Customer.NAME)
        .getQuery().executeAsGlobs().stream()
        .map(g -> g.get(Customer.NAME)).toList();
```

`ItemNotFound` and `TooManyItems` are core's (`org.globsframework.core.utils.exceptions`).

## Update and delete

```java
db.getUpdateBuilder(Customer.TYPE, Constraints.equal(Customer.ID, 2))
        .set(Customer.CITY, "Paris")
        .getRequest().execute();
db.getDeleteRequest(Customer.TYPE, Constraints.equal(Customer.ID, 3)).execute();
```

A request runs with `execute()`, like a query (`apply()` was its name up to globs-sql 5.3). It returns the
number of rows created, updated or deleted; a batch request (`getBulkRequest()`) runs with `executeBatch()`. To change a value from what is stored (`balance = balance - 10`), read it
then update it in the **same** `inTransaction`; throwing in the lambda rolls everything back.

## Joins

The Globs a query builds carry the root type only; read the columns of a joined table through accessors.

```java
SelectBuilder qb = db.getQueryBuilder(Purchase.TYPE);
TableRef purchase = qb.rootTable();
TableRef customer = qb.table(Customer.TYPE);
qb.innerJoin(customer, Constraints.equal(purchase.column(Purchase.CUSTOMER_ID), customer.column(Customer.ID)));
qb.where(Constraints.equal(customer.column(Customer.CITY), "Paris"));   // a column of the joined table
Accessor name = qb.retrieveUnTyped(customer.column(Customer.NAME));
Accessor id = qb.retrieveUnTyped(purchase.column(Purchase.ID));
qb.orderAsc(Purchase.ID);
try (SelectQuery query = qb.getQuery()) {
    GlobStream rows = query.execute();
    while (rows.next()) {
        String line = name.getObjectValue() + ":" + id.getObjectValue();
    }
}
```

`leftJoin` keeps the rows without a match (null in the joined columns). `qb.table(sameType)` twice gives
two aliases, for a self join. On a query without join, `stream.getAccessor(field)` also works after
`selectAll()`.

## Pitfalls

- Select something (`selectAll()` / `select(field)`) before `getQuery()`.
- `execute()` runs a query as well as an insert, update or delete request;
- A query from `getQuery()` runs once; use `getNotAutoCloseQuery()` to rerun it.
- A `StringField` holds 255 characters unless annotated `DbMaxCharSize`.
- `createTable` does nothing when the table exists: it does not add missing columns (`addColumn`).
