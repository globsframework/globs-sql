package org.globsframework.sql.index.impl;

import org.globsframework.core.metamodel.fields.Field;
import org.globsframework.sql.index.MultiFieldIndex;

import java.util.Arrays;
import java.util.stream.Stream;

public abstract class AbstractMultiFieldIndex implements MultiFieldIndex {
    private final String name;
    private final Field[] fields;

    public AbstractMultiFieldIndex(String name, Field[] fields) {
        this.name = name;
        this.fields = fields;
    }

    public String getName() {
        return name;
    }

    public Stream<Field> fields() {
        return Stream.of(fields);
    }

    public Field[] getFields() {
        return fields;
    }

    public boolean equals(Object o) {
        return o != null && o.getClass() == getClass()
               && name.equals(((AbstractMultiFieldIndex) o).name) && Arrays.equals(fields, ((AbstractMultiFieldIndex) o).fields);
    }

    public int hashCode() {
        return 31 * name.hashCode() + Arrays.hashCode(fields);
    }

    public String toString() {
        return name + Arrays.stream(fields).map(Field::getName).toList();
    }
}
