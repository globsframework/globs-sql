package org.globsframework.sql;

import org.globsframework.core.metamodel.GlobType;
import org.globsframework.core.metamodel.fields.Field;
import org.globsframework.core.model.Glob;
import org.globsframework.sql.constraints.Constraint;
import org.globsframework.sql.exceptions.ConstraintViolation;
import org.globsframework.sql.exceptions.RollbackFailed;

import java.util.Arrays;
import java.util.Collection;
import java.util.Set;

/**
 * A database connection seen through GlobTypes: tables, columns and rows come from types, fields and
 * Globs, and no SQL is written by hand. Table and column names derive from the type and field names.
 * <p>
 * Prefer {@link SqlService#inTransaction} / {@link SqlService#runInTransaction} (or {@link SqlService#read}
 * for queries), which provide a connection, commit or roll back and release it:
 * <pre>{@code
 * SqlService sql = new JdbcSqlService("jdbc:hsqldb:mem:db", "sa", "");
 * sql.runInTransaction(db -> db.createTable(Customer.TYPE));
 * sql.runInTransaction(db -> db.populate(List.of(customer)));
 * List<Glob> paris = sql.read(db -> db
 *         .getQueryBuilder(Customer.TYPE, Constraints.equal(Customer.CITY, "Paris"))
 *         .selectAll()
 *         .orderAsc(Customer.NAME)
 *         .getQuery()
 *         .executeAsGlobs());
 * }</pre>
 * Requests built here ({@link SqlRequest}) run with {@link SqlRequest#apply()}.
 */
public interface SqlConnection extends AutoCloseable {

    SelectBuilder getQueryBuilder(GlobType globType);

    /**
     * Starts a query on the table of {@code globType}, filtered by {@code constraint} (built with
     * {@link org.globsframework.sql.constraints.Constraints}). Select the columns to read before
     * {@link SelectBuilder#getQuery()}: {@link SelectBuilder#selectAll()} or {@code select(field)}.
     */
    SelectBuilder getQueryBuilder(GlobType globType, Constraint constraint);

    /**
     * Starts an insert of one row, field by field: {@code db.getCreateBuilder(TYPE).set(F1, v1).set(F2, v2)
     * .getRequest().apply()}. To insert whole Globs, {@link #populate(Collection)} is simpler.
     */
    CreateBuilder getCreateBuilder(GlobType globType);

    /**
     * Starts an update of the rows matching {@code constraint}:
     * {@code db.getUpdateBuilder(TYPE, Constraints.equal(ID, 2)).update(CITY, "Paris").getRequest().apply()}.
     * Note the method name, {@code update}, where {@link CreateBuilder} says {@code set}.
     */
    UpdateBuilder getUpdateBuilder(GlobType globType, Constraint constraint);

    SqlRequest getDeleteRequest(GlobType globType);

    /**
     * @return a request deleting the rows matching {@code constraint}; run it with {@link SqlRequest#apply()}
     */
    SqlRequest getDeleteRequest(GlobType globType, Constraint constraint);

    void commit() throws RollbackFailed, ConstraintViolation;

    void rollback() throws RollbackFailed, ConstraintViolation;

    void commitAndClose() throws RollbackFailed, ConstraintViolation;

    void rollbackAndClose();

    /**
     * Releases the connection. A transactional connection whose work has not been committed is
     * rolled back first; on an already closed connection this is a no-op. Meant for
     * try-with-resources, so a rollback that itself fails is logged rather than thrown: it must not
     * mask the exception that caused the block to be left.
     */
    void close();

    /**
     * Creates the table of the type, with one column per field and the key fields as primary key, and its
     * indexes. Does nothing if the table already exists.
     */
    void createTable(GlobType globType);

    /**
     * Creates the indexes the type declares — {@code GlobType.getIndices()} plus any {@code DbIndex}
     * annotation — skipping those the table already carries. {@link #createTable} calls this when it
     * actually creates the table; call it yourself to add indexes to a table that already exists,
     * where building one may be long and locking and so should not happen behind your back.
     */
    void createIndexes(GlobType globType);

    void addColumn(Field... column);

    void emptyTable(GlobType globType);

    GlobTypeExtractor extractType(String tableName);

    GlobType extractFromQuery(String query);

    default GlobType extractType(String tableName, Set<String> columnToIgnore) {
        return extractType(tableName).columnToIgnore(columnToIgnore).extract();
    }

    /**
     * Inserts the Globs, one row each; only the set fields are written. The Globs may be of different types.
     * A key already present throws {@code UniqueConstraintViolation}.
     */
    void populate(Collection<Glob> all);

    SqlService getJdbcSqlService();

    default void createTable(GlobType... types) {
        Arrays.stream(types).forEach(this::createTable);
    }

    default void emptyTable(GlobType... types) {
        Arrays.stream(types).forEach(this::emptyTable);
    }
}
