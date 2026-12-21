package org.globsframework.sql.annotations;

import org.globsframework.core.metamodel.GlobType;
import org.globsframework.core.metamodel.GlobTypeBuilder;
import org.globsframework.core.metamodel.GlobTypeBuilderFactory;
import org.globsframework.core.metamodel.annotations.KeyField;
import org.globsframework.core.metamodel.fields.BooleanField;
import org.globsframework.core.metamodel.fields.Field;
import org.globsframework.core.metamodel.fields.StringArrayField;
import org.globsframework.core.metamodel.fields.StringField;
import org.globsframework.core.model.Glob;
import org.globsframework.core.model.Key;
import org.globsframework.core.model.KeyBuilder;
import org.globsframework.sql.index.Index;
import org.globsframework.sql.index.impl.DefaultMultiFieldNotUniqueIndex;
import org.globsframework.sql.index.impl.DefaultMultiFieldUniqueIndex;
import org.globsframework.sql.index.impl.DefaultNotUniqueIndex;
import org.globsframework.sql.index.impl.DefaultUniqueIndex;

import java.util.List;
import java.util.stream.Stream;

/**
 * An index of a type, declared as a type annotation:
 * <pre>{@code
 * typeBuilder.addAnnotation(DbIndex.notUnique("byCity", CITY));
 * typeBuilder.addAnnotation(DbIndex.unique("byEmail", EMAIL));
 * }</pre>
 * The name is the key of the annotation, so a type carries as many indexes as it has names, and
 * {@code type.findAnnotation(DbIndex.key("byCity"))} finds one. The fields are kept by name, so the
 * annotation is a plain Glob and survives a JSON or binary round-trip of the type.
 * <p>
 * {@code SqlConnection.createTable} / {@code createIndexes} create these indexes in the database;
 * {@link #indexes(GlobType)} gives them as {@link Index} objects to other consumers (in-memory indexing).
 */
public class DbIndex {
    public static final GlobType TYPE;

    public static final StringField NAME;

    public static final StringArrayField FIELDS;

    /**
     * Unset reads as unique, as it always has; {@link #unique} and {@link #notUnique} always set it.
     */
    public static final BooleanField IS_UNIQUE;

    static {
        GlobTypeBuilder typeBuilder = GlobTypeBuilderFactory.create("DbIndex");
        NAME = typeBuilder.declareStringField("name", KeyField.ZERO);
        FIELDS = typeBuilder.declareStringArrayField("fields");
        IS_UNIQUE = typeBuilder.declareBooleanField("isUnique");
        TYPE = typeBuilder.build();
    }

    public static Key key(String name) {
        return KeyBuilder.newKey(TYPE, name);
    }

    public static Glob unique(String name, Field... fields) {
        return create(name, true, fields);
    }

    public static Glob notUnique(String name, Field... fields) {
        return create(name, false, fields);
    }

    public static Glob create(String name, boolean unique, Field... fields) {
        if (fields.length == 0) {
            throw new IllegalArgumentException("Index " + name + " has no field");
        }
        return TYPE.instantiate()
                .set(NAME, name)
                .set(FIELDS, Stream.of(fields).map(Field::getName).toArray(String[]::new))
                .set(IS_UNIQUE, unique);
    }

    public static boolean isUnique(Glob index) {
        return index.get(IS_UNIQUE, true);
    }

    /**
     * The indexes the type declares, in no particular order.
     */
    public static List<Index> indexes(GlobType globType) {
        return globType.streamAnnotations(TYPE)
                .map(annotation -> createIndex(globType, annotation))
                .toList();
    }

    /**
     * @return the index named {@code name} on that type, or null
     */
    public static Index findIndex(GlobType globType, String name) {
        Glob annotation = globType.findAnnotation(key(name));
        return annotation == null ? null : createIndex(globType, annotation);
    }

    /**
     * The index an annotation describes. Index objects are values (equal when their name and fields are), so
     * building one again gives the same map key.
     */
    public static Index createIndex(GlobType globType, Glob index) {
        String[] names = index.get(FIELDS);
        if (names == null || names.length == 0) {
            throw new IllegalArgumentException("Index " + index.get(NAME) + " of " + globType.getName() + " has no field");
        }
        Field[] fields = Stream.of(names)
                .map(globType::getField)
                .toArray(Field[]::new);
        String name = index.get(NAME);
        if (fields.length == 1) {
            return isUnique(index) ? new DefaultUniqueIndex(name, fields[0]) : new DefaultNotUniqueIndex(name, fields[0]);
        }
        return isUnique(index) ? new DefaultMultiFieldUniqueIndex(name, fields) : new DefaultMultiFieldNotUniqueIndex(name, fields);
    }
}
