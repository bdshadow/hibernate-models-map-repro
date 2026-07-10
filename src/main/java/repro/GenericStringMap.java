package repro;

import java.util.AbstractMap;
import java.util.Collections;
import java.util.Set;

/**
 * A Map subtype that reaches Map&lt;K,V&gt; through a generic intermediate carrying
 * only ONE type parameter. This is the shape that trips up hibernate-models:
 * the raw supertype seen for the property is {@code GenericStringMap<V>} (1 type
 * argument), not {@code Map<String, V>} (2 type arguments).
 */
public abstract class GenericStringMap<V> extends AbstractMap<String, V> {
    @Override
    public Set<Entry<String, V>> entrySet() {
        return Collections.emptySet();
    }
}
