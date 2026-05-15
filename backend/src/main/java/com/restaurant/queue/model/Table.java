package com.restaurant.queue.model;

import com.restaurant.queue.enums.TableType;

import java.time.LocalDateTime;
import java.util.List;

public class Table {
    private String id;
    private String name;
    private TableType tableType;
    private int capacity;
    private boolean available;
    private boolean merged;
    private List<String> mergedTableIds;
    private String currentCustomerId;
    private LocalDateTime seatedTime;
    private int estimatedDiningMinutes;
    private boolean overtimeWarning;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public TableType getTableType() { return tableType; }
    public void setTableType(TableType tableType) { this.tableType = tableType; }
    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
    public boolean isMerged() { return merged; }
    public void setMerged(boolean merged) { this.merged = merged; }
    public List<String> getMergedTableIds() { return mergedTableIds; }
    public void setMergedTableIds(List<String> mergedTableIds) { this.mergedTableIds = mergedTableIds; }
    public String getCurrentCustomerId() { return currentCustomerId; }
    public void setCurrentCustomerId(String currentCustomerId) { this.currentCustomerId = currentCustomerId; }
    public LocalDateTime getSeatedTime() { return seatedTime; }
    public void setSeatedTime(LocalDateTime seatedTime) { this.seatedTime = seatedTime; }
    public int getEstimatedDiningMinutes() { return estimatedDiningMinutes; }
    public void setEstimatedDiningMinutes(int estimatedDiningMinutes) { this.estimatedDiningMinutes = estimatedDiningMinutes; }
    public boolean isOvertimeWarning() { return overtimeWarning; }
    public void setOvertimeWarning(boolean overtimeWarning) { this.overtimeWarning = overtimeWarning; }
}
