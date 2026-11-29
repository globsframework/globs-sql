package org.globsframework.sql;

import org.globsframework.sql.exceptions.SqlException;

/**
 * A prepared insert, update or delete, built by {@link SqlConnection} or one of its builders. Run it with
 * {@link #apply()} (there is no {@code run()} or {@code execute()}).
 */
public interface SqlRequest extends AutoCloseable {
    /**
     * Executes the request.
     *
     * @return the number of rows inserted, updated or deleted
     */
    int apply() throws SqlException;

    void close();
}
