package org.globsframework.sql.index.impl;

import org.globsframework.core.metamodel.fields.Field;
import org.globsframework.sql.index.IndexVisitor;
import org.globsframework.sql.index.UniqueIndex;

public class DefaultUniqueIndex extends AbstractSingleIndex implements UniqueIndex {

    public DefaultUniqueIndex(String name, Field field) {
        super(name, field);
    }

    public <T extends IndexVisitor> T visit(T visitor) {
        visitor.visitUniqueIndex(this);
        return visitor;
    }

}
