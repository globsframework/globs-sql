package org.globsframework.sql;

import org.globsframework.core.metamodel.fields.*;
import org.globsframework.core.model.Glob;
import org.globsframework.core.streams.accessors.*;

import java.time.LocalDate;
import java.time.ZonedDateTime;

/**
 * Builds an update of the rows matching the constraint given to
 * {@link SqlConnection#getUpdateBuilder}: give the new values with {@code update(field, value)} (not
 * {@code set}), then {@code getRequest().apply()}.
 * <pre>{@code
 * db.getUpdateBuilder(Customer.TYPE, Constraints.equal(Customer.ID, 2))
 *         .update(Customer.CITY, "Paris")
 *         .getRequest()
 *         .apply();
 * }</pre>
 */
public interface UpdateBuilder {

    UpdateBuilder updateUntyped(Field field, Object value);

    UpdateBuilder updateUntyped(Field field, Accessor accessor);

    UpdateBuilder update(IntegerField field, IntegerAccessor accessor);

    UpdateBuilder update(IntegerField field, Integer value);

    UpdateBuilder update(LongField field, LongAccessor accessor);

    UpdateBuilder update(LongField field, Long value);

    UpdateBuilder update(DoubleField field, DoubleAccessor accessor);

    UpdateBuilder update(DoubleField field, Double value);

    UpdateBuilder update(StringField field, StringAccessor accessor);

    UpdateBuilder update(StringArrayField field, StringArrayAccessor accessor);

    UpdateBuilder update(StringField field, String value);

    UpdateBuilder update(DateTimeField field, ZonedDateTime value);

    UpdateBuilder update(DateField field, LocalDate value);

    UpdateBuilder update(DateTimeField field, DateTimeAccessor accessor);

    UpdateBuilder update(DateField field, DateAccessor accessor);

    UpdateBuilder update(StringArrayField field, String[] value);

    UpdateBuilder update(BooleanField field, BooleanAccessor accessor);

    UpdateBuilder update(BooleanField field, Boolean value);

    UpdateBuilder update(BytesField field, byte[] value);

    UpdateBuilder update(BytesField field, BytesAccessor accessor);

    UpdateBuilder update(GlobField<?> field, GlobAccessor accessor);

    UpdateBuilder update(GlobField<?> field, Glob value);

    UpdateBuilder update(GlobArrayField<?> field, GlobsAccessor accessor);

    UpdateBuilder update(GlobArrayField<?> field, Glob[] values);

    UpdateBuilder update(LongArrayField field, LongArrayAccessor accessor);

    UpdateBuilder update(LongArrayField field, long[] values);

    SqlRequest getRequest();

    BatchSqlRequest getBulkRequest();
}
