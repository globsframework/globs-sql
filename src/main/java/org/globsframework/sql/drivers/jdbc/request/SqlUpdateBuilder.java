package org.globsframework.sql.drivers.jdbc.request;

import org.globsframework.core.metamodel.GlobType;
import org.globsframework.core.metamodel.fields.*;
import org.globsframework.core.model.Glob;
import org.globsframework.core.streams.accessors.*;
import org.globsframework.core.streams.accessors.utils.*;
import org.globsframework.sql.BatchSqlRequest;
import org.globsframework.sql.SqlRequest;
import org.globsframework.sql.SqlService;
import org.globsframework.sql.UpdateBuilder;
import org.globsframework.sql.constraints.Constraint;
import org.globsframework.sql.drivers.jdbc.SqlUpdateRequest;

import java.sql.Connection;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.Map;

public class SqlUpdateBuilder implements UpdateBuilder {
    private final Map<Field, FieldWithAccessor> values = new HashMap<>();
    private final Connection connection;
    private final GlobType globType;
    private final SqlService sqlService;
    private final Constraint constraint;

    public SqlUpdateBuilder(Connection connection, GlobType globType, SqlService sqlService,
                            Constraint constraint) {
        this.connection = connection;
        this.globType = globType;
        this.sqlService = sqlService;
        this.constraint = constraint;
    }

    public record FieldWithAccessor(Field field, Accessor accessor) {}

    public UpdateBuilder setUntyped(Field field, final Object value) {
        field.safeAccept(new FieldVisitor.AbstractWithErrorVisitor() {
            public void visitInteger(IntegerField field) {
                set(field, (Integer) value);
            }

            public void visitLong(LongField field) {
                set(field, (Long) value);
            }

            public void visitDouble(DoubleField field) {
                set(field, (Double) value);
            }

            public void visitString(StringField field) {
                set(field, (String) value);
            }

            public void visitBoolean(BooleanField field) {
                set(field, (Boolean) value);
            }

            public void visitBytes(BytesField field) {
                set(field, (byte[]) value);
            }

            public void visitGlob(GlobField<?> field) {
                set(field, (Glob) value);
            }

            public void visitGlobArray(GlobArrayField<?> field) {
                set(field, (Glob[]) value);
            }

            public void visitDate(DateField field) throws Exception {
                set(field, (LocalDate) value);
            }

            public void visitDateTime(DateTimeField field) throws Exception {
                set(field, (ZonedDateTime) value);
            }
        });
        return this;
    }

    public UpdateBuilder setUntyped(Field field, Accessor accessor) {
        addToMap(field, accessor);
        return this;
    }

    public UpdateBuilder set(IntegerField field, IntegerAccessor accessor) {
        addToMap(field, accessor);
        return this;
    }

    public UpdateBuilder set(IntegerField field, Integer value) {
        return set(field, new ValueIntegerAccessor(value));
    }

    public UpdateBuilder set(LongField field, LongAccessor accessor) {
        addToMap(field, accessor);
        return this;
    }

    public UpdateBuilder set(LongField field, Long value) {
        return set(field, new ValueLongAccessor(value));
    }

    public UpdateBuilder set(DoubleField field, DoubleAccessor accessor) {
        addToMap(field, accessor);
        return this;
    }

    public UpdateBuilder set(DoubleField field, Double value) {
        return set(field, new ValueDoubleAccessor(value));
    }

    public UpdateBuilder set(StringField field, StringAccessor accessor) {
        addToMap(field, accessor);
        return this;
    }

    public UpdateBuilder set(StringArrayField field, StringArrayAccessor accessor) {
        addToMap(field, accessor);
        return this;
    }

    public UpdateBuilder set(StringField field, String value) {
        return set(field, new ValueStringAccessor(value));
    }

    public UpdateBuilder set(DateTimeField field, ZonedDateTime value) {
        return set(field, new ValueDateTimeAccessor(value));
    }

    public UpdateBuilder set(DateField field, LocalDate value) {
        return set(field, new ValueDateAccessor(value));
    }

    public UpdateBuilder set(DateTimeField field, DateTimeAccessor accessor) {
        addToMap(field, accessor);
        return this;
    }

    private void addToMap(Field f, Accessor accessor) {
        values.put(f, new FieldWithAccessor(f, accessor));
    }

    public UpdateBuilder set(DateField field, DateAccessor accessor) {
        addToMap(field, accessor);
        return this;
    }

    public UpdateBuilder set(StringArrayField field, String[] value) {
        return set(field, new ValueStringArrayAccessor(value));
    }

    public UpdateBuilder set(BooleanField field, BooleanAccessor accessor) {
        addToMap(field, accessor);
        return this;
    }

    public UpdateBuilder set(BooleanField field, Boolean value) {
        return set(field, new ValueBooleanAccessor(value));
    }

    public UpdateBuilder set(BytesField field, byte[] value) {
        return set(field, new ValueBytesAccessor(value));
    }

    public UpdateBuilder set(BytesField field, BytesAccessor accessor) {
        addToMap(field, accessor);
        return this;
    }

    public UpdateBuilder set(GlobField<?> field, GlobAccessor accessor) {
        addToMap(field, accessor);
        return this;
    }

    public UpdateBuilder set(GlobArrayField<?> field, GlobsAccessor accessor) {
        addToMap(field, accessor);
        return this;
    }

    public UpdateBuilder set(GlobField<?> field, Glob value) {
        addToMap(field, new ValueGlobAccessor(value));
        return this;
    }

    public UpdateBuilder set(GlobArrayField<?> field, Glob[] values) {
        addToMap(field, new ValueGlobsAccessor(values));
        return this;
    }

    public UpdateBuilder set(LongArrayField field, LongArrayAccessor accessor) {
        addToMap(field, accessor);
        return this;
    }

    public UpdateBuilder set(LongArrayField field, long[] values) {
        addToMap(field, new ValueLongArrayAccessor(values));
        return this;
    }

    public SqlRequest getRequest() {
        try {
            return new SqlUpdateRequest(globType, constraint, values.values().toArray(FieldWithAccessor[]::new), connection, sqlService);
        } finally {
            values.clear();
        }
    }

    public BatchSqlRequest getBulkRequest() {
        try {
            return new SqlUpdateRequest(globType, constraint, values.values().toArray(FieldWithAccessor[]::new), connection, sqlService);
        } finally {
            values.clear();
        }
    }
}
