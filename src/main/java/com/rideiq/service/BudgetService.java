package com.rideiq.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rideiq.dao.BudgetDao;
import com.rideiq.dao.FuelRecordDao;
import com.rideiq.dao.VehicleDao;
import com.rideiq.dto.ToolsDTOs;
import com.rideiq.exception.ResourceNotFoundException;
import com.rideiq.model.Budget;
import com.rideiq.model.FuelRecord;
import com.rideiq.model.Vehicle;

@Service
public class BudgetService {

    private final BudgetDao budgetDao;
    private final FuelRecordDao fuelRecordDao;
    private final VehicleDao vehicleDao;
    private final NotificationService notificationService;

    public BudgetService(
            BudgetDao budgetDao,
            FuelRecordDao fuelRecordDao,
            VehicleDao vehicleDao,
            NotificationService notificationService) {
        this.budgetDao = budgetDao;
        this.fuelRecordDao = fuelRecordDao;
        this.vehicleDao = vehicleDao;
        this.notificationService = notificationService;
    }

    public Map<String, Object> getBudgetSummary(Long userId, Integer monthOpt, Integer yearOpt) {
        LocalDate now = LocalDate.now();
        int month = monthOpt != null ? monthOpt : now.getMonthValue();
        int year = yearOpt != null ? yearOpt : now.getYear();

        List<Budget> periodBudgets = budgetDao.findByUserAndPeriod(userId, month, year);
        List<Budget> allBudgets = budgetDao.findByUserId(userId);
        List<FuelRecord> allFuel = fuelRecordDao.findAllByUser(userId);
        Map<Long, Vehicle> vehicleMap = new LinkedHashMap<>();
        vehicleDao.findByUserId(userId, null, null, null).forEach(v -> vehicleMap.put(v.getVehicleId(), v));

        YearMonth ym = YearMonth.of(year, month);
        int daysInMonth = ym.lengthOfMonth();
        int elapsedDays = (year == now.getYear() && month == now.getMonthValue())
                ? Math.max(1, now.getDayOfMonth())
                : daysInMonth;

        BigDecimal totalMonthSpent = allFuel.stream()
                .filter(f -> f.getRefillDate().getYear() == year && f.getRefillDate().getMonthValue() == month)
                .map(FuelRecord::getTotalCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Map<String, Object>> currentStatuses = periodBudgets.stream().map(b -> {
            BigDecimal spent = b.getVehicleId() == null
                    ? totalMonthSpent
                    : allFuel.stream()
                        .filter(f -> f.getVehicleId().equals(b.getVehicleId())
                                && f.getRefillDate().getYear() == year
                                && f.getRefillDate().getMonthValue() == month)
                        .map(FuelRecord::getTotalCost)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal remaining = b.getBudgetAmount().subtract(spent).setScale(2, RoundingMode.HALF_UP);
            BigDecimal pct = b.getBudgetAmount().compareTo(BigDecimal.ZERO) > 0
                    ? spent.multiply(BigDecimal.valueOf(100)).divide(b.getBudgetAmount(), 1, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            BigDecimal dailyAvg = spent.divide(BigDecimal.valueOf(elapsedDays), 2, RoundingMode.HALF_UP);
            BigDecimal projectedMonthEnd = dailyAvg.multiply(BigDecimal.valueOf(daysInMonth)).setScale(2, RoundingMode.HALF_UP);

            String alertLevel = classifyAlert(pct);
            String label = b.getVehicleId() == null ? "Overall Monthly Budget"
                    : (vehicleMap.containsKey(b.getVehicleId()) ? vehicleMap.get(b.getVehicleId()).getVehicleName() : "Vehicle #" + b.getVehicleId());

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("budgetId", b.getBudgetId());
            m.put("vehicleId", b.getVehicleId());
            m.put("label", label);
            m.put("budgetMonth", b.getBudgetMonth());
            m.put("budgetYear", b.getBudgetYear());
            m.put("budgetAmount", b.getBudgetAmount());
            m.put("amountSpent", spent.setScale(2, RoundingMode.HALF_UP));
            m.put("remainingBudget", remaining);
            m.put("percentageConsumed", pct);
            m.put("dailyAverageSpending", dailyAvg);
            m.put("estimatedMonthEndSpending", projectedMonthEnd);
            m.put("alertLevel", alertLevel);
            return m;
        }).toList();

        List<Map<String, Object>> history = allBudgets.stream().map(b -> {
            BigDecimal spent = allFuel.stream()
                    .filter(f -> f.getRefillDate().getYear() == b.getBudgetYear()
                            && f.getRefillDate().getMonthValue() == b.getBudgetMonth()
                            && (b.getVehicleId() == null || f.getVehicleId().equals(b.getVehicleId())))
                    .map(FuelRecord::getTotalCost)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            String label = b.getVehicleId() == null ? "Overall"
                    : (vehicleMap.containsKey(b.getVehicleId()) ? vehicleMap.get(b.getVehicleId()).getVehicleName() : "Vehicle #" + b.getVehicleId());

            Map<String, Object> h = new LinkedHashMap<>();
            h.put("budgetId", b.getBudgetId());
            h.put("vehicleId", b.getVehicleId());
            h.put("label", label);
            h.put("period", String.format("%04d-%02d", b.getBudgetYear(), b.getBudgetMonth()));
            h.put("budgetAmount", b.getBudgetAmount());
            h.put("actualSpent", spent.setScale(2, RoundingMode.HALF_UP));
            return h;
        }).toList();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("month", month);
        res.put("year", year);
        res.put("totalMonthSpent", totalMonthSpent.setScale(2, RoundingMode.HALF_UP));
        res.put("activeBudgets", currentStatuses);
        res.put("history", history);
        return res;
    }

    @Transactional
    public Budget saveBudget(Long userId, ToolsDTOs.BudgetRequest req) {
        if (req.getVehicleId() != null) {
            vehicleDao.findByIdAndUserId(req.getVehicleId(), userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Selected vehicle not found."));
        }
        Budget b = new Budget();
        b.setUserId(userId);
        b.setVehicleId(req.getVehicleId());
        b.setBudgetMonth(req.getBudgetMonth());
        b.setBudgetYear(req.getBudgetYear());
        b.setBudgetAmount(req.getBudgetAmount().setScale(2, RoundingMode.HALF_UP));
        Budget saved = budgetDao.upsert(b);
        evaluateBudgetAlerts(userId);
        return saved;
    }

    @Transactional
    public void deleteBudget(Long userId, Long budgetId) {
        if (budgetDao.delete(budgetId, userId) == 0) {
            throw new ResourceNotFoundException("Budget not found.");
        }
    }

    public void evaluateBudgetAlerts(Long userId) {
        Map<String, Object> summary = getBudgetSummary(userId, null, null);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> active = (List<Map<String, Object>>) summary.get("activeBudgets");
        for (Map<String, Object> b : active) {
            String level = (String) b.get("alertLevel");
            Long budgetId = (Long) b.get("budgetId");
            Long vehicleId = (Long) b.get("vehicleId");
            String label = (String) b.get("label");
            BigDecimal pct = (BigDecimal) b.get("percentageConsumed");
            int month = (Integer) b.get("budgetMonth");
            int year = (Integer) b.get("budgetYear");

            if ("EXCEEDED".equals(level) || "REACHED".equals(level)) {
                notificationService.notifyIfEnabled(
                        userId, vehicleId, "BUDGET_EXCEEDED",
                        "Budget " + ("EXCEEDED".equals(level) ? "Exceeded" : "Reached") + ": " + label,
                        String.format("You have consumed %.1f%% of your %s (%02d/%d).", pct, label, month, year),
                        "budget-" + level + "-" + budgetId + "-" + year + "-" + month);
            } else if ("WARNING".equals(level)) {
                notificationService.notifyIfEnabled(
                        userId, vehicleId, "BUDGET_WARNING",
                        "Budget Warning: " + label,
                        String.format("You have used %.1f%% of your %s (%02d/%d).", pct, label, month, year),
                        "budget-warn-" + budgetId + "-" + year + "-" + month);
            }
        }
    }

    public static String classifyAlert(BigDecimal pct) {
        double p = pct.doubleValue();
        if (p > 100.0) return "EXCEEDED";
        if (p >= 100.0) return "REACHED";
        if (p >= 80.0) return "WARNING";
        if (p >= 50.0) return "MONITOR";
        return "NORMAL";
    }
}
