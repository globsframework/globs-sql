package org.globsframework.sql.drivers.jdbc;

import org.globsframework.core.metamodel.GlobType;
import org.globsframework.core.metamodel.GlobTypeBuilder;
import org.globsframework.core.metamodel.GlobTypeBuilderFactory;
import org.globsframework.core.metamodel.annotations.KeyField;
import org.globsframework.core.metamodel.fields.IntegerField;
import org.globsframework.sql.drivers.jdbc.pool.PoolConfig;
import org.junit.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * {@link JdbcSqlService#close()} must leave no connection open, whichever pool the service uses. An open one
 * keeps, for instance, the lock of an HSQLDB file database. The sessions are counted from an independent
 * connection to the same in-memory database.
 */
public class JdbcSqlServiceCloseTest {

    public static class Item {
        public static final GlobType TYPE;
        public static final IntegerField ID;

        static {
            GlobTypeBuilder builder = GlobTypeBuilderFactory.create("Item");
            ID = builder.declareIntegerField("id", KeyField.ZERO);
            TYPE = builder.build();
        }
    }

    @Test
    public void closeReleasesTheConnectionsOfTheHikariPool() throws Exception {
        checkNoSessionLeftAfterClose("closeHikari", PoolConfig.DEFAULT);
    }

    /** Without HikariCP (absent from the classpath, or NO_POOL), HSQLDB's own JDBCPool is used. */
    @Test
    public void closeReleasesTheConnectionsOfTheHsqldbPool() throws Exception {
        checkNoSessionLeftAfterClose("closeHsqldb", PoolConfig.NO_POOL);
    }

    private static void checkNoSessionLeftAfterClose(String name, PoolConfig poolConfig) throws Exception {
        String url = "jdbc:hsqldb:mem:" + name;
        try (Connection witness = DriverManager.getConnection(url, "sa", "")) {
            assertEquals("only the witness before", 1, sessions(witness));
            JdbcSqlService sql = new JdbcSqlService(url, "sa", "", poolConfig);
            sql.runInTransaction(db -> db.createTable(Item.TYPE));
            sql.runInTransaction(db -> db.populate(List.of(Item.TYPE.instantiate().set(Item.ID, 1))));
            assertEquals(1, sql.read(db -> db.getQueryBuilder(Item.TYPE).selectAll().getQuery().executeAsGlobs()).size());
            assertTrue("the service has connections while it is open", sessions(witness) > 1);

            sql.close();

            assertEquals("only the witness after close()", 1, sessionsOnceStable(witness));
        }
    }

    /** A pool may close its connections in the background: give it up to 2 s. */
    private static int sessionsOnceStable(Connection witness) throws Exception {
        long deadline = System.nanoTime() + 2_000_000_000L;
        int count = sessions(witness);
        while (count > 1 && System.nanoTime() < deadline) {
            Thread.sleep(50);
            count = sessions(witness);
        }
        return count;
    }

    private static int sessions(Connection witness) throws SQLException {
        try (Statement statement = witness.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM INFORMATION_SCHEMA.SYSTEM_SESSIONS")) {
            rs.next();
            return rs.getInt(1);
        }
    }
}
