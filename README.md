# hibernate-models `MapValueSwitch` IndexOutOfBoundsException repro

Minimal reproduction of an `IndexOutOfBoundsException` thrown by `hibernate-models`
when Hibernate 7 binds a persistent property whose declared type is a **`Map`
subtype that reaches `Map<K,V>` through a generic intermediate carrying fewer than
two type parameters**.

## Run

```bash
./gradlew run
```

Expected (buggy) output:

```
Exception in thread "main" java.lang.IndexOutOfBoundsException: Index 1 out of bounds for length 1
	at org.hibernate.models.internal.MapValueSwitch.caseParameterizedType(MapValueSwitch.java:71)
	at org.hibernate.models.internal.MapValueSwitch.extractMapValueType(MapValueSwitch.java:34)
	at org.hibernate.models.spi.MemberDetails.getElementType(MemberDetails.java:95)
	at org.hibernate.boot.model.internal.PropertyInferredData.getTargetEmbeddableAnnotation(PropertyInferredData.java:133)
	at org.hibernate.boot.model.internal.PropertyBinder.propertyBinder(PropertyBinder.java:856)
	...
	at org.hibernate.boot.MetadataSources.buildMetadata(MetadataSources.java:241)
	at repro.Main.main(Main.java:23)
```

The build fails during **metadata building** (`MetadataSources.buildMetadata()`),
before any database access.

## Versions

- `org.hibernate.orm:hibernate-core:7.4.4.Final` -> transitively `org.hibernate.models:hibernate-models:1.1.1`
- The unconditional index-1 read is also present in the latest standalone
  `hibernate-models:1.2.0`, so the bug is **not** fixed there.
- JDK 21.

## What triggers it

The mapped field's type hierarchy is:

```
class JsonPayload         extends GenericStringMap<Object>
abstract class GenericStringMap<V> extends AbstractMap<String, V>   // IS-A Map<String,V>, but ONE type parameter
```

`ReproEntity`:

```java
@Entity
public class ReproEntity {
    @Id public Long id;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    public JsonPayload payload;
}
```

When Hibernate infers the property type, `MemberDetails.getElementType()` routes
the type through `MapValueSwitch` because the field IS-A `Map`. `MapValueSwitch.
caseParameterizedType` then reads **type-argument index 1** (the map value type)
unconditionally:

```java
// hibernate-models MapValueSwitch.caseParameterizedType (paraphrased)
return parameterizedType.getArguments().get(1);
```

But the parameterized type seen for the property is `GenericStringMap<V>`, which
has **one** argument (index 0), not `Map<String, V>` with two. → `get(1)` →
`IndexOutOfBoundsException: Index 1 out of bounds for length 1`.

A plain `Map<String, X>` field, or a subtype that declares `Map<String, X>`
**directly** (two arguments), works fine.

## Suggested fix

`MapValueSwitch` should resolve the property's `Map<K,V>` supertype (walking up
the type hierarchy) before reading the value-type argument, rather than reading
index 1 of whatever raw parameterized supertype it first encounters. At minimum
it should guard the index / fall back to `Object` when the arguments list has
fewer than two entries.

## Files

- `src/main/java/repro/GenericStringMap.java` — the 1-type-parameter `Map` intermediate
- `src/main/java/repro/JsonPayload.java` — concrete field type
- `src/main/java/repro/ReproEntity.java` — the entity with the offending property
- `src/main/java/repro/Main.java` — builds the metadata, triggering the crash
