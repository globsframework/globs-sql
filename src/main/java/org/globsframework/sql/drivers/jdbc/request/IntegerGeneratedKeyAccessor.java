package org.globsframework.sql.drivers.jdbc.request;

import org.globsframework.core.metamodel.fields.IntegerField;
import org.globsframework.core.streams.accessors.IntegerAccessor;
import org.globsframework.sql.SqlService;
import org.globsframework.sql.exceptions.SqlException;

import java.sql.ResultSet;
import java.sql.SQLException;

public class IntegerGeneratedKeyAccessor implements GeneratedKeyAccessor, IntegerAccessor {
    private final IntegerField field;
    private boolean hasGeneratedKey;
    private Integer generatedKey;

    public IntegerGeneratedKeyAccessor(IntegerField field) {
        this.field = field;
    }

    public void setResult(ResultSet resultSet, SqlService sqlService) {
        reset();
        try {
            int index = resultSet.findColumn(sqlService.getColumnName(field, false));
            generatedKey = resultSet.getInt(index);
            hasGeneratedKey = true;
        } catch (SQLException e) {
            throw new SqlException(e);
        }
    }

    public void reset() {
        hasGeneratedKey = false;
        generatedKey = null;
    }

    public Integer getInteger() {
        return getValue(0);
    }

    public int getValue(int valueIfNull) {
        if (hasGeneratedKey) {
            return generatedKey;
        } else {
            throw new SqlException("No generated key for request : ");
        }
    }

    public boolean wasNull() {
        return false;
    }

    public Object getObjectValue() {
        return getInteger();
    }
}
