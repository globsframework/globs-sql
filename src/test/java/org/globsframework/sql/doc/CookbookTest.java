package org.globsframework.sql.doc;

import org.globsframework.core.metamodel.GlobType;
import org.globsframework.core.metamodel.GlobTypeBuilder;
import org.globsframework.core.metamodel.GlobTypeBuilderFactory;
import org.globsframework.core.metamodel.annotations.KeyField;
import org.globsframework.core.metamodel.fields.*;
import org.globsframework.core.model.Glob;
import org.globsframework.core.streams.GlobStream;
import org.globsframework.core.streams.accessors.Accessor;
import org.globsframework.sql.SelectBuilder;
import org.globsframework.sql.SelectQuery;
import org.globsframework.sql.SqlConnection;
import org.globsframework.sql.SqlService;
import org.globsframework.sql.TableRef;
import org.globsframework.sql.annotations.DbFieldName;
import org.globsframework.sql.annotations.DbTableName;
import org.globsframework.sql.constraints.Constraints;
import org.globsframework.sql.drivers.jdbc.JdbcSqlService;
import org.globsframework.sql.exceptions.SqlException;
import org.globsframework.sql.exceptions.UniqueConstraintViolation;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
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

        static {
            GlobTypeBuilder builder = GlobTypeBuilderFactory.create("Customer");
            ID = builder.declareIntegerField("id", KeyField.ZERO);
            NAME = builder.declareStringField("name");
            CITY = builder.declareStringField("city");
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
                .getRequest().apply());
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
                .update(Customer.CITY, "Paris")
                .getRequest().apply());
        assertEquals(1, updated);
        List<Glob> z = sql.read(db -> db.getQueryBuilder(Customer.TYPE,
                        Constraints.and(Constraints.equal(Customer.CITY, "Paris"), Constraints.startWith(Customer.NAME, "Z")))
                .selectAll().getQuery().executeAsGlobs());
        assertEquals(1, z.size());
        sql.runInTransaction(db -> db.getDeleteRequest(Customer.TYPE, Constraints.equal(Customer.ID, 2)).apply());
        assertEquals(1, sql.read(db -> db.getQueryBuilder(Customer.TYPE).selectAll().getQuery().executeAsGlobs()).size());
    }

    @Test
    public void join() {
        List<String> lines = sql.read(db -> {
            SelectBuilder qb = db.getQueryBuilder(Purchase.TYPE);
            TableRef purchase = qb.rootTable();
            TableRef customer = qb.table(Customer.TYPE);
            qb.innerJoin(customer, Constraints.equal(purchase.column(Purchase.CUSTOMER_ID), customer.column(Customer.ID)));
            qb.where(Constraints.equalsObject(customer.column(Customer.CITY), "Paris"));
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
                .onConflictUpdate().getRequest().apply());
        sql.runInTransaction(db -> db.getCreateBuilder(Customer.TYPE)
                .set(Customer.ID, 2).set(Customer.NAME, "Ignored").set(Customer.CITY, "Nice")
                .onConflictDoNothing().getRequest().apply());
        List<Glob> all = sql.read(db -> db.getQueryBuilder(Customer.TYPE).selectAll().orderAsc(Customer.ID)
                .getQuery().executeAsGlobs());
        assertEquals("Nice", all.get(0).get(Customer.CITY));
        assertEquals("Adam", all.get(1).get(Customer.NAME));
    }
}
