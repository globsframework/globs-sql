package org.globsframework.sql;

import org.globsframework.core.model.FieldValues;
import org.globsframework.core.model.Glob;
import org.globsframework.core.streams.GlobStream;
import org.globsframework.core.utils.exceptions.ItemNotFound;
import org.globsframework.core.utils.exceptions.TooManyItems;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * A prepared query, from {@link SelectBuilder#getQuery()}. Read its result as Globs of the queried type
 * ({@link #executeAsGlobs()}, {@link #executeAsGlobStream()}) — only the selected fields are set — or row
 * by row through the accessors declared on the builder ({@link #execute()}).
 * <p>
 * A query from {@link SelectBuilder#getQuery()} runs once: it closes its statement when its result is
 * closed. One from {@link SelectBuilder#getNotAutoCloseQuery()} can run again and must be closed by the
 * caller.
 */
public interface SelectQuery extends AutoCloseable {
    Stream<?> executeAsStream();

    /**
     * @return the rows as a lazy stream of Globs; close the stream (or the query) when done
     */
    Stream<Glob> executeAsGlobStream();

    Stream<FieldValues> executeAsFieldValuesStream();

    /**
     * Runs the query for reading through accessors: those obtained from the builder
     * ({@code retrieve...}, {@code select(field, ref)}) or from {@link GlobStream#getAccessor}. Each
     * {@code next()} moves them all to the next row.
     */
    GlobStream execute();

    /**
     * @return every row, as Globs of the queried type in which the selected fields are set
     */
    List<Glob> executeAsGlobs();

//    Collection<Glob> executeAsGlob();

    default Glob executeUnique() throws ItemNotFound, TooManyItems {
        return executeOne().orElseThrow(() -> new ItemNotFound("For " + toString()));
    }

    default Optional<Glob> executeOne() throws TooManyItems {
        List<Glob> globs = executeAsGlobs();
        if (globs.size() == 1) {
            return Optional.of(globs.get(0));
        }
        if (globs.isEmpty()) {
            return Optional.empty();
        }
        throw new TooManyItems("Too many results for: " + toString());
    }

//    <T> CompletableFuture<T> executeAsFutureStream(Consumer<?> consumer, Consumer<?> onComplete);
//
//    <T> CompletableFuture<T> executeAsFutureGlobStream(Consumer<?> consumer, Consumer<?> onComplete);
//
//    <T> CompletableFuture<T> executeAsFutureGlobs(Consumer<?> consumer, Consumer<?> onComplete);

    void close();
}
