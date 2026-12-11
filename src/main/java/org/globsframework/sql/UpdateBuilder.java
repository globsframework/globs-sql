package org.globsframework.sql;

import org.globsframework.core.metamodel.fields.*;
import org.globsframework.core.model.Glob;
import org.globsframework.core.streams.accessors.*;

import java.time.LocalDate;
import java.time.ZonedDateTime;

/**
 * Builds an update of the rows matching the constraint given to
 * {@link SqlConnection#getUpdateBuilder}: give the new values with {@code update(field, value)} (not
 * {@code set}), then {@code getRequest().execute()}.
 * <pre>{@code
 * db.getUpdateBuilder(Customer.TYPE, Constraints.equal(Customer.ID, 2))
 *         .set(Customer.CITY, "Paris")
 *         .getRequest()
 *         .execute();
 * }</pre>
 */
public interface UpdateBuilder {

    UpdateBuilder setUntyped(Field field, Object value);

    UpdateBuilder setUntyped(Field field, Accessor accessor);

    UpdateBuilder set(IntegerField field, IntegerAccessor accessor);

    UpdateBuilder set(IntegerField field, Integer value);

    UpdateBuilder set(LongField field, LongAccessor accessor);

    UpdateBuilder set(LongField field, Long value);

    UpdateBuilder set(DoubleField field, DoubleAccessor accessor);

    UpdateBuilder set(DoubleField field, Double value);

    UpdateBuilder set(StringField field, StringAccessor accessor);

    UpdateBuilder set(StringArrayField field, StringArrayAccessor accessor);

    UpdateBuilder set(StringField field, String value);

    UpdateBuilder set(DateTimeField field, ZonedDateTime value);

    UpdateBuilder set(DateField field, LocalDate value);

    UpdateBuilder set(DateTimeField field, DateTimeAccessor accessor);

    UpdateBuilder set(DateField field, DateAccessor accessor);

    UpdateBuilder set(StringArrayField field, String[] value);

    UpdateBuilder set(BooleanField field, BooleanAccessor accessor);

    UpdateBuilder set(BooleanField field, Boolean value);

    UpdateBuilder set(BytesField field, byte[] value);

    UpdateBuilder set(BytesField field, BytesAccessor accessor);

    UpdateBuilder set(GlobField<?> field, GlobAccessor accessor);

    UpdateBuilder set(GlobField<?> field, Glob value);

    UpdateBuilder set(GlobArrayField<?> field, GlobsAccessor accessor);

    UpdateBuilder set(GlobArrayField<?> field, Glob[] values);

    UpdateBuilder set(LongArrayField field, LongArrayAccessor accessor);

    UpdateBuilder set(LongArrayField field, long[] values);

    SqlRequest getRequest();

    BatchSqlRequest getBulkRequest();


    @Deprecated
    default UpdateBuilder updateUntyped(Field field, Object value) {
        return setUntyped(field, value);
    }

    @Deprecated
    default UpdateBuilder updateUntyped(Field field, Accessor accessor) {
        return setUntyped(field, accessor);
    }

    @Deprecated
    default UpdateBuilder update(IntegerField field, IntegerAccessor accessor) {
        return set(field, accessor);
    }

    @Deprecated
    default UpdateBuilder update(IntegerField field, Integer value) {
        return set(field, value);
    }

    @Deprecated
    default UpdateBuilder update(LongField field, LongAccessor accessor) {
        return set(field, accessor);
    }

    @Deprecated
    default UpdateBuilder update(LongField field, Long value) {
        return set(field, value);
    }

    @Deprecated
    default UpdateBuilder update(DoubleField field, DoubleAccessor accessor) {
        return set(field, accessor);
    }

    @Deprecated
    default UpdateBuilder update(DoubleField field, Double value) {
        return set(field, value);
    }

    @Deprecated
    default UpdateBuilder update(StringField field, StringAccessor accessor) {
        return set(field, accessor);
    }

    @Deprecated
    default UpdateBuilder update(StringArrayField field, StringArrayAccessor accessor) {
        return set(field, accessor);
    }

    @Deprecated
    default UpdateBuilder update(StringField field, String value) {
        return set(field, value);
    }

    @Deprecated
    default UpdateBuilder update(DateTimeField field, ZonedDateTime value) {
        return set(field, value);
    }

    @Deprecated
    default UpdateBuilder update(DateField field, LocalDate value) {
        return set(field, value);
    }

    @Deprecated
    default UpdateBuilder update(DateTimeField field, DateTimeAccessor accessor) {
        return set(field, accessor);
    }

    @Deprecated
    default UpdateBuilder update(DateField field, DateAccessor accessor) {
        return set(field, accessor);
    }

    @Deprecated
    default UpdateBuilder update(StringArrayField field, String[] value) {
        return set(field, value);
    }

    @Deprecated
    default UpdateBuilder update(BooleanField field, BooleanAccessor accessor) {
        return set(field, accessor);
    }

    @Deprecated
    default UpdateBuilder update(BooleanField field, Boolean value) {
        return set(field, value);
    }

    @Deprecated
    default UpdateBuilder update(BytesField field, byte[] value) {
        return set(field, value);
    }

    @Deprecated
    default UpdateBuilder update(BytesField field, BytesAccessor accessor) {
        return set(field, accessor);
    }

    @Deprecated
    default UpdateBuilder update(GlobField<?> field, GlobAccessor accessor) {
        return set(field, accessor);
    }

    @Deprecated
    default UpdateBuilder update(GlobField<?> field, Glob value) {
        return set(field, value);
    }

    @Deprecated
    default UpdateBuilder update(GlobArrayField<?> field, GlobsAccessor accessor) {
        return set(field, accessor);
    }

    @Deprecated
    default UpdateBuilder update(GlobArrayField<?> field, Glob[] values) {
        return set(field, values);
    }

    @Deprecated
    default UpdateBuilder update(LongArrayField field, LongArrayAccessor accessor) {
        return set(field, accessor);
    }

    @Deprecated
    default UpdateBuilder update(LongArrayField field, long[] values) {
        return set(field, values);
    }
}
