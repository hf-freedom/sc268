package com.restaurant.queue.model;

import com.restaurant.queue.enums.CustomerStatus;
import com.restaurant.queue.enums.TableType;

import java.time.LocalDateTime;

public class Customer {
    private String id;
    private String queueNumber;
    private String name;
    private String phone;
    private int peopleCount;
    private TableType tableType;
    private CustomerStatus status;
    private boolean isReservation;
    private int priority;
    private LocalDateTime createTime;
    private LocalDateTime calledTime;
    private LocalDateTime seatedTime;
    private LocalDateTime finishedTime;
    private int calledCount;
    private String assignedTableId;
    private LocalDateTime delayedTime;
    private int originalPosition;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getQueueNumber() { return queueNumber; }
    public void setQueueNumber(String queueNumber) { this.queueNumber = queueNumber; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public int getPeopleCount() { return peopleCount; }
    public void setPeopleCount(int peopleCount) { this.peopleCount = peopleCount; }
    public TableType getTableType() { return tableType; }
    public void setTableType(TableType tableType) { this.tableType = tableType; }
    public CustomerStatus getStatus() { return status; }
    public void setStatus(CustomerStatus status) { this.status = status; }
    public boolean isReservation() { return isReservation; }
    public void setReservation(boolean reservation) { isReservation = reservation; }
    public int getPriority() { return priority; }
    public void setPriority(int priority) { this.priority = priority; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public LocalDateTime getCalledTime() { return calledTime; }
    public void setCalledTime(LocalDateTime calledTime) { this.calledTime = calledTime; }
    public LocalDateTime getSeatedTime() { return seatedTime; }
    public void setSeatedTime(LocalDateTime seatedTime) { this.seatedTime = seatedTime; }
    public LocalDateTime getFinishedTime() { return finishedTime; }
    public void setFinishedTime(LocalDateTime finishedTime) { this.finishedTime = finishedTime; }
    public int getCalledCount() { return calledCount; }
    public void setCalledCount(int calledCount) { this.calledCount = calledCount; }
    public String getAssignedTableId() { return assignedTableId; }
    public void setAssignedTableId(String assignedTableId) { this.assignedTableId = assignedTableId; }
    public LocalDateTime getDelayedTime() { return delayedTime; }
    public void setDelayedTime(LocalDateTime delayedTime) { this.delayedTime = delayedTime; }
    public int getOriginalPosition() { return originalPosition; }
    public void setOriginalPosition(int originalPosition) { this.originalPosition = originalPosition; }
}
