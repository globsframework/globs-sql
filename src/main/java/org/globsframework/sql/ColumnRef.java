package org.globsframework.sql;

import org.globsframework.core.metamodel.fields.Field;

/**
 * A column of one occurrence of a table: what a bare {@link Field} cannot express once the same type
 * appears twice in a query.
 * <p>
 * Made by {@link TableRef#column(Field)}, which checks that the field belongs to the ref's type; the
 * canonical constructor does not check it. Accepted by the {@code ColumnRef} overloads of
 * {@code Constraints} — {@code equal(left, right)} for a join condition, {@code equal(column, value)} and the
 * other comparisons, {@code in}, {@code isNull}, {@code between}, {@code contains}... — and by
 * {@code SelectBuilder}'s {@code select}, {@code retrieveUnTyped}, {@code orderAsc}, {@code orderDesc} and
 * {@code groupBy}.
 * <p>
 * The Globs a query builds carry only the root type, so a column of a joined table is read through an
 * accessor, not from the Glob:
 * <pre>{@code
 * Accessor city = qb.retrieveUnTyped(customer.column(Customer.CITY));
 * ...
 * while (stream.next()) { String c = (String) city.getObjectValue(); }
 * }</pre>
 *
 * @param table the occurrence of the table
 * @param field a field of {@code table.getType()}
 */
public record ColumnRef(TableRef table, Field field) {
}
