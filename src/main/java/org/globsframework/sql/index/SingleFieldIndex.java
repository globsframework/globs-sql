package org.globsframework.sql.index;

import org.globsframework.core.metamodel.fields.Field;

public interface SingleFieldIndex extends Index {
    Field getField();

}
