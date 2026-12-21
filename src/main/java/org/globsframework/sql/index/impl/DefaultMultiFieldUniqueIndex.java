package org.globsframework.sql.index.impl;

import org.globsframework.core.metamodel.fields.Field;
import org.globsframework.sql.index.IndexVisitor;
import org.globsframework.sql.index.MultiFieldUniqueIndex;

public class DefaultMultiFieldUniqueIndex extends AbstractMultiFieldIndex implements MultiFieldUniqueIndex {

    public DefaultMultiFieldUniqueIndex(String name, Field[] fields) {
        super(name, fields);
    }

    public <T extends IndexVisitor> T visit(T indexVisitor) {
        indexVisitor.visitUnique(this);
        return indexVisitor;
    }

}
