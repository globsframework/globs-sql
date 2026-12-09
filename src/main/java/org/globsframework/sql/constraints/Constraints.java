package org.globsframework.sql.constraints;

import org.globsframework.core.metamodel.fields.*;
import org.globsframework.core.model.FieldValues;
import org.globsframework.core.streams.accessors.*;
import org.globsframework.core.utils.exceptions.UnexpectedApplicationState;
import org.globsframework.sql.ColumnRef;
import org.globsframework.sql.SubQuery;
import org.globsframework.sql.TableRef;
import org.globsframework.sql.constraints.impl.*;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.Set;

/**
 * Factory of the conditions used by queries, updates and deletes.
 * <ul>
 * <li>comparisons: {@code equal}, {@code notEqual}, {@code lessThan} ({@code <}),
 *     {@code lessOrEqual} ({@code <=}), {@code greaterThan} ({@code >}),
 *     {@code greaterOrEqual} ({@code >=}), {@code between}. The method name is the SQL operator
 *     rendered. Each operator takes a typed value ({@code lessThan(IntegerField, Integer)}), a second
 *     {@code Field} or an {@code Accessor}. The untyped form, for generic code holding a {@code Field}
 *     and an {@code Object}, has its own name: {@code equalUnchecked}, {@code lessThanUnchecked},
 *     {@code betweenUnchecked}... — a distinct name so a typo in the value type is a compile error
 *     instead of a silent fallback. The value of an unchecked call is still checked against the
 *     field's value class when the constraint is built ({@link IllegalArgumentException});</li>
 * <li>sets and nulls: {@code in}, {@code notIn}, {@code isNull}, {@code isNotNull};</li>
 * <li>strings: {@code contains}, {@code startWith}, {@code endWith} and their {@code IgnoreCase} and
 *     {@code not} variants, regular expressions (there is no {@code like});</li>
 * <li>combination: {@code and}, {@code or}, {@code not};</li>
 * <li>columns of a joined table: the overloads taking a {@link org.globsframework.sql.ColumnRef}
 *     ({@code equal(left, right)}, {@code equal(column, value)}, ...).</li>
 * </ul>
 * <pre>{@code
 * Constraints.and(Constraints.equal(Customer.CITY, "Paris"), Constraints.startWith(Customer.NAME, "Z"))
 * }</pre>
 */
public class Constraints {
    private Constraints() {
    }

    public static Constraint keyEquals(final KeyConstraint keyAccessor) {
        Field[] list = keyAccessor.getGlobType().getKeyFields();
        Constraint constraint = null;
        for (final Field field : list) {
            constraint = Constraints.and(constraint, Constraints.equal(field,
                    new KeyElementAccessor(keyAccessor, field)));
        }
        return constraint;
    }

    public static Constraint fieldsEqual(FieldValues values) {
        try {
            ConstraintsFunctor functor = new ConstraintsFunctor(values);
            values.apply(functor);
            return functor.getConstraint();
        } catch (Exception e) {
            throw new UnexpectedApplicationState(e);
        }
    }

    // ------------------------------------------------------------------------------------------
    // Comparisons. The method name is the SQL operator rendered: lessThan is '<', lessOrEqual '<=',
    // greaterThan '>', greaterOrEqual '>='. Every operator takes a typed value, a second Field or an
    // Accessor. The (Field, Object) form is named xxxUnchecked on purpose: under the same name it
    // would catch every mistyped value (equal(longField, 5) binds an Integer) and the compiler would
    // never complain. ValueOperand still checks the value against the field when it is built.
    // ------------------------------------------------------------------------------------------

    public static Constraint equal(DoubleField field, Double value) {
        return new EqualConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint equal(DateTimeField field, ZonedDateTime value) {
        return new EqualConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint equalUnchecked(Field field, Object value) {
        return new EqualConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint equal(Field field, Accessor accessor) {
        return new EqualConstraint(new FieldOperand(field), new AccessorOperand(field, accessor));
    }

    public static Constraint equal(Field field1, Field field2) {
        return new EqualConstraint(new FieldOperand(field1), new FieldOperand(field2));
    }

    public static Constraint equal(DateField field, LocalDate localDate) {
        return new EqualConstraint(new FieldOperand(field), new ValueOperand(field, localDate));
    }

    public static Constraint equal(IntegerField field, Integer value) {
        return new EqualConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint equal(LongField field, Long value) {
        return new EqualConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint equal(DoubleField field, DoubleAccessor accessor) {
        return new EqualConstraint(new FieldOperand(field), new AccessorOperand(field, accessor));
    }

    public static Constraint equal(StringField field, StringAccessor accessor) {
        return new EqualConstraint(new FieldOperand(field), new AccessorOperand(field, accessor));
    }

    public static Constraint equal(StringField field, String value) {
        return new EqualConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint equal(StringArrayField field, StringArrayAccessor accessor) {
        return new EqualConstraint(new FieldOperand(field), new AccessorOperand(field, accessor));
    }

    public static Constraint equal(StringArrayField field, String[] value) {
        return new EqualConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint equal(LongArrayField field, LongArrayAccessor accessor) {
        return new EqualConstraint(new FieldOperand(field), new AccessorOperand(field, accessor));
    }

    public static Constraint equal(LongArrayField field, long[] value) {
        return new EqualConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint equal(IntegerField field, IntegerAccessor accessor) {
        return new EqualConstraint(new FieldOperand(field), new AccessorOperand(field, accessor));
    }

    public static Constraint equal(LongField field, LongAccessor accessor) {
        return new EqualConstraint(new FieldOperand(field), new AccessorOperand(field, accessor));
    }

    public static Constraint equal(BooleanField field, boolean value) {
        return new EqualConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint notEqual(IntegerField field, Integer value) {
        return new NotEqualConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint notEqual(LongField field, Long value) {
        return new NotEqualConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint notEqual(DoubleField field, Double value) {
        return new NotEqualConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint notEqual(DateField field, LocalDate value) {
        return new NotEqualConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint notEqual(DateTimeField field, ZonedDateTime value) {
        return new NotEqualConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint notEqual(BooleanField field, boolean value) {
        return new NotEqualConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint notEqualUnchecked(Field field, Object value) {
        return new NotEqualConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint notEqual(Field field1, Field field2) {
        return new NotEqualConstraint(new FieldOperand(field1), new FieldOperand(field2));
    }

    public static Constraint notEqual(StringField field, String value) {
        return new NotEqualConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint lessThan(DoubleField field, Double value) {
        return new StrictlyLesserThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint lessThan(StringField field, String value) {
        return new StrictlyLesserThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint lessThan(DateField field, LocalDate value) {
        return new StrictlyLesserThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint lessThan(DateTimeField field, ZonedDateTime value) {
        return new StrictlyLesserThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint lessThanUnchecked(Field field, Object value) {
        return new StrictlyLesserThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint lessThan(Field field1, Field field2) {
        return new StrictlyLesserThanConstraint(new FieldOperand(field1), new FieldOperand(field2));
    }

    public static Constraint lessThan(Field field, Accessor accessor) {
        return new StrictlyLesserThanConstraint(new FieldOperand(field), new AccessorOperand(field, accessor));
    }

    public static Constraint lessThan(IntegerField field, Integer value) {
        return new StrictlyLesserThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint lessThan(LongField field, Long value) {
        return new StrictlyLesserThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint lessOrEqual(DoubleField field, Double value) {
        return new LessThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint lessOrEqual(StringField field, String value) {
        return new LessThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint lessOrEqual(DateField field, LocalDate value) {
        return new LessThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint lessOrEqual(DateTimeField field, ZonedDateTime value) {
        return new LessThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint lessOrEqualUnchecked(Field field, Object value) {
        return new LessThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint lessOrEqual(Field field1, Field field2) {
        return new LessThanConstraint(new FieldOperand(field1), new FieldOperand(field2));
    }

    public static Constraint lessOrEqual(Field field, Accessor accessor) {
        return new LessThanConstraint(new FieldOperand(field), new AccessorOperand(field, accessor));
    }

    public static Constraint lessOrEqual(IntegerField field, Integer value) {
        return new LessThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint lessOrEqual(LongField field, Long value) {
        return new LessThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint greaterThan(DoubleField field, Double value) {
        return new StrictlyBiggerThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint greaterThan(StringField field, String value) {
        return new StrictlyBiggerThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint greaterThan(DateField field, LocalDate value) {
        return new StrictlyBiggerThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint greaterThan(DateTimeField field, ZonedDateTime value) {
        return new StrictlyBiggerThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint greaterThanUnchecked(Field field, Object value) {
        return new StrictlyBiggerThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint greaterThan(Field field1, Field field2) {
        return new StrictlyBiggerThanConstraint(new FieldOperand(field1), new FieldOperand(field2));
    }

    public static Constraint greaterThan(Field field, Accessor accessor) {
        return new StrictlyBiggerThanConstraint(new FieldOperand(field), new AccessorOperand(field, accessor));
    }

    public static Constraint greaterThan(IntegerField field, Integer value) {
        return new StrictlyBiggerThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint greaterThan(LongField field, Long value) {
        return new StrictlyBiggerThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint greaterOrEqual(DoubleField field, Double value) {
        return new BiggerThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint greaterOrEqual(StringField field, String value) {
        return new BiggerThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint greaterOrEqual(DateField field, LocalDate value) {
        return new BiggerThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint greaterOrEqual(DateTimeField field, ZonedDateTime value) {
        return new BiggerThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint greaterOrEqualUnchecked(Field field, Object value) {
        return new BiggerThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint greaterOrEqual(Field field1, Field field2) {
        return new BiggerThanConstraint(new FieldOperand(field1), new FieldOperand(field2));
    }

    public static Constraint greaterOrEqual(Field field, Accessor accessor) {
        return new BiggerThanConstraint(new FieldOperand(field), new AccessorOperand(field, accessor));
    }

    public static Constraint greaterOrEqual(IntegerField field, Integer value) {
        return new BiggerThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint greaterOrEqual(LongField field, Long value) {
        return new BiggerThanConstraint(new FieldOperand(field), new ValueOperand(field, value));
    }

    public static Constraint and(Constraint arg1, Constraint arg2) {
        return AndConstraint.build(arg1, arg2);
    }

    public static Constraint and(Constraint arg1, Constraint arg2, Constraint arg3) {
        return and(arg1, and(arg2, arg3));
    }

    public static Constraint and(Constraint... args) {
        return AndConstraint.build(args);
    }

    public static Constraint or(Constraint arg1, Constraint arg2) {
        return OrConstraint.build(arg1, arg2);
    }

    public static Constraint or(Constraint... args) {
        return OrConstraint.build(args);
    }

    public static Constraint in(Field field, Set<?> infos) {
        return new InConstraint(field, infos);
    }

    public static Constraint notIn(Field field, Set<?> infos) {
        return new NotInConstraint(field, infos);
    }

    public static Constraint contains(StringField field, String value) {
        return new ContainsConstraint(field, value, ConstraintVisitor.ContainType.contains, true, false);
    }

    public static Constraint containsIgnoreCase(StringField field, String value) {
        return new ContainsConstraint(field, value, ConstraintVisitor.ContainType.contains, true, true);
    }

    public static Constraint notContains(StringField field, String value) {
        return new ContainsConstraint(field, value, ConstraintVisitor.ContainType.contains, false, false);
    }

    public static Constraint notContainsIgnoreCase(StringField field, String value) {
        return new ContainsConstraint(field, value, ConstraintVisitor.ContainType.contains, false, true);
    }

    public static Constraint startWith(StringField field, String value) {
        return new ContainsConstraint(field, value, ConstraintVisitor.ContainType.startWith, true, false);
    }

    public static Constraint startWithIgnoreCase(StringField field, String value) {
        return new ContainsConstraint(field, value, ConstraintVisitor.ContainType.startWith, true, true);
    }

    public static Constraint startWith(StringArrayField field, String[] value) {
        return new ContainsConstraint(field, String.join(",", value), ConstraintVisitor.ContainType.startWith, true, false);
    }

    public static Constraint notStartWith(StringField field, String value) {
        return new ContainsConstraint(field, value, ConstraintVisitor.ContainType.startWith, false, false);
    }

    public static Constraint notStartWithIgnoreCase(StringField field, String value) {
        return new ContainsConstraint(field, value, ConstraintVisitor.ContainType.startWith, false, true);
    }

    public static Constraint endWith(StringField field, String value) {
        return new ContainsConstraint(field, value, ConstraintVisitor.ContainType.endWith, true, false);
    }

    public static Constraint endWithIgnoreCase(StringField field, String value) {
        return new ContainsConstraint(field, value, ConstraintVisitor.ContainType.endWith, true, true);
    }

    public static Constraint endWith(StringArrayField field, String[] value) {
        return new ContainsConstraint(field, String.join(",", value), ConstraintVisitor.ContainType.endWith, true, false);
    }

    public static Constraint notEndWith(StringField field, String value) {
        return new ContainsConstraint(field, value, ConstraintVisitor.ContainType.endWith, false, false);
    }

    public static Constraint notEndWithIgnoreCase(StringField field, String value) {
        return new ContainsConstraint(field, value, ConstraintVisitor.ContainType.endWith, false, true);
    }

    public static Constraint regularExpressionCaseSensitive(StringField field, String value) {
        return new RegularExpressionConstraint(field, value, true, false);
    }

    public static Constraint regularExpressionCaseInsensitive(StringField field, String value) {
        return new RegularExpressionConstraint(field, value, false, false);
    }

    public static Constraint notRegularExpressionCaseSensitive(StringField field, String value) {
        return new RegularExpressionConstraint(field, value, true, true);
    }

    public static Constraint notRegularExpressionCaseInsensitive(StringField field, String value) {
        return new RegularExpressionConstraint(field, value, false, true);
    }

    public static Constraint isNull(Field field) {
        return new NullOrNotConstraint(field, true);
    }

    public static Constraint isNotNull(Field field) {
        return new NullOrNotConstraint(field, false);
    }

    // ------------------------------------------------------------------------------------------
    // Columns of a named table occurrence, for a query that joins — and the only way to say which
    // side of a self join a column belongs to. A bare Field keeps working and resolves to the
    // query's single occurrence of its type.
    // ------------------------------------------------------------------------------------------

    public static Constraint equal(ColumnRef left, ColumnRef right) {
        return new EqualConstraint(new FieldOperand(left), new FieldOperand(right));
    }

    public static Constraint notEqual(ColumnRef left, ColumnRef right) {
        return new NotEqualConstraint(new FieldOperand(left), new FieldOperand(right));
    }

    public static Constraint equal(ColumnRef column, Object value) {
        return new EqualConstraint(new FieldOperand(column), new ValueOperand(column.field(), value));
    }

    public static Constraint equal(ColumnRef column, Accessor accessor) {
        return new EqualConstraint(new FieldOperand(column), new AccessorOperand(column.field(), accessor));
    }

    public static Constraint notEqual(ColumnRef column, Object value) {
        return new NotEqualConstraint(new FieldOperand(column), new ValueOperand(column.field(), value));
    }

    public static Constraint greaterOrEqual(ColumnRef column, Object value) {
        return new BiggerThanConstraint(new FieldOperand(column), new ValueOperand(column.field(), value));
    }

    public static Constraint lessOrEqual(ColumnRef column, Object value) {
        return new LessThanConstraint(new FieldOperand(column), new ValueOperand(column.field(), value));
    }

    public static Constraint greaterThan(ColumnRef column, Object value) {
        return new StrictlyBiggerThanConstraint(new FieldOperand(column), new ValueOperand(column.field(), value));
    }

    public static Constraint lessThan(ColumnRef column, Object value) {
        return new StrictlyLesserThanConstraint(new FieldOperand(column), new ValueOperand(column.field(), value));
    }

    public static Constraint isNull(ColumnRef column) {
        return new NullOrNotConstraint(column.field(), column.table(), true);
    }

    public static Constraint isNotNull(ColumnRef column) {
        return new NullOrNotConstraint(column.field(), column.table(), false);
    }

    public static Constraint in(ColumnRef column, Set<?> infos) {
        return new InConstraint(column.field(), column.table(), infos);
    }

    public static Constraint notIn(ColumnRef column, Set<?> infos) {
        return new NotInConstraint(column.field(), column.table(), infos);
    }

    public static Constraint contains(ColumnRef column, String value) {
        return new ContainsConstraint(column.field(), column.table(), value,
                ConstraintVisitor.ContainType.contains, true, false);
    }

    public static Constraint startWith(ColumnRef column, String value) {
        return new ContainsConstraint(column.field(), column.table(), value,
                ConstraintVisitor.ContainType.startWith, true, false);
    }

    public static Constraint endWith(ColumnRef column, String value) {
        return new ContainsConstraint(column.field(), column.table(), value,
                ConstraintVisitor.ContainType.endWith, true, false);
    }

    // ------------------------------------------------------------------------------------------
    // Negation and range
    // ------------------------------------------------------------------------------------------

    /**
     * Negates a whole subtree, which the per-operator negations (notEqual, notIn, notContains) could
     * not do: an and/or had to be pushed through De Morgan by hand.
     */
    public static Constraint not(Constraint constraint) {
        return new NotConstraint(constraint);
    }

    /**
     * {@code column BETWEEN min AND max}, both bounds included.
     */
    public static Constraint betweenUnchecked(Field field, Object min, Object max) {
        return new BetweenConstraint(field, null, new ValueOperand(field, min), new ValueOperand(field, max));
    }

    public static Constraint between(IntegerField field, Integer min, Integer max) {
        return betweenUnchecked(field, min, max);
    }

    public static Constraint between(LongField field, Long min, Long max) {
        return betweenUnchecked(field, min, max);
    }

    public static Constraint between(DoubleField field, Double min, Double max) {
        return betweenUnchecked(field, min, max);
    }

    public static Constraint between(StringField field, String min, String max) {
        return betweenUnchecked(field, min, max);
    }

    public static Constraint between(DateField field, LocalDate min, LocalDate max) {
        return betweenUnchecked(field, min, max);
    }

    public static Constraint between(DateTimeField field, ZonedDateTime min, ZonedDateTime max) {
        return betweenUnchecked(field, min, max);
    }

    public static Constraint between(ColumnRef column, Object min, Object max) {
        return new BetweenConstraint(column.field(), column.table(),
                new ValueOperand(column.field(), min), new ValueOperand(column.field(), max));
    }

    // ------------------------------------------------------------------------------------------
    // Subqueries. The table comes from the builder -- table(type) -- which is what gives it an
    // alias distinct from the enclosing query's, so the condition can correlate the two.
    // ------------------------------------------------------------------------------------------

    /**
     * {@code EXISTS (SELECT 1 FROM table alias WHERE where)}. The where normally compares a column of
     * this table with a column of the enclosing query.
     */
    public static Constraint exists(TableRef table, Constraint where) {
        return new ExistsConstraint(new SubQuery(table, null, where), false);
    }

    public static Constraint notExists(TableRef table, Constraint where) {
        return new ExistsConstraint(new SubQuery(table, null, where), true);
    }

    /**
     * {@code column IN (SELECT selected FROM ... WHERE where)} — the form of in whose values are not
     * known when the query is built.
     */
    public static Constraint in(Field field, ColumnRef selected, Constraint where) {
        return new InSubQueryConstraint(field, null,
                new SubQuery(selected.table(), selected.field(), where), false);
    }

    public static Constraint in(ColumnRef column, ColumnRef selected, Constraint where) {
        return new InSubQueryConstraint(column.field(), column.table(),
                new SubQuery(selected.table(), selected.field(), where), false);
    }

    public static Constraint notIn(Field field, ColumnRef selected, Constraint where) {
        return new InSubQueryConstraint(field, null,
                new SubQuery(selected.table(), selected.field(), where), true);
    }

    public static Constraint notIn(ColumnRef column, ColumnRef selected, Constraint where) {
        return new InSubQueryConstraint(column.field(), column.table(),
                new SubQuery(selected.table(), selected.field(), where), true);
    }

    private static class ConstraintsFunctor implements FieldValues.Functor {
        private Constraint constraint = null;
        private final FieldValues key;

        public ConstraintsFunctor(FieldValues key) {
            this.key = key;
        }

        public void process(final Field field, Object value) throws Exception {
            constraint = Constraints.and(constraint, Constraints.equal(field, new Accessor() {
                public Object getObjectValue() {
                    return key.getValue(field);
                }
            }));
        }

        public Constraint getConstraint() {
            return constraint;
        }
    }

    private static class KeyElementAccessor implements Accessor {
        private final KeyConstraint keyAccessor;
        private final Field field;

        public KeyElementAccessor(KeyConstraint keyAccessor, Field field) {
            this.keyAccessor = keyAccessor;
            this.field = field;
        }

        public Object getObjectValue() {
            return keyAccessor.getValue(field);
        }
    }
}
