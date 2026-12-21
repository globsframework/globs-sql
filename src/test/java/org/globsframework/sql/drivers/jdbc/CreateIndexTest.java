package org.globsframework.sql.drivers.jdbc;

import org.globsframework.core.metamodel.GlobType;
import org.globsframework.core.metamodel.GlobTypeBuilder;
import org.globsframework.core.metamodel.GlobTypeBuilderFactory;
import org.globsframework.core.metamodel.annotations.KeyField;
import org.globsframework.core.metamodel.fields.IntegerField;
import org.globsframework.core.metamodel.fields.StringField;
import org.globsframework.sql.annotations.DbIndex;
import org.globsframework.sql.index.Index;
import org.globsframework.sql.index.MultiFieldUniqueIndex;
import org.globsframework.sql.index.NotUniqueIndex;
import org.globsframework.sql.model.DummyObject;
import org.junit.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The indexes a GlobType declares used to be ignored by createTable: they were declared, carried
 * around in the metamodel, and never reached the database.
 */
public class CreateIndexTest extends DbServicesTestCase {

    @Test
    public void createTableCreatesTheDeclaredIndexes() {
        // DummyObject declares a not-unique index on its date field, and setUp created the table
        assertTrue(indexNamesOf(DummyObject.TYPE).toString(),
                hasIndexFor(DummyObject.TYPE, DummyObject.DATE_INDEX));
    }

    @Test
    public void indexesAreNamedAfterTheirTableSoTwoTypesCanShareAName() {
        GlobTypeBuilder builder = GlobTypeBuilderFactory.create("indexedObject");
        IntegerField id = builder.declareIntegerField("id", KeyField.ZERO);
        StringField label = builder.declareStringField("label");
        // the same index name DummyObject already uses
        builder.addAnnotation(DbIndex.notUnique(DummyObject.DATE_INDEX, label));
        GlobType type = builder.build();

        sqlConnection.createTable(type);

        assertTrue(indexNamesOf(type).toString(), hasIndexFor(type, DummyObject.DATE_INDEX));
        assertTrue(hasIndexFor(DummyObject.TYPE, DummyObject.DATE_INDEX));
    }

    @Test
    public void severalIndexesOnOneTypeAreAllCreated() {
        // DbIndex used to have an empty key: a second annotation replaced the first
        GlobTypeBuilder builder = GlobTypeBuilderFactory.create("twiceIndexedObject");
        IntegerField id = builder.declareIntegerField("id", KeyField.ZERO);
        StringField label = builder.declareStringField("label");
        IntegerField rank = builder.declareIntegerField("rank");
        builder.addAnnotation(DbIndex.notUnique("byLabel", label));
        builder.addAnnotation(DbIndex.unique("byLabelAndRank", label, rank));
        GlobType type = builder.build();

        sqlConnection.createTable(type);

        assertTrue(indexNamesOf(type).toString(), hasIndexFor(type, "byLabel"));
        assertTrue(indexNamesOf(type).toString(), hasIndexFor(type, "byLabelAndRank"));
    }

    @Test
    public void indexesAreValuesBuiltFromTheAnnotations() {
        List<Index> indexes = DbIndex.indexes(DummyObject.TYPE);
        assertEquals(1, indexes.size());
        assertTrue(indexes.get(0) instanceof NotUniqueIndex);
        assertEquals(List.of(DummyObject.DATE), indexes.get(0).fields().toList());
        // built again, it is the same map key
        assertEquals(indexes.get(0), DbIndex.findIndex(DummyObject.TYPE, DummyObject.DATE_INDEX));
        assertEquals(indexes.get(0).hashCode(), DbIndex.findIndex(DummyObject.TYPE, DummyObject.DATE_INDEX).hashCode());

        GlobTypeBuilder builder = GlobTypeBuilderFactory.create("multiIndexed");
        IntegerField a = builder.declareIntegerField("a");
        IntegerField b = builder.declareIntegerField("b");
        builder.addAnnotation(DbIndex.unique("ab", a, b));
        Index ab = DbIndex.findIndex(builder.build(), "ab");
        assertTrue(ab instanceof MultiFieldUniqueIndex);
        assertEquals(List.of(a, b), ab.fields().toList());
    }

    @Test
    public void createIndexesIsIdempotent() {
        int before = indexNamesOf(DummyObject.TYPE).size();

        sqlConnection.createIndexes(DummyObject.TYPE);
        sqlConnection.createIndexes(DummyObject.TYPE);

        assertFalse(indexNamesOf(DummyObject.TYPE).isEmpty());
        assertEquals(before, indexNamesOf(DummyObject.TYPE).size());
    }

    @Test
    public void aTypeWithoutIndexesIsLeftAlone() {
        GlobTypeBuilder builder = GlobTypeBuilderFactory.create("unindexedObject");
        builder.declareIntegerField("id", KeyField.ZERO);
        GlobType type = builder.build();

        sqlConnection.createTable(type);
        sqlConnection.createIndexes(type);
    }

    private boolean hasIndexFor(GlobType type, String declaredName) {
        String expected = sqlService.getColumnName(sqlService.getTableName(type, false) + "_" + declaredName, false);
        return indexNamesOf(type).contains(expected);
    }

    private Set<String> indexNamesOf(GlobType type) {
        Set<String> names = new HashSet<>();
        try {
            Connection jdbc = ((JdbcConnection) sqlConnection).getConnection();
            try (ResultSet indexInfo = jdbc.getMetaData().getIndexInfo(jdbc.getCatalog(), null,
                    sqlService.getTableName(type, false), false, true)) {
                while (indexInfo.next()) {
                    String name = indexInfo.getString("INDEX_NAME");
                    if (name != null) {
                        names.add(name);
                    }
                }
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return names;
    }
}
