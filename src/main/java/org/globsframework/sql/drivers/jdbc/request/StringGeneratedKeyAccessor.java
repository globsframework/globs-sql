package org.globsframework.sql.drivers.jdbc.request;

import org.globsframework.core.metamodel.fields.StringField;
import org.globsframework.core.streams.accessors.StringAccessor;
import org.globsframework.sql.SqlService;
import org.globsframework.sql.exceptions.SqlException;

import java.sql.ResultSet;
import java.sql.SQLException;

public class StringGeneratedKeyAccessor implements GeneratedKeyAccessor, StringAccessor {
    private final StringField field;
    private boolean hasGeneratedKey;
    private String generatedKey;

    public StringGeneratedKeyAccessor(StringField field) {
        this.field = field;
    }

    public void setResult(ResultSet resultSet, SqlService sqlService) {
        reset();
        try {
            int index = resultSet.findColumn(sqlService.getColumnName(field, false));
            generatedKey = resultSet.getString(index);
            hasGeneratedKey = true;
        } catch (SQLException e) {
            throw new SqlException(e);
        }
    }

    public void reset() {
        hasGeneratedKey = false;
        generatedKey = null;
    }


    public String getString() {
        if (hasGeneratedKey) {
            return generatedKey;
        } else {
            throw new SqlException("No generated key.");
        }
    }

    public boolean wasNull() {
        return false;
    }

    public Object getObjectValue() {
        return getString();
    }
}
