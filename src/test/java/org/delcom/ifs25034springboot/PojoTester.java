package org.delcom.ifs25034springboot;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Memanggil semua getter/setter (POJO) atau konstruktor+akses (record) lewat refleksi agar tercover. */
public final class PojoTester {
    private PojoTester() {
    }

    public static Object sample(Class<?> type) {
        if (type == String.class) {
            return "x";
        }
        if (type == int.class || type == Integer.class) {
            return 1;
        }
        if (type == long.class || type == Long.class) {
            return 1L;
        }
        if (type == boolean.class || type == Boolean.class) {
            return true;
        }
        if (type == LocalDateTime.class) {
            return TestData.NOW;
        }
        if (type == List.class) {
            return new ArrayList<>();
        }
        if (type.isEnum()) {
            return type.getEnumConstants()[0];
        }
        throw new IllegalArgumentException("Tipe belum didukung: " + type);
    }

    public static void exercisePojo(Object o) throws Exception {
        for (Method m : o.getClass().getDeclaredMethods()) {
            if (!m.isBridge() && m.getName().startsWith("set") && m.getParameterCount() == 1 && Modifier.isPublic(m.getModifiers())) {
                m.invoke(o, sample(m.getParameterTypes()[0]));
            }
        }
        for (Method m : o.getClass().getDeclaredMethods()) {
            if (!m.isBridge() && (m.getName().startsWith("get") || m.getName().startsWith("is")) && m.getParameterCount() == 0
                    && Modifier.isPublic(m.getModifiers())) {
                m.invoke(o);
            }
        }
    }

    public static Object exerciseRecord(Class<?> type) throws Exception {
        RecordComponent[] comps = type.getRecordComponents();
        Class<?>[] types = new Class<?>[comps.length];
        Object[] args = new Object[comps.length];
        for (int i = 0; i < comps.length; i++) {
            types[i] = comps[i].getType();
            args[i] = sample(types[i]);
        }
        Constructor<?> c = type.getDeclaredConstructor(types);
        Object instance = c.newInstance(args);
        for (RecordComponent rc : comps) {
            rc.getAccessor().invoke(instance);
        }
        instance.equals(instance);
        instance.hashCode();
        instance.toString();
        return instance;
    }
}
