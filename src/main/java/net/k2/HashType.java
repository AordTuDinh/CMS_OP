package net.k2;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;

public enum HashType {

    MD5(1), SHA1(2);

    private final int value;

    HashType(int value) {
        this.value = value;
    }

    public int getValue() {
        return value;
    }

    // Lookup table
    private static final Map<Integer, HashType> lookup = new HashMap<>();

    // Populate the lookup table on loading time
    static {
        for (HashType s : EnumSet.allOf(HashType.class))
            lookup.put(s.getValue(), s);
    }

    // This method can be used for reverse lookup purpose
    public static HashType get(int value) {
        return lookup.get(value);
    }

}
