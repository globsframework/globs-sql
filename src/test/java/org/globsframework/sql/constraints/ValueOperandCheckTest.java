package org.globsframework.sql.constraints;

import org.globsframework.core.metamodel.fields.Field;
import org.globsframework.sql.model.DummyObject;
import org.junit.Test;

import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.junit.Assert.*;

/**
 * The untyped (Field, Object) constraints are named xxxUnchecked so the compiler rejects a mistyped
 * value on the typed overloads; what still goes through them is checked when the operand is built,
 * not when the statement is bound.
 */
public class ValueOperandCheckTest {

    @Test
    public void uncheckedAcceptsTheFieldValueClass() {
        Field field = DummyObject.CREATED_AT;
        assertNotNull(Constraints.equalUnchecked(field, 5L));
        assertNotNull(Constraints.betweenUnchecked(DummyObject.VALUE, 1.0, 2.0));
    }

    @Test
    public void uncheckedRejectsAnotherClassAtConstruction() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> Constraints.equalUnchecked(DummyObject.CREATED_AT, 5));
        assertTrue(e.getMessage(), e.getMessage().contains("dummyObject.createdAt"));
        assertTrue(e.getMessage(), e.getMessage().contains("java.lang.Integer"));
        assertTrue(e.getMessage(), e.getMessage().contains("java.lang.Long"));

        assertThrows(IllegalArgumentException.class, () -> Constraints.lessThanUnchecked(DummyObject.NAME, 42));
        assertThrows(IllegalArgumentException.class, () -> Constraints.betweenUnchecked(DummyObject.ID, 1, 2L));
    }

    @Test
    public void columnRefValuesAreCheckedToo() {
        // ColumnRef has no typed overload: the check is the only guard
        org.globsframework.sql.ColumnRef column = new org.globsframework.sql.ColumnRef(null, DummyObject.ID);
        assertThrows(IllegalArgumentException.class, () -> Constraints.equal(column, "1"));
    }

    @Test
    public void everyComparisonHasTheSameTypedOverloads() {
        ZonedDateTime now = ZonedDateTime.now(ZoneId.of("UTC"));
        assertNotNull(Constraints.lessThan(DummyObject.VALUE, 1.5));
        assertNotNull(Constraints.greaterOrEqual(DummyObject.NAME, "m"));
        assertNotNull(Constraints.notEqual(DummyObject.ID, 3));
        assertNotNull(Constraints.lessOrEqual(DummyObject.REAL_DATE_TIME, now));
        assertNotNull(Constraints.between(DummyObject.REAL_DATE_TIME, now, now));
        assertNotNull(Constraints.equal(DummyObject.VALUE, 1.5));
    }
}
