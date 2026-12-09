package org.globsframework.sql.constraints.impl;

import org.globsframework.core.metamodel.fields.Field;
import org.globsframework.core.utils.exceptions.InvalidParameter;
import org.globsframework.sql.constraints.Operand;
import org.globsframework.sql.constraints.OperandVisitor;

/**
 * A literal compared to a column. The value is checked against the field's value class when the
 * operand is built — the same check {@code Glob.set} does — so {@code equalUnchecked(longField, 5)}
 * fails here, at the call, rather than with a ClassCastException when the statement is bound.
 * A null value is let through: the SQL drivers reject it at bind time and ask for {@code isNull}.
 */
public class ValueOperand implements Operand {
    private final Field field;
    private final Object value;

    public ValueOperand(Field field, Object value) {
        try {
            field.checkValue(value);
        } catch (InvalidParameter e) {
            throw new IllegalArgumentException("Constraint on " + field.getFullName() + ": value '" + value + "' is a "
                                               + value.getClass().getName() + ", expected "
                                               + field.getValueClass().getName(), e);
        }
        this.field = field;
        this.value = value;
    }

    public <T extends OperandVisitor> T visitOperand(T visitor) {
        visitor.visitValueOperand(this);
        return visitor;
    }

    public Field getField() {
        return field;
    }

    public Object getValue() {
        return value;
    }
}
