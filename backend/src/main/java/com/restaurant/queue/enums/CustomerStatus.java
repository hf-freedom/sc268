package com.restaurant.queue.enums;

public enum CustomerStatus {
    WAITING("等待中"),
    CALLED("已叫号"),
    SEATED("已入座"),
    SKIPPED("过号"),
    DELAYED("延迟队列"),
    CANCELLED("已取消"),
    FINISHED("已完成");

    private final String desc;

    CustomerStatus(String desc) {
        this.desc = desc;
    }

    public String getDesc() {
        return desc;
    }
}
