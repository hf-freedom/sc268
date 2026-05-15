package com.restaurant.queue.task;

import com.restaurant.queue.service.QueueService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Component
public class ScheduledTasks {
    @Autowired
    private QueueService queueService;

    @Scheduled(fixedRate = 10000)
    public void updateTableStatus() {
        queueService.updateTableStatuses();
    }

    @Scheduled(cron = "0 0 11-13,17-20 * * ?")
    public void setPeakHour() {
        queueService.setPeakHour(true);
    }

    @Scheduled(cron = "0 0 14,21 * * ?")
    public void unsetPeakHour() {
        queueService.setPeakHour(false);
    }
}
