package com.restaurant.queue.enums;

public enum TableType {
    SMALL(2, "小桌"),
    MEDIUM(4, "中桌"),
    LARGE(6, "大桌"),
    EXTRA_LARGE(10, "特大桌");

    private final int capacity;
    private final String desc;

    TableType(int capacity, String desc) {
        this.capacity = capacity;
        this.desc = desc;
    }

    public int getCapacity() {
        return capacity;
    }

    public String getDesc() {
        return desc;
    }

    public static TableType getByCapacity(int people) {
        if (people <= 2) return SMALL;
        if (people <= 4) return MEDIUM;
        if (people <= 6) return LARGE;
        return EXTRA_LARGE;
    }
}
