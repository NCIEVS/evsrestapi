package gov.nih.nci.evs.api.service;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Builds model objects with every field set: strings get the field name, numbers a value derived
 * from it, booleans true, collections one element, and nested model objects are filled the same
 * way. Unlike {@code ProxyTester}, collections are not left empty, so copy and serialization checks
 * also cover their contents. A field of a type this class does not handle fails loudly, so new
 * fields cannot be skipped silently.
 */
final class ModelFixtures {

  /** How deep nested model objects (e.g. a concept's children) are filled. */
  private static final int MAX_DEPTH = 2;

  /** Instantiates an empty {@link ModelFixtures}. */
  private ModelFixtures() {
    // n/a
  }

  /**
   * Returns a new instance of the class with every field set.
   *
   * @param <T> the type
   * @param clazz the model class
   * @return the populated instance
   */
  static <T> T populated(final Class<T> clazz) {
    return clazz.cast(populate(clazz, 0));
  }

  private static Object populate(final Class<?> clazz, final int depth) {
    try {
      final Object object = clazz.getDeclaredConstructor().newInstance();
      for (Class<?> c = clazz; c != Object.class; c = c.getSuperclass()) {
        for (final Field field : c.getDeclaredFields()) {
          final int modifiers = field.getModifiers();
          if (Modifier.isStatic(modifiers) || Modifier.isFinal(modifiers) || field.isSynthetic()) {
            continue;
          }
          final Object value = value(field.getGenericType(), field, depth);
          if (value != null) {
            field.setAccessible(true);
            field.set(object, value);
          }
        }
      }
      return object;
    } catch (final ReflectiveOperationException e) {
      throw new IllegalStateException("Unable to populate " + clazz.getName(), e);
    }
  }

  private static Object value(final Type type, final Field field, final int depth) {
    final String name = field.getName();
    if (type instanceof ParameterizedType parameterized) {
      final Type raw = parameterized.getRawType();
      final Type[] args = parameterized.getActualTypeArguments();
      if (raw == List.class || raw == Set.class) {
        final Collection<Object> values = raw == List.class ? new ArrayList<>() : new HashSet<>();
        final Object element = value(args[0], field, depth);
        if (element != null) {
          values.add(element);
        }
        return values;
      }
      if (raw == Map.class) {
        final Map<Object, Object> map = new HashMap<>();
        map.put(value(args[0], field, depth), value(args[1], field, depth));
        return map;
      }
    } else if (type instanceof Class<?> clazz) {
      if (clazz == String.class) {
        return name;
      }
      // Never 0 or 1, so a dropped field or one recounted from a one-element collection shows up
      if (clazz == Integer.class || clazz == int.class) {
        return name.length() + 1;
      }
      if (clazz == Long.class || clazz == long.class) {
        return (long) name.length() + 1;
      }
      if (clazz == Boolean.class || clazz == boolean.class) {
        return true;
      }
      if (clazz.isEnum()) {
        return clazz.getEnumConstants()[0];
      }
      if (clazz.getName().startsWith("gov.nih.nci.evs.api.")) {
        return depth < MAX_DEPTH ? populate(clazz, depth + 1) : null;
      }
    }
    throw new IllegalStateException(
        "Add a value for "
            + field.getDeclaringClass().getSimpleName()
            + "."
            + name
            + " ("
            + type.getTypeName()
            + ") to ModelFixtures");
  }
}
