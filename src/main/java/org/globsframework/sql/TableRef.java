package org.globsframework.sql;

import org.globsframework.core.metamodel.GlobType;
import org.globsframework.core.metamodel.fields.Field;

import java.util.Objects;

/**
 * One occurrence of a table in a query.
 * <p>
 * A {@code GlobType} says which table; a TableRef says <em>which appearance of it</em>, which is what
 * an alias is for. Two refs on the same type are two aliases, so a type can be joined to itself.
 * <p>
 * Obtained from the builder — {@code rootTable()} for the type the query was opened on,
 * {@code table(type)} for each further occurrence — and turned into a column with
 * {@link #column(Field)}. A ref belongs to the builder that made it: its alias ({@code t0}, {@code t1}…)
 * means nothing in another query.
 * <pre>{@code
 * SelectBuilder qb = db.getQueryBuilder(Purchase.TYPE);
 * TableRef purchase = qb.rootTable();
 * TableRef customer = qb.table(Customer.TYPE);
 * qb.innerJoin(customer, Constraints.equal(purchase.column(Purchase.CUSTOMER_ID), customer.column(Customer.ID)));
 * Accessor name = qb.retrieveUnTyped(customer.column(Customer.NAME));
 * }</pre>
 * A ref is used three ways: joined ({@code innerJoin} / {@code leftJoin}), as the table of a subquery
 * ({@code Constraints.exists}, {@code Constraints.in(field, ref.column(...), where)}, not joined), or only
 * to name the columns of the root table in a self join. Once a query has a join, a bare {@code Field} still
 * works for a type that appears exactly once; a type that appears twice must be reached through its refs.
 */
public final class TableRef {
    private final GlobType type;
    private final String alias;

    /**
     * Built by {@code SelectBuilder.rootTable()} / {@code table(type)}, which choose a unique alias; calling
     * it directly is for code that renders or inspects constraints outside a builder.
     */
    public TableRef(GlobType type, String alias) {
        this.type = Objects.requireNonNull(type, "type");
        this.alias = Objects.requireNonNull(alias, "alias");
    }

    /**
     * The table, as its type.
     */
    public GlobType getType() {
        return type;
    }

    /**
     * The alias this occurrence is written with in the SQL ({@code t0} for the root, then {@code t1}...).
     */
    public String getAlias() {
        return alias;
    }

    /**
     * A column of this occurrence, to use in {@code Constraints} (join conditions, where), in
     * {@code select} / {@code retrieveUnTyped}, {@code orderAsc} / {@code orderDesc} and {@code groupBy}.
     *
     * @param field a field of this ref's type
     * @throws IllegalArgumentException if {@code field} belongs to another type
     */
    public ColumnRef column(Field field) {
        if (field.getGlobType() != type) {
            throw new IllegalArgumentException(field.getFullName() + " does not belong to " + type.getName());
        }
        return new ColumnRef(this, field);
    }

    public String toString() {
        return type.getName() + " as " + alias;
    }
}
