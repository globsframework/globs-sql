package org.globsframework.sql.index.impl;

import org.globsframework.core.metamodel.fields.Field;
import org.globsframework.sql.index.IndexVisitor;
import org.globsframework.sql.index.MultiFieldNotUniqueIndex;

public class DefaultMultiFieldNotUniqueIndex extends AbstractMultiFieldIndex implements MultiFieldNotUniqueIndex {

    public DefaultMultiFieldNotUniqueIndex(String name, Field[] fields) {
        super(name, fields);
    }

    public <T extends IndexVisitor> T visit(T indexVisitor) {
        indexVisitor.visitNotUnique(this);
        return indexVisitor;
    }
}
