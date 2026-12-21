package org.globsframework.sql.index;

import org.globsframework.core.metamodel.fields.Field;

public interface MultiFieldIndex extends Index {

    Field[] getFields();

}
