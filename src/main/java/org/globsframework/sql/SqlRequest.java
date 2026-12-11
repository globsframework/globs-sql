package org.globsframework.sql;

import org.globsframework.sql.exceptions.SqlException;

/**
 * A prepared insert, update or delete, built by {@link SqlConnection} or one of its builders. Run it with
 * {@link #execute()}.
 */
public interface SqlRequest extends AutoCloseable {
    /**
     * Executes the request.
     *
     * @return the number of rows inserted, updated or deleted
     */
    int execute() throws SqlException;

    void close();
}
