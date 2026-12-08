package com.rideiq.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;

import com.rideiq.analytics.ExpensePredictor;
import com.rideiq.dao.BudgetDao;
import com.rideiq.dao.FuelRecordDao;
import com.rideiq.model.Budget;
import com.rideiq.model.FuelRecord;

@Service
public class PredictionService {

    private final FuelRecordDao fuelRecordDao;
    private final BudgetDao budgetDao;
    private final ExpensePredictor expensePredictor;

    public PredictionService(FuelRecordDao fuelRecordDao, BudgetDao budgetDao, ExpensePredictor expensePredictor) {
        this.fuelRecordDao = fuelRecordDao;
        this.budgetDao = budgetDao;
        this.expensePredictor = expensePredictor;
    }

    public ExpensePredictor.PredictionResult predictNextMonth(Long userId, Long vehicleId) {
        List<FuelRecord> records = fuelRecordDao.findAllByUser(userId).stream()
                .filter(r -> vehicleId == null || r.getVehicleId().equals(vehicleId))
                .toList();

        Map<YearMonth, BigDecimal> expenseByMonth = new TreeMap<>();
        Map<YearMonth, BigDecimal> fuelByMonth = new TreeMap<>();

        for (FuelRecord r : records) {
            YearMonth ym = YearMonth.from(r.getRefillDate());
            expenseByMonth.merge(ym, r.getTotalCost(), BigDecimal::add);
            fuelByMonth.merge(ym, r.getFuelQuantity(), BigDecimal::add);
        }

        List<ExpensePredictor.MonthlySpendPoint> series = new ArrayList<>();
        for (YearMonth ym : expenseByMonth.keySet()) {
            series.add(new ExpensePredictor.MonthlySpendPoint(
                    ym.toString(),
                    expenseByMonth.get(ym),
                    fuelByMonth.getOrDefault(ym, BigDecimal.ZERO)));
        }

        LocalDate next = LocalDate.now().plusMonths(1);
        BigDecimal activeBudget = budgetDao.findExact(userId, vehicleId, next.getMonthValue(), next.getYear())
                .or(() -> budgetDao.findExact(userId, vehicleId, LocalDate.now().getMonthValue(), LocalDate.now().getYear()))
                .map(Budget::getBudgetAmount)
                .orElse(null);

        return expensePredictor.forecast(series, activeBudget);
    }
}
