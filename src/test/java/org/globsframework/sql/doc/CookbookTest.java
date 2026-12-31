package org.globsframework.sql.doc;

import org.globsframework.core.metamodel.GlobType;
import org.globsframework.core.metamodel.GlobTypeBuilder;
import org.globsframework.core.metamodel.GlobTypeBuilderFactory;
import org.globsframework.core.metamodel.annotations.KeyField;
import org.globsframework.core.metamodel.annotations.MaxSize;
import org.globsframework.core.metamodel.fields.*;
import org.globsframework.core.model.Glob;
import org.globsframework.core.streams.GlobStream;
import org.globsframework.core.streams.accessors.Accessor;
import org.globsframework.core.utils.exceptions.ItemNotFound;
import org.globsframework.core.utils.exceptions.TooManyItems;
import org.globsframework.sql.*;
import org.globsframework.sql.annotations.DbFieldName;
import org.globsframework.sql.annotations.DbMaxCharSize;
import org.globsframework.sql.annotations.DbTableName;
import org.globsframework.sql.constraints.Constraint;
import org.globsframework.sql.constraints.Constraints;
import org.globsframework.sql.drivers.jdbc.JdbcSqlService;
import org.globsframework.sql.exceptions.SqlException;
import org.globsframework.sql.exceptions.UniqueConstraintViolation;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.Assert.*;

/**
 * Executes the snippets and claims of {@code doc/cookbook.md}. When one of them changes, change the
 * other.
 */
public class CookbookTest {

    public static class Customer {
        public static final GlobType TYPE;
        public static final IntegerField ID;
        public static final StringField NAME;
        public static final StringField CITY;
        public static final DateTimeField SINCE;
        public static final DateField BIRTH;

        static {
            GlobTypeBuilder builder = GlobTypeBuilderFactory.create("Customer");
            ID = builder.declareIntegerField("id", KeyField.ZERO);
            NAME = builder.declareStringField("name");
            CITY = builder.declareStringField("city");
            SINCE = builder.declareDateTimeField("since");
            BIRTH = builder.declareDateField("birth");
            TYPE = builder.build();
        }
    }

    public static class Purchase {
        public static final GlobType TYPE;
        public static final IntegerField ID;
        public static final IntegerField CUSTOMER_ID;

        static {
            GlobTypeBuilder builder = GlobTypeBuilderFactory.create("Purchase");
            ID = builder.declareIntegerField("id", KeyField.ZERO);
            CUSTOMER_ID = builder.declareIntegerField("customerId");
            TYPE = builder.build();
        }
    }

    public static class Tag {
        public static final GlobType TYPE;
        public static final StringField LABEL;

        static {
            GlobTypeBuilder builder = GlobTypeBuilderFactory.create("Tag");
            LABEL = builder.declareStringField("label");
            TYPE = builder.build();
        }
    }

    public static class Doc {
        public static final GlobType TYPE;
        public static final IntegerField ID;
        public static final StringField TITLE;
        public static final StringArrayField WORDS;
        public static final GlobArrayField<?> TAGS;

        static {
            GlobTypeBuilder builder = GlobTypeBuilderFactory.create("Doc");
            builder.addAnnotation(DbTableName.create("DOCUMENTS"));
            ID = builder.declareIntegerField("id", KeyField.ZERO);
            TITLE = builder.declareStringField("title", DbFieldName.create("DOC_TITLE"));
            WORDS = builder.declareStringArrayField("words");
            TAGS = builder.declareGlobArrayField("tags", () -> Tag.TYPE);
            TYPE = builder.build();
        }
    }

    /** Version 1 of the supplier table, before COUNTRY. */
    public static class SupplierV1 {
        public static final GlobType TYPE;
        public static final StringField CODE;
        public static final StringField LABEL;

        static {
            GlobTypeBuilder builder = GlobTypeBuilderFactory.create("Supplier");
            builder.addAnnotation(DbTableName.create("T_SUPPLIER"));
            CODE = builder.declareStringField("code", KeyField.ZERO, DbFieldName.create("SUP_CODE"));
            LABEL = builder.declareStringField("label", DbFieldName.create("SUP_LABEL"));
            TYPE = builder.build();
        }
    }

    public static class Supplier {
        public static final GlobType TYPE;
        public static final StringField CODE;
        public static final StringField LABEL;
        public static final StringField COUNTRY;

        static {
            GlobTypeBuilder builder = GlobTypeBuilderFactory.create("Supplier");
            builder.addAnnotation(DbTableName.create("T_SUPPLIER"));
            CODE = builder.declareStringField("code", KeyField.ZERO, DbFieldName.create("SUP_CODE"));
            LABEL = builder.declareStringField("label", DbFieldName.create("SUP_LABEL"));
            COUNTRY = builder.declareStringField("country");
            TYPE = builder.build();
        }
    }

    public static class Note {
        public static final GlobType TYPE;
        public static final IntegerField ID;
        public static final StringField SHORT;
        public static final StringField CORE_SIZE;
        public static final StringField SIZED;
        public static final StringField LONG;

        static {
            GlobTypeBuilder builder = GlobTypeBuilderFactory.create("Note");
            ID = builder.declareIntegerField("id", KeyField.ZERO);
            SHORT = builder.declareStringField("shortText");
            CORE_SIZE = builder.declareStringField("coreSize", MaxSize.create(2000));
            SIZED = builder.declareStringField("sized", DbMaxCharSize.create(2000));
            LONG = builder.declareStringField("longText", DbMaxCharSize.create(-1));
            TYPE = builder.build();
        }
    }

    private SqlService sql;

    static Glob customer(int id, String name, String city) {
        return Customer.TYPE.instantiate().set(Customer.ID, id).set(Customer.NAME, name).set(Customer.CITY, city);
    }

    @Before
    public void setUp() {
        sql = new JdbcSqlService("jdbc:hsqldb:mem:cookbook" + System.nanoTime(), "sa", "");
        sql.runInTransaction(db -> {
            db.createTable(Customer.TYPE);
            db.createTable(Purchase.TYPE);
            db.populate(List.of(customer(1, "Zoe", "Paris"), customer(2, "Adam", "Lyon"),
                    Purchase.TYPE.instantiate().set(Purchase.ID, 10).set(Purchase.CUSTOMER_ID, 1)));
        });
    }

    @After
    public void tearDown() throws Exception {
        sql.close();
    }

    @Test
    public void createAndFill() {
        sql.runInTransaction(db -> db.createTable(Customer.TYPE));            // exists: no-op
        int n = sql.inTransaction(db -> db.getCreateBuilder(Customer.TYPE)
                .set(Customer.ID, 3).set(Customer.NAME, "Bea").set(Customer.CITY, "Paris")
                .getRequest().execute());
        assertEquals(1, n);
        try {
            sql.runInTransaction(db -> db.populate(List.of(customer(1, "Again", "Nice"))));
            fail("an existing key must throw");
        } catch (UniqueConstraintViolation expected) {
        }

        SqlConnection db = sql.getDb();
        try {
            db.populate(List.of(customer(4, "Dan", "Nice")));
            db.commit();
        } finally {
            db.close();
        }
        assertEquals(4, sql.read(c -> c.getQueryBuilder(Customer.TYPE).selectAll().getQuery().executeAsGlobs()).size());
    }

    @Test
    public void query() {
        sql.runInTransaction(db -> db.populate(List.of(customer(3, "Bea", "Paris"))));
        List<Glob> paris = sql.read(db -> db
                .getQueryBuilder(Customer.TYPE, Constraints.equal(Customer.CITY, "Paris"))
                .selectAll()
                .orderAsc(Customer.NAME)
                .getQuery()
                .executeAsGlobs());
        assertEquals(List.of("Bea", "Zoe"), paris.stream().map(g -> g.get(Customer.NAME)).toList());
        assertSame(Customer.TYPE, paris.get(0).getType());

        Glob partial = sql.read(db -> db.getQueryBuilder(Customer.TYPE).select(Customer.NAME).orderAsc(Customer.ID)
                .getQuery().executeAsGlobs()).get(0);
        assertEquals("Zoe", partial.get(Customer.NAME));
        assertFalse(partial.isSet(Customer.CITY));

        sql.runRead(db -> {
            try (Stream<Glob> stream = db.getQueryBuilder(Customer.TYPE).selectAll().getQuery().executeAsGlobStream()) {
                assertEquals(3, stream.count());
            }
        });

        try {
            sql.runRead(db -> db.getQueryBuilder(Customer.TYPE).getQuery().executeAsGlobs());
            fail("a query that selects nothing must fail");
        } catch (SqlException expected) {
        }
    }

    @Test
    public void queryReuse() {
        sql.runRead(db -> {
            SelectQuery once = db.getQueryBuilder(Customer.TYPE).selectAll().getQuery();
            once.executeAsGlobs();
            try {
                once.executeAsGlobs();
                fail("a query from getQuery() runs once");
            } catch (SqlException expected) {
            }
            try (SelectQuery query = db.getQueryBuilder(Customer.TYPE).selectAll().getNotAutoCloseQuery()) {
                List<Glob> first = query.executeAsGlobs();
                List<Glob> again = query.executeAsGlobs();
                assertEquals(first.size(), again.size());
            }
        });
    }

    @Test
    public void constraintsUpdateDelete() {
        int updated = sql.inTransaction(db -> db.getUpdateBuilder(Customer.TYPE, Constraints.equal(Customer.ID, 2))
                .set(Customer.CITY, "Paris")
                .getRequest().execute());
        assertEquals(1, updated);
        List<Glob> z = sql.read(db -> db.getQueryBuilder(Customer.TYPE,
                        Constraints.and(Constraints.equal(Customer.CITY, "Paris"), Constraints.startWith(Customer.NAME, "Z")))
                .selectAll().getQuery().executeAsGlobs());
        assertEquals(1, z.size());
        sql.runInTransaction(db -> db.getDeleteRequest(Customer.TYPE, Constraints.equal(Customer.ID, 2)).execute());
        assertEquals(1, sql.read(db -> db.getQueryBuilder(Customer.TYPE).selectAll().getQuery().executeAsGlobs()).size());
    }

    @Test
    public void existingTableAndEvolution() {
        sql.runInTransaction(db -> {
            db.createTable(SupplierV1.TYPE);
            db.populate(List.of(SupplierV1.TYPE.instantiate().set(SupplierV1.CODE, "S1").set(SupplierV1.LABEL, "Acme")));
        });
        assertEquals("T_SUPPLIER", sql.getTableName(Supplier.TYPE, false));
        assertEquals("SUP_LABEL", sql.getColumnName(Supplier.LABEL, false));
        for (int startup = 0; startup < 2; startup++) {          // harmless at every startup
            sql.runInTransaction(db -> {
                db.createTable(Supplier.TYPE);
                db.addColumn(Supplier.COUNTRY);
            });
        }
        Glob old = sql.read(db -> db.getQueryBuilder(Supplier.TYPE, Constraints.equal(Supplier.CODE, "S1"))
                .selectAll().getQuery().executeUnique());
        assertEquals("Acme", old.get(Supplier.LABEL));
        assertTrue(old.isSet(Supplier.COUNTRY));
        assertNull(old.get(Supplier.COUNTRY));
        sql.runInTransaction(db -> db.populate(List.of(Supplier.TYPE.instantiate()
                .set(Supplier.CODE, "S2").set(Supplier.LABEL, "Bolt").set(Supplier.COUNTRY, "FR"))));
        assertEquals(List.of("Bolt"), sql.read(db -> db.getQueryBuilder(Supplier.TYPE, Constraints.equal(Supplier.COUNTRY, "FR"))
                .select(Supplier.LABEL).getQuery().executeAsGlobs()).stream().map(g -> g.get(Supplier.LABEL)).toList());
    }

    @Test
    public void constraintKinds() {
        ZonedDateTime t0 = ZonedDateTime.of(2024, 1, 1, 0, 0, 0, 0, ZoneId.of("UTC"));
        sql.runInTransaction(db -> {
            db.emptyTable(Customer.TYPE);
            db.populate(List.of(
                    customer(1, "Zoe", "Paris").duplicate().set(Customer.SINCE, t0).set(Customer.BIRTH, LocalDate.of(2000, 1, 1)),
                    customer(2, "Adam", "Lyon").duplicate().set(Customer.SINCE, t0.plusDays(1)).set(Customer.BIRTH, LocalDate.of(2000, 12, 31)),
                    customer(3, "Bea", null).duplicate().set(Customer.SINCE, t0.plusDays(2)).set(Customer.BIRTH, LocalDate.of(2001, 1, 1))));
        });
        assertEquals(List.of(1, 2), ids(Constraints.lessOrEqual(Customer.ID, 2)));
        assertEquals(List.of(1), ids(Constraints.lessThan(Customer.ID, 2)));
        assertEquals(List.of(2, 3), ids(Constraints.greaterOrEqual(Customer.ID, 2)));
        assertEquals(List.of(1, 2), ids(Constraints.lessOrEqual(Customer.SINCE, t0.plusDays(1))));
        assertEquals(List.of(1), ids(Constraints.lessThan(Customer.SINCE, t0.plusDays(1))));
        assertEquals(List.of(2, 3), ids(Constraints.greaterOrEqual(Customer.SINCE, t0.plusDays(1))));
        assertEquals(List.of(3), ids(Constraints.greaterThan(Customer.SINCE, t0.plusDays(1))));
        assertEquals(List.of(1, 2), ids(Constraints.between(Customer.BIRTH, LocalDate.of(2000, 1, 1), LocalDate.of(2000, 12, 31))));
        assertEquals(List.of(2), ids(Constraints.equal(Customer.BIRTH, LocalDate.of(2000, 12, 31))));
        assertEquals(List.of(1, 3), ids(Constraints.in(Customer.ID, new HashSet<>(List.of(1, 3, 99)))));
        assertEquals(List.of(1, 3), ids(Constraints.in(Customer.ID, Set.of(1, 3))));
        assertEquals(List.of(3), ids(Constraints.isNull(Customer.CITY)));
        assertEquals(List.of(1, 2), ids(Constraints.isNotNull(Customer.CITY)));
        assertEquals(List.of(2), ids(Constraints.containsIgnoreCase(Customer.NAME, "DA")));
    }

    private List<Integer> ids(Constraint constraint) {
        return sql.read(db -> db.getQueryBuilder(Customer.TYPE, constraint).select(Customer.ID).orderAsc(Customer.ID)
                .getQuery().executeAsGlobs()).stream().map(g -> g.get(Customer.ID)).toList();
    }

    @Test
    public void oneRowOrOneColumn() {
        Glob one = sql.read(db -> db.getQueryBuilder(Customer.TYPE, Constraints.equal(Customer.ID, 1))
                .selectAll().getQuery().executeUnique());
        assertEquals("Zoe", one.get(Customer.NAME));
        try {
            sql.read(db -> db.getQueryBuilder(Customer.TYPE, Constraints.equal(Customer.ID, 9))
                    .selectAll().getQuery().executeUnique());
            fail("no row must throw");
        } catch (ItemNotFound expected) {
        }
        try {
            sql.read(db -> db.getQueryBuilder(Customer.TYPE).selectAll().getQuery().executeUnique());
            fail("several rows must throw");
        } catch (TooManyItems expected) {
        }
        Optional<Glob> maybe = sql.read(db -> db.getQueryBuilder(Customer.TYPE, Constraints.equal(Customer.ID, 9))
                .selectAll().getQuery().executeOne());
        assertTrue(maybe.isEmpty());
        List<String> names = sql.read(db -> db.getQueryBuilder(Customer.TYPE)
                .select(Customer.NAME).orderAsc(Customer.NAME)
                .getQuery().executeAsGlobs().stream()
                .map(g -> g.get(Customer.NAME)).toList());
        assertEquals(List.of("Adam", "Zoe"), names);
    }

    @Test
    public void applyCountsAndRollback() {
        sql.runInTransaction(db -> db.populate(List.of(customer(3, "Bea", "Paris"))));
        int deleted = sql.inTransaction(db -> db.getDeleteRequest(Customer.TYPE, Constraints.equal(Customer.CITY, "Paris")).execute());
        assertEquals(2, deleted);
        try {
            sql.runInTransaction(db -> {
                db.getUpdateBuilder(Customer.TYPE, Constraints.equal(Customer.ID, 2))
                        .set(Customer.CITY, "Nice").getRequest().execute();
                throw new IllegalStateException("refused");
            });
            fail();
        } catch (IllegalStateException expected) {
        }
        assertEquals("Lyon", sql.read(db -> db.getQueryBuilder(Customer.TYPE, Constraints.equal(Customer.ID, 2))
                .selectAll().getQuery().executeUnique()).get(Customer.CITY));
    }

    @Test
    public void join() {
        List<String> lines = sql.read(db -> {
            SelectBuilder qb = db.getQueryBuilder(Purchase.TYPE);
            TableRef purchase = qb.rootTable();
            TableRef customer = qb.table(Customer.TYPE);
            qb.innerJoin(customer, Constraints.equal(purchase.column(Purchase.CUSTOMER_ID), customer.column(Customer.ID)));
            qb.where(Constraints.equal(customer.column(Customer.CITY), "Paris"));
            Accessor name = qb.retrieveUnTyped(customer.column(Customer.NAME));
            Accessor id = qb.retrieveUnTyped(purchase.column(Purchase.ID));
            qb.orderAsc(Purchase.ID);
            List<String> rows = new ArrayList<>();
            try (SelectQuery query = qb.getQuery()) {
                GlobStream stream = query.execute();
                while (stream.next()) {
                    rows.add(name.getObjectValue() + ":" + id.getObjectValue());
                }
            }
            return rows;
        });
        assertEquals(List.of("Zoe:10"), lines);

        List<Object> names = sql.read(db -> {
            List<Object> rows = new ArrayList<>();
            try (SelectQuery query = db.getQueryBuilder(Customer.TYPE).selectAll().orderAsc(Customer.ID).getQuery()) {
                GlobStream stream = query.execute();
                Accessor name = stream.getAccessor(Customer.NAME);
                while (stream.next()) {
                    rows.add(name.getObjectValue());
                }
            }
            return rows;
        });
        assertEquals(List.of("Zoe", "Adam"), names);
    }

    @Test
    public void namesJsonColumnsAndUpsert() {
        sql.runInTransaction(db -> {
            db.createTable(Doc.TYPE);
            db.populate(List.of(Doc.TYPE.instantiate().set(Doc.ID, 1).set(Doc.TITLE, "t")
                    .set(Doc.WORDS, new String[]{"a", "b"})
                    .set(Doc.TAGS, new Glob[]{Tag.TYPE.instantiate().set(Tag.LABEL, "x")})));
        });
        Glob doc = sql.read(db -> db.getQueryBuilder(Doc.TYPE).selectAll().getQuery().executeAsGlobs()).get(0);
        assertArrayEquals(new String[]{"a", "b"}, doc.get(Doc.WORDS));
        assertEquals("x", doc.get(Doc.TAGS)[0].get(Tag.LABEL));
        assertEquals("DOCUMENTS", sql.getTableName(Doc.TYPE, false));
        assertEquals("DOC_TITLE", sql.getColumnName(Doc.TITLE, false));

        sql.runInTransaction(db -> db.getCreateBuilder(Customer.TYPE)
                .set(Customer.ID, 1).set(Customer.NAME, "Zoé").set(Customer.CITY, "Nice")
                .onConflictUpdate().getRequest().execute());
        sql.runInTransaction(db -> db.getCreateBuilder(Customer.TYPE)
                .set(Customer.ID, 2).set(Customer.NAME, "Ignored").set(Customer.CITY, "Nice")
                .onConflictDoNothing().getRequest().execute());
        List<Glob> all = sql.read(db -> db.getQueryBuilder(Customer.TYPE).selectAll().orderAsc(Customer.ID)
                .getQuery().executeAsGlobs());
        assertEquals("Nice", all.get(0).get(Customer.CITY));
        assertEquals("Adam", all.get(1).get(Customer.NAME));
    }

    @Test
    public void textColumnSize() {
        sql.runInTransaction(db -> db.createTable(Note.TYPE));
        Glob fits = Note.TYPE.instantiate().set(Note.ID, 1).set(Note.SHORT, "x".repeat(255))
                .set(Note.SIZED, "x".repeat(2000)).set(Note.LONG, "x".repeat(50_000));
        sql.runInTransaction(db -> db.populate(List.of(fits)));
        assertEquals(50_000, sql.read(db -> db.getQueryBuilder(Note.TYPE).selectAll().getQuery().executeUnique())
                .get(Note.LONG).length());
        for (StringField field : List.of(Note.SHORT, Note.CORE_SIZE)) {
            Glob tooLong = Note.TYPE.instantiate().set(Note.ID, 2).set(field, "x".repeat(256));
            assertThrows(SqlException.class, () -> sql.runInTransaction(db -> db.populate(List.of(tooLong))));
        }
    }
}
