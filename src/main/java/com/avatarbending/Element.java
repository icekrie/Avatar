package com.avatarbending;

public enum Element {
    AIR("air", 0xE6E6B8),
    WATER("water", 0x3C8CFF),
    EARTH("earth", 0x8AA83C),
    FIRE("fire", 0xFF6A1A);

    public final String id;
    public final int color;

    Element(String id, int color) {
        this.id = id;
        this.color = color;
    }

    public static Element byIndex(int i) {
        Element[] v = values();
        return i >= 0 && i < v.length ? v[i] : null;
    }

    public static Element byId(String s) {
        for (Element e : values()) if (e.id.equals(s)) return e;
        return null;
    }
}
