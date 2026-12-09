package org.globsframework.sql.drivers.jdbc.impl;

import com.google.gson.Gson;
import com.google.gson.TypeAdapter;
import com.google.gson.reflect.TypeToken;
import org.globsframework.core.metamodel.annotations.IsDate;
import org.globsframework.core.metamodel.annotations.IsDateTime;
import org.globsframework.core.metamodel.fields.*;
import org.globsframework.core.model.Glob;
import org.globsframework.json.GSonUtils;
import org.globsframework.sql.NativeValueBinder;
import org.globsframework.sql.annotations.DbColumnType;
import org.globsframework.sql.annotations.DbJson;
import org.globsframework.sql.annotations.IsTimestamp;
import org.globsframework.sql.annotations.IsUuid;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.stream.Collectors;

public class SqlValueFieldVisitor extends FieldVisitor.AbstractWithErrorVisitor {
    private static Gson gson = new Gson();
    private static final TypeAdapter adapter = gson.getAdapter(TypeToken.getArray(String.class));
    private PreparedStatement preparedStatement;
    private final NativeValueBinder nativeValueBinder;
    private Object value;
    private int index;

    public SqlValueFieldVisitor(PreparedStatement preparedStatement) {
        this(preparedStatement, NativeValueBinder.AS_STRING);
    }

    public SqlValueFieldVisitor(PreparedStatement preparedStatement, NativeValueBinder nativeValueBinder) {
        this.preparedStatement = preparedStatement;
        this.nativeValueBinder = nativeValueBinder == null ? NativeValueBinder.AS_STRING : nativeValueBinder;
    }

    /**
     * True when the column is not a string column, whatever the value looks like on the Java side.
     */
    private static boolean isNativeType(Field field) {
        return field.hasAnnotation(IsUuid.KEY) || field.hasAnnotation(DbJson.KEY)
               || field.hasAnnotation(DbColumnType.KEY);
    }

    private void setText(Field field, String text) throws SQLException {
        if (isNativeType(field)) {
            nativeValueBinder.bind(preparedStatement, index, text);
        } else {
            preparedStatement.setString(index, text);
        }
    }

    public void setValue(Object value, int index) {
        this.value = value;
        this.index = index;
    }

    /**
     * An {@code IsDate} integer or long holds a day count since 1970-01-01. The java.sql.Date is built
     * at local midnight, as {@code DateIntegerSqlAccessor}/{@code DateLongSqlAccessor} read it back from
     * the local year/month/day: {@code new Date(days * 86_400_000)} was UTC midnight, the previous day
     * once read in a zone west of UTC.
     */
    private static Date epochDayToSqlDate(long epochDay) {
        return Date.valueOf(LocalDate.ofEpochDay(epochDay));
    }

    public void visitInteger(IntegerField field) throws Exception {
        if (field.hasAnnotation(IsDate.KEY)) {
            if (value == null) {
                preparedStatement.setNull(index, Types.DATE);
            } else {
                preparedStatement.setDate(index, epochDayToSqlDate((Integer) value));
            }
        } else {
            if (value == null) {
                preparedStatement.setNull(index, Types.INTEGER);
            } else {
                preparedStatement.setInt(index, (Integer) value);
            }
        }
    }

    public void visitDate(DateField field) throws Exception {
        if (value == null) {
            preparedStatement.setNull(index, Types.DATE);
        } else {
            preparedStatement.setDate(index, Date.valueOf(((LocalDate) value)));
        }
    }

    public void visitDateTime(DateTimeField field) throws Exception {
        if (value == null) {
            preparedStatement.setNull(index, Types.TIMESTAMP);
        } else {
            preparedStatement.setTimestamp(index, Timestamp.from(((ZonedDateTime) value).toInstant()));
        }
    }

    public void visitLong(LongField field) throws Exception {
        if (field.hasAnnotation(IsDate.KEY)) {
            if (value == null) {
                preparedStatement.setNull(index, Types.DATE);
            } else {
                preparedStatement.setDate(index, epochDayToSqlDate((Long) value));
            }
        } else if (field.hasAnnotation(IsDateTime.KEY)) {
            if (value == null) {
                preparedStatement.setNull(index, Types.TIMESTAMP);
            } else {
                preparedStatement.setTimestamp(index, new Timestamp((Long) value));
            }
        } else if (field.hasAnnotation(IsTimestamp.KEY)) {
            if (value == null) {
                preparedStatement.setNull(index, Types.TIMESTAMP);
            } else {
                preparedStatement.setTimestamp(index, new Timestamp((Long) value));
            }
        } else {
            if (value == null) {
                preparedStatement.setNull(index, Types.BIGINT);
            } else {
                preparedStatement.setLong(index, (Long) value);
            }
        }
    }

    public void visitDouble(DoubleField field) throws Exception {
        if (value == null) {
            preparedStatement.setNull(index, Types.DOUBLE);
        } else {
            preparedStatement.setDouble(index, (Double) value);
        }
    }

    public void visitString(StringField field) throws Exception {
        if (value == null) {
            preparedStatement.setNull(index, isNativeType(field) ? Types.OTHER : Types.VARCHAR);
        } else {
            setText(field, (String) value);
        }
    }

    public void visitStringArray(StringArrayField field) throws Exception {
        if (value == null) {
            preparedStatement.setNull(index, Types.VARCHAR);
        } else {
            preparedStatement.setString(index, adapter.toJson(value));
        }
    }

    public void visitLongArray(LongArrayField field) throws Exception {
        if (value == null) {
            preparedStatement.setNull(index, Types.VARCHAR);
        } else {
            preparedStatement.setString(index, Arrays.stream((long[]) value).mapToObj(Long::toString).collect(Collectors.joining(",")));
        }
    }

    public void visitBoolean(BooleanField field) throws Exception {
        if (value == null) {
            preparedStatement.setNull(index, Types.BOOLEAN);
        } else {
            preparedStatement.setBoolean(index, (Boolean) value);
        }
    }

    public void visitGlob(GlobField<?> field) throws Exception {
        if (value == null) {
            preparedStatement.setNull(index, isNativeType(field) ? Types.OTHER : Types.VARCHAR);
        } else {
            setText(field, this.value instanceof Glob ? GSonUtils.encode((Glob) this.value, true) : ((String) this.value));
        }
    }

    public void visitGlobArray(GlobArrayField<?> field) throws Exception {
        if (value == null) {
            preparedStatement.setNull(index, isNativeType(field) ? Types.OTHER : Types.VARCHAR);
        } else {
            setText(field, this.value instanceof Glob[] ? GSonUtils.encode((Glob[]) this.value, true) : ((String) this.value));
        }
    }

    public void visitUnionGlob(GlobUnionField field) throws Exception {
        if (value == null) {
            preparedStatement.setNull(index, isNativeType(field) ? Types.OTHER : Types.VARCHAR);
        } else {
            setText(field, this.value instanceof Glob ? GSonUtils.encode((Glob) this.value, true) : ((String) this.value));
        }
    }

    public void visitUnionGlobArray(GlobArrayUnionField field) throws Exception {
        if (value == null) {
            preparedStatement.setNull(index, isNativeType(field) ? Types.OTHER : Types.VARCHAR);
        } else {
            setText(field, this.value instanceof Glob[] ? GSonUtils.encode((Glob[]) this.value, true) : ((String) this.value));
        }
    }

    public void visitBytes(BytesField field) throws Exception {
        if (value == null) {
            preparedStatement.setNull(index, Types.BINARY);
        } else {
            preparedStatement.setBytes(index, (byte[]) value);
        }
    }
}
