package org.globsframework.sql.index.impl;

import org.globsframework.core.metamodel.fields.Field;
import org.globsframework.sql.index.SingleFieldIndex;

import java.util.stream.Stream;

public abstract class AbstractSingleIndex implements SingleFieldIndex {
    private final String name;
    private final Field field;

    public AbstractSingleIndex(String name, Field field) {
        this.name = name;
        this.field = field;
    }

    public String getName() {
        return name;
    }

    public Field getField() {
        return field;
    }

    public Stream<Field> fields() {
        return Stream.of(field);
    }

    public boolean equals(Object o) {
        return o != null && o.getClass() == getClass()
               && name.equals(((AbstractSingleIndex) o).name) && field == ((AbstractSingleIndex) o).field;
    }

    public int hashCode() {
        return 31 * name.hashCode() + field.hashCode();
    }

    public String toString() {
        return name + "(" + field.getName() + ")";
    }
}
