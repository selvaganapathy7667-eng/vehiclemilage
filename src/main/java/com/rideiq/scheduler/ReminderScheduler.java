package com.rideiq.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.rideiq.dao.UserDao;
import com.rideiq.service.BudgetService;
import com.rideiq.service.MaintenanceService;

/**
 * Periodically evaluates maintenance reminders, insurance/PUC expiry, and monthly budget thresholds.
 */
@Component
public class ReminderScheduler {

    private static final Logger log = LoggerFactory.getLogger(ReminderScheduler.class);

    private final UserDao userDao;
    private final MaintenanceService maintenanceService;
    private final BudgetService budgetService;

    public ReminderScheduler(UserDao userDao, MaintenanceService maintenanceService, BudgetService budgetService) {
        this.userDao = userDao;
        this.maintenanceService = maintenanceService;
        this.budgetService = budgetService;
    }

    // Runs 30 seconds after startup, then every 6 hours
    @Scheduled(initialDelay = 30000, fixedDelay = 21600000)
    public void runReminderSweep() {
        for (Long userId : userDao.findAllUserIds()) {
            try {
                maintenanceService.evaluateRemindersForUser(userId);
                budgetService.evaluateBudgetAlerts(userId);
            } catch (Exception ex) {
                log.warn("Reminder evaluation skipped for userId={}: {}", userId, ex.getMessage());
            }
        }
    }
}
