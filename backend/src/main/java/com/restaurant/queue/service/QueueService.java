package com.restaurant.queue.service;

import com.restaurant.queue.enums.CustomerStatus;
import com.restaurant.queue.enums.TableType;
import com.restaurant.queue.model.Customer;
import com.restaurant.queue.model.Table;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Service
public class QueueService {
    private final Map<String, Customer> customers = new ConcurrentHashMap<>();
    private final Map<String, Table> tables = new ConcurrentHashMap<>();
    private final Map<TableType, AtomicInteger> queueCounters = new ConcurrentHashMap<>();
    private final Map<String, LocalDateTime> phoneLastQueueTime = new ConcurrentHashMap<>();
    private boolean isPeakHour = false;

    @PostConstruct
    public void init() {
        for (TableType type : TableType.values()) {
            queueCounters.put(type, new AtomicInteger(0));
        }
        initTables();
    }

    private void initTables() {
        int tableId = 1;
        for (int i = 0; i < 5; i++) {
            createTable("A" + (i + 1), TableType.SMALL);
        }
        for (int i = 0; i < 5; i++) {
            createTable("B" + (i + 1), TableType.MEDIUM);
        }
        for (int i = 0; i < 3; i++) {
            createTable("C" + (i + 1), TableType.LARGE);
        }
        for (int i = 0; i < 2; i++) {
            createTable("D" + (i + 1), TableType.EXTRA_LARGE);
        }
    }

    private void createTable(String name, TableType type) {
        Table table = new Table();
        table.setId(UUID.randomUUID().toString());
        table.setName(name);
        table.setTableType(type);
        table.setCapacity(type.getCapacity());
        table.setAvailable(true);
        table.setEstimatedDiningMinutes(60);
        tables.put(table.getId(), table);
    }

    public Customer takeNumber(String name, String phone, int peopleCount, boolean isReservation) {
        if (isPeakHour && phoneLastQueueTime.containsKey(phone)) {
            LocalDateTime lastTime = phoneLastQueueTime.get(phone);
            if (ChronoUnit.MINUTES.between(lastTime, LocalDateTime.now()) < 30) {
                throw new RuntimeException("高峰期同一手机号30分钟内不能重复取号");
            }
        }

        TableType tableType = TableType.getByCapacity(peopleCount);
        String queueNumber = generateQueueNumber(tableType);

        Customer customer = new Customer();
        customer.setId(UUID.randomUUID().toString());
        customer.setQueueNumber(queueNumber);
        customer.setName(name);
        customer.setPhone(phone);
        customer.setPeopleCount(peopleCount);
        customer.setTableType(tableType);
        customer.setStatus(CustomerStatus.WAITING);
        customer.setReservation(isReservation);
        customer.setPriority(isReservation ? 10 : 0);
        customer.setCreateTime(LocalDateTime.now());
        customer.setCalledCount(0);

        customers.put(customer.getId(), customer);
        phoneLastQueueTime.put(phone, LocalDateTime.now());
        return customer;
    }

    private String generateQueueNumber(TableType tableType) {
        int count = queueCounters.get(tableType).incrementAndGet();
        return tableType.name().charAt(0) + String.format("%03d", count);
    }

    public List<Customer> getWaitingQueue(TableType tableType) {
        return customers.values().stream()
                .filter(c -> c.getTableType() == tableType && 
                        (c.getStatus() == CustomerStatus.WAITING || c.getStatus() == CustomerStatus.CALLED))
                .sorted((a, b) -> {
                    if (a.getStatus() != b.getStatus()) {
                        return a.getStatus() == CustomerStatus.CALLED ? -1 : 1;
                    }
                    if (a.getPriority() != b.getPriority()) {
                        return b.getPriority() - a.getPriority();
                    }
                    return a.getCreateTime().compareTo(b.getCreateTime());
                })
                .collect(Collectors.toList());
    }

    public List<Customer> getDelayedQueue() {
        return customers.values().stream()
                .filter(c -> c.getStatus() == CustomerStatus.DELAYED)
                .collect(Collectors.toList());
    }

    public Customer callNextCustomer(TableType tableType) {
        List<Customer> queue = getWaitingQueue(tableType);
        List<Customer> waitingOnly = queue.stream()
                .filter(c -> c.getStatus() == CustomerStatus.WAITING)
                .collect(Collectors.toList());
        
        if (waitingOnly.isEmpty()) {
            return tryMergeTables(tableType);
        }

        int reservationCount = 0;
        int totalCount = waitingOnly.size();
        for (Customer c : waitingOnly) {
            if (c.isReservation()) reservationCount++;
        }

        if (reservationCount > totalCount * 0.5 && !waitingOnly.get(0).isReservation()) {
            for (Customer c : waitingOnly) {
                if (c.isReservation()) {
                    return callCustomer(c);
                }
            }
        }

        return callCustomer(waitingOnly.get(0));
    }

    private Customer callCustomer(Customer customer) {
        customer.setStatus(CustomerStatus.CALLED);
        customer.setCalledTime(LocalDateTime.now());
        customer.setCalledCount(customer.getCalledCount() + 1);
        return customer;
    }

    private Customer tryMergeTables(TableType tableType) {
        if (tableType == TableType.SMALL) return null;

        List<Table> availableTables = tables.values().stream()
                .filter(Table::isAvailable)
                .sorted(Comparator.comparingInt(Table::getCapacity))
                .collect(Collectors.toList());

        int requiredCapacity = tableType.getCapacity();
        int currentCapacity = 0;
        List<Table> toMerge = new ArrayList<>();

        for (Table table : availableTables) {
            currentCapacity += table.getCapacity();
            toMerge.add(table);
            if (currentCapacity >= requiredCapacity) {
                break;
            }
        }

        if (currentCapacity >= requiredCapacity && toMerge.size() >= 2) {
            TableType nextType = TableType.values()[Math.min(tableType.ordinal() + 1, TableType.values().length - 1)];
            List<Customer> nextQueue = getWaitingQueue(nextType);
            if (!nextQueue.isEmpty()) {
                return callCustomer(nextQueue.get(0));
            }
        }
        return null;
    }

    public void customerSeated(String customerId, String tableId) {
        Customer customer = customers.get(customerId);
        Table table = tables.get(tableId);
        if (customer == null || table == null) {
            throw new RuntimeException("顾客或桌台不存在");
        }

        customer.setStatus(CustomerStatus.SEATED);
        customer.setSeatedTime(LocalDateTime.now());
        customer.setAssignedTableId(tableId);

        table.setAvailable(false);
        table.setCurrentCustomerId(customerId);
        table.setSeatedTime(LocalDateTime.now());
        table.setOvertimeWarning(false);
    }

    public void customerSkipped(String customerId) {
        Customer customer = customers.get(customerId);
        if (customer == null) return;

        customer.setStatus(CustomerStatus.DELAYED);
        customer.setDelayedTime(LocalDateTime.now());
        
        List<Customer> waitingQueue = getWaitingQueue(customer.getTableType());
        int position = 1;
        for (Customer c : waitingQueue) {
            if (c.getId().equals(customerId)) {
                break;
            }
            if (c.getStatus() == CustomerStatus.WAITING) {
                position++;
            }
        }
        customer.setOriginalPosition(position);
    }

    public void restoreFromDelay(String customerId) {
        Customer customer = customers.get(customerId);
        if (customer == null || customer.getStatus() != CustomerStatus.DELAYED) return;

        customer.setStatus(CustomerStatus.WAITING);
        customer.setPriority(-10);
    }

    public int getMinDelayMinutes() {
        return 5;
    }

    public void finishDining(String tableId) {
        Table table = tables.get(tableId);
        if (table == null) return;

        Customer customer = customers.get(table.getCurrentCustomerId());
        if (customer != null) {
            customer.setStatus(CustomerStatus.FINISHED);
            customer.setFinishedTime(LocalDateTime.now());
        }

        table.setAvailable(true);
        table.setCurrentCustomerId(null);
        table.setSeatedTime(null);
        table.setOvertimeWarning(false);

        autoMatchCustomer(table.getTableType());
    }

    private void autoMatchCustomer(TableType tableType) {
        Customer customer = callNextCustomer(tableType);
    }

    public List<Table> getAllTables() {
        return new ArrayList<>(tables.values());
    }

    public List<Customer> getAllCustomers() {
        return new ArrayList<>(customers.values());
    }

    public void updateTableStatuses() {
        LocalDateTime now = LocalDateTime.now();
        for (Table table : tables.values()) {
            if (!table.isAvailable() && table.getSeatedTime() != null) {
                long minutes = ChronoUnit.MINUTES.between(table.getSeatedTime(), now);
                if (minutes > table.getEstimatedDiningMinutes()) {
                    table.setOvertimeWarning(true);
                }
            }
        }
    }

    public int getEstimatedWaitTime(TableType tableType) {
        long availableCount = tables.values().stream()
                .filter(t -> t.isAvailable() && t.getTableType() == tableType)
                .count();
        int waitingCount = getWaitingQueue(tableType).size();

        if (availableCount >= waitingCount) return 0;
        return (int) Math.ceil((waitingCount - availableCount) * 15.0 / availableCount);
    }

    public void setPeakHour(boolean peakHour) {
        isPeakHour = peakHour;
    }

    public boolean isPeakHour() {
        return isPeakHour;
    }

    public Table mergeTables(List<String> tableIds) {
        if (tableIds == null || tableIds.size() < 2) {
            throw new RuntimeException("至少需要选择2张桌台进行合并");
        }

        List<Table> tablesToMerge = tableIds.stream()
                .map(tables::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        if (tablesToMerge.size() != tableIds.size()) {
            throw new RuntimeException("部分桌台不存在");
        }

        for (Table table : tablesToMerge) {
            if (!table.isAvailable()) {
                throw new RuntimeException("桌台 " + table.getName() + " 正在使用中，无法合并");
            }
            if (table.isMerged()) {
                throw new RuntimeException("桌台 " + table.getName() + " 已被合并，无法再次合并");
            }
        }

        Table mainTable = tablesToMerge.get(0);
        int totalCapacity = tablesToMerge.stream()
                .mapToInt(Table::getCapacity)
                .sum();

        List<String> mergedIds = tablesToMerge.stream()
                .map(Table::getId)
                .collect(Collectors.toList());

        for (Table table : tablesToMerge) {
            table.setMerged(true);
            table.setAvailable(false);
            table.setMergedTableIds(mergedIds);
        }

        Table mergedTable = new Table();
        mergedTable.setId(UUID.randomUUID().toString());
        mergedTable.setName("合并桌-" + tablesToMerge.stream().map(Table::getName).collect(Collectors.joining("+")));
        mergedTable.setTableType(TableType.getByCapacity(totalCapacity));
        mergedTable.setCapacity(totalCapacity);
        mergedTable.setAvailable(true);
        mergedTable.setMerged(true);
        mergedTable.setMergedTableIds(mergedIds);
        mergedTable.setEstimatedDiningMinutes(60);

        tables.put(mergedTable.getId(), mergedTable);
        return mergedTable;
    }

    public void splitTable(String tableId) {
        Table table = tables.get(tableId);
        if (table == null) {
            throw new RuntimeException("桌台不存在");
        }

        if (!table.isMerged() || table.getMergedTableIds() == null || table.getMergedTableIds().isEmpty()) {
            throw new RuntimeException("该桌台不是合并桌台，无法拆分");
        }

        if (!table.isAvailable()) {
            throw new RuntimeException("桌台正在使用中，无法拆分");
        }

        for (String originalTableId : table.getMergedTableIds()) {
            Table originalTable = tables.get(originalTableId);
            if (originalTable != null) {
                originalTable.setMerged(false);
                originalTable.setAvailable(true);
                originalTable.setMergedTableIds(null);
            }
        }

        tables.remove(tableId);
    }

    public List<Table> getAvailableTablesForMerge() {
        return tables.values().stream()
                .filter(t -> t.isAvailable() && !t.isMerged())
                .collect(Collectors.toList());
    }

    public List<Table> getMergedTables() {
        return tables.values().stream()
                .filter(t -> t.isMerged() && t.getMergedTableIds() != null && t.getMergedTableIds().size() > 0)
                .filter(t -> t.getMergedTableIds().get(0).equals(t.getId()) || 
                        !tables.containsKey(t.getMergedTableIds().get(0)))
                .collect(Collectors.toList());
    }
}
