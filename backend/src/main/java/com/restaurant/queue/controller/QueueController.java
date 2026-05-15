package com.restaurant.queue.controller;

import com.restaurant.queue.dto.Result;
import com.restaurant.queue.enums.TableType;
import com.restaurant.queue.model.Customer;
import com.restaurant.queue.model.Table;
import com.restaurant.queue.service.QueueService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class QueueController {
    @Autowired
    private QueueService queueService;

    @PostMapping("/take-number")
    public Result<Customer> takeNumber(@RequestBody Map<String, Object> request) {
        try {
            String name = (String) request.get("name");
            String phone = (String) request.get("phone");
            int peopleCount = (int) request.get("peopleCount");
            boolean isReservation = request.get("isReservation") != null && (boolean) request.get("isReservation");
            
            Customer customer = queueService.takeNumber(name, phone, peopleCount, isReservation);
            return Result.success(customer);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/queue/{tableType}")
    public Result<List<Customer>> getQueue(@PathVariable TableType tableType) {
        return Result.success(queueService.getWaitingQueue(tableType));
    }

    @GetMapping("/delayed-queue")
    public Result<List<Customer>> getDelayedQueue() {
        return Result.success(queueService.getDelayedQueue());
    }

    @PostMapping("/call-next/{tableType}")
    public Result<Customer> callNextCustomer(@PathVariable TableType tableType) {
        return Result.success(queueService.callNextCustomer(tableType));
    }

    @PostMapping("/seated")
    public Result<Void> customerSeated(@RequestBody Map<String, String> request) {
        try {
            queueService.customerSeated(request.get("customerId"), request.get("tableId"));
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/skipped/{customerId}")
    public Result<Void> customerSkipped(@PathVariable String customerId) {
        queueService.customerSkipped(customerId);
        return Result.success();
    }

    @PostMapping("/restore/{customerId}")
    public Result<Void> restoreFromDelay(@PathVariable String customerId) {
        queueService.restoreFromDelay(customerId);
        return Result.success();
    }

    @PostMapping("/finish/{tableId}")
    public Result<Void> finishDining(@PathVariable String tableId) {
        queueService.finishDining(tableId);
        return Result.success();
    }

    @GetMapping("/tables")
    public Result<List<Table>> getAllTables() {
        return Result.success(queueService.getAllTables());
    }

    @GetMapping("/customers")
    public Result<List<Customer>> getAllCustomers() {
        return Result.success(queueService.getAllCustomers());
    }

    @GetMapping("/wait-time/{tableType}")
    public Result<Integer> getEstimatedWaitTime(@PathVariable TableType tableType) {
        return Result.success(queueService.getEstimatedWaitTime(tableType));
    }

    @GetMapping("/status")
    public Result<Map<String, Object>> getStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("tables", queueService.getAllTables());
        status.put("isPeakHour", queueService.isPeakHour());
        status.put("minDelayMinutes", queueService.getMinDelayMinutes());
        
        Map<String, List<Customer>> queues = new HashMap<>();
        for (TableType type : TableType.values()) {
            queues.put(type.name(), queueService.getWaitingQueue(type));
        }
        status.put("queues", queues);
        status.put("delayedQueue", queueService.getDelayedQueue());
        
        return Result.success(status);
    }

    @PostMapping("/tables/merge")
    public Result<Table> mergeTables(@RequestBody List<String> tableIds) {
        try {
            Table mergedTable = queueService.mergeTables(tableIds);
            return Result.success(mergedTable);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/tables/split/{tableId}")
    public Result<Void> splitTable(@PathVariable String tableId) {
        try {
            queueService.splitTable(tableId);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/tables/available-for-merge")
    public Result<List<Table>> getAvailableTablesForMerge() {
        return Result.success(queueService.getAvailableTablesForMerge());
    }
}
