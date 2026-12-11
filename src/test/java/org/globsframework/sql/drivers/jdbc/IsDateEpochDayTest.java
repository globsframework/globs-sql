package org.globsframework.sql.drivers.jdbc;

import org.globsframework.core.metamodel.GlobType;
import org.globsframework.core.metamodel.GlobTypeBuilder;
import org.globsframework.core.metamodel.GlobTypeBuilderFactory;
import org.globsframework.core.metamodel.annotations.IsDate;
import org.globsframework.core.metamodel.annotations.KeyField;
import org.globsframework.core.metamodel.fields.IntegerField;
import org.globsframework.core.metamodel.fields.LongField;
import org.globsframework.core.model.Glob;
import org.globsframework.sql.constraints.Constraints;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Before;
import org.junit.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.TimeZone;

import static org.junit.Assert.assertEquals;

/**
 * An IsDate integer or long field holds a day count since 1970-01-01, stored in a DATE column.
 * The long one could not be written at all (its value was cast to Integer), and both were written
 * at UTC midnight while read back from the local date — a day early in a zone west of UTC.
 */
public class IsDateEpochDayTest extends DbServicesTestCase {
    static final GlobType TYPE;
    static final IntegerField ID;
    static final IntegerField DAY_INT;
    static final LongField DAY_LONG;

    static {
        GlobTypeBuilder builder = GlobTypeBuilderFactory.create("isDateRow");
        ID = builder.declareIntegerField("id", KeyField.ZERO);
        DAY_INT = builder.declareIntegerField("dayInt", IsDate.UNIQUE);
        DAY_LONG = builder.declareLongField("dayLong", IsDate.UNIQUE);
        TYPE = builder.build();
    }

    private static TimeZone previous;

    // before DbServicesTestCase opens the connection: the session takes the JVM zone at that point
    @BeforeClass
    public static void westOfUtc() {
        previous = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"));
    }

    @AfterClass
    public static void restoreZone() {
        TimeZone.setDefault(previous);
    }

    @Before
    public void createTable() {
        sqlConnection.createTable(TYPE);
        sqlConnection.getDeleteRequest(TYPE).execute();
        sqlConnection.commit();
    }

    @Test
    public void epochDaysRoundTripAndFilter() {
        long day = LocalDate.of(2026, 12, 9).toEpochDay();
        sqlConnection.populate(List.of(
                TYPE.instantiate().set(ID, 1).set(DAY_INT, (int) day).set(DAY_LONG, day),
                TYPE.instantiate().set(ID, 2).set(DAY_INT, (int) day + 1).set(DAY_LONG, day + 1)));
        sqlConnection.commit();

        Glob row = sqlConnection.getQueryBuilder(TYPE, Constraints.equal(DAY_LONG, day))
                .selectAll().getQuery().executeUnique();

        assertEquals(1, row.get(ID).intValue());
        assertEquals(Long.valueOf(day), row.get(DAY_LONG));
        assertEquals(Integer.valueOf((int) day), row.get(DAY_INT));
        assertEquals(1, sqlConnection.getQueryBuilder(TYPE, Constraints.lessThan(DAY_INT, (int) day + 1))
                .selectAll().getQuery().executeAsGlobs().size());
    }
}
