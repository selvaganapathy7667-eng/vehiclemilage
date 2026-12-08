package com.rideiq.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;

import com.rideiq.analytics.ExpensePredictor;
import com.rideiq.analytics.MileageCalculator;
import com.rideiq.dao.FuelRecordDao;
import com.rideiq.dto.VehicleDTOs;
import com.rideiq.model.FuelRecord;

@Service
public class DashboardService {

    private final VehicleService vehicleService;
    private final FuelRecordDao fuelRecordDao;
    private final MileageService mileageService;
    private final MaintenanceService maintenanceService;
    private final BudgetService budgetService;
    private final PredictionService predictionService;
    private final EmissionService emissionService;
    private final FuelPriceService fuelPriceService;
    private final EfficiencyScoreService efficiencyScoreService;
    private final NotificationService notificationService;

    public DashboardService(
            VehicleService vehicleService,
            FuelRecordDao fuelRecordDao,
            MileageService mileageService,
            MaintenanceService maintenanceService,
            BudgetService budgetService,
            PredictionService predictionService,
            EmissionService emissionService,
            FuelPriceService fuelPriceService,
            EfficiencyScoreService efficiencyScoreService,
            NotificationService notificationService) {
        this.vehicleService = vehicleService;
        this.fuelRecordDao = fuelRecordDao;
        this.mileageService = mileageService;
        this.maintenanceService = maintenanceService;
        this.budgetService = budgetService;
        this.predictionService = predictionService;
        this.emissionService = emissionService;
        this.fuelPriceService = fuelPriceService;
        this.efficiencyScoreService = efficiencyScoreService;
        this.notificationService = notificationService;
    }

    public Map<String, Object> getDashboard(Long userId) {
        List<VehicleDTOs.VehicleCardResponse> vehicles = vehicleService.listVehicles(userId, null, null, null);
        List<FuelRecord> allFuel = fuelRecordDao.findAllByUser(userId);

        BigDecimal totalExpenses = allFuel.stream().map(FuelRecord::getTotalCost).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalLiquidFuel = BigDecimal.ZERO;
        BigDecimal totalCngKg = BigDecimal.ZERO;

        Map<Long, String> fuelTypeByVeh = new LinkedHashMap<>();
        Map<Long, String> vehNames = new LinkedHashMap<>();
        for (VehicleDTOs.VehicleCardResponse v : vehicles) {
            fuelTypeByVeh.put(v.getVehicleId(), v.getFuelType());
            vehNames.put(v.getVehicleId(), v.getVehicleName());
        }

        for (FuelRecord f : allFuel) {
            if ("CNG".equalsIgnoreCase(fuelTypeByVeh.get(f.getVehicleId()))) {
                totalCngKg = totalCngKg.add(f.getFuelQuantity());
            } else {
                totalLiquidFuel = totalLiquidFuel.add(f.getFuelQuantity());
            }
        }

        BigDecimal totalMeasuredDistance = vehicles.stream()
                .map(v -> v.getTotalDistanceTravelled() != null ? v.getTotalDistanceTravelled() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Compute average mileage across liquid-fuel vehicles separately from CNG vehicles
        List<BigDecimal> liquidMileages = vehicles.stream()
                .filter(v -> !"CNG".equalsIgnoreCase(v.getFuelType()) && v.getAverageMileage() != null)
                .map(VehicleDTOs.VehicleCardResponse::getAverageMileage)
                .toList();
        BigDecimal avgLiquidMileage = liquidMileages.isEmpty() ? null
                : liquidMileages.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(liquidMileages.size()), 2, RoundingMode.HALF_UP);

        List<BigDecimal> cngMileages = vehicles.stream()
                .filter(v -> "CNG".equalsIgnoreCase(v.getFuelType()) && v.getAverageMileage() != null)
                .map(VehicleDTOs.VehicleCardResponse::getAverageMileage)
                .toList();
        BigDecimal avgCngMileage = cngMileages.isEmpty() ? null
                : cngMileages.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(cngMileages.size()), 2, RoundingMode.HALF_UP);

        // Monthly expense breakdown (last 12 months)
        Map<YearMonth, BigDecimal> monthlyExpenses = new TreeMap<>();
        for (FuelRecord f : allFuel) {
            monthlyExpenses.merge(YearMonth.from(f.getRefillDate()), f.getTotalCost(), BigDecimal::add);
        }
        List<Map<String, Object>> monthlyExpenseSeries = monthlyExpenses.entrySet().stream().map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("month", e.getKey().toString());
            m.put("expense", e.getValue().setScale(2, RoundingMode.HALF_UP));
            return m;
        }).toList();

        // Vehicle-wise expense comparison
        List<Map<String, Object>> vehicleExpenses = vehicles.stream().map(v -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("vehicleName", v.getVehicleName());
            m.put("expense", v.getTotalFuelExpenses() != null ? v.getTotalFuelExpenses() : BigDecimal.ZERO);
            return m;
        }).toList();

        Map<String, Object> budgetSummary = budgetService.getBudgetSummary(userId, null, null);
        Map<String, Object> maintOverview = maintenanceService.getMaintenanceOverview(userId, null);
        ExpensePredictor.PredictionResult prediction = predictionService.predictNextMonth(userId, null);
        Map<String, Object> emissions = emissionService.getEmissionsReport(userId, null);
        Map<String, Object> fuelPrices = fuelPriceService.comparePrices(userId, null, null, null, null);
        Map<String, Object> efficiency = efficiencyScoreService.getEfficiencyScores(userId, null);
        Map<String, Object> mileageAnalytics = mileageService.getAnalytics(userId, null, null, null);

        // Extract overall monthly budget if set
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> activeBudgets = (List<Map<String, Object>>) budgetSummary.get("activeBudgets");
        Map<String, Object> overallBudget = activeBudgets.stream()
                .filter(b -> b.get("vehicleId") == null)
                .findFirst()
                .orElse(activeBudgets.isEmpty() ? null : activeBudgets.get(0));

        // Estimated full-tank range for primary vehicle
        BigDecimal primaryEstimatedRangeKm = vehicles.stream()
                .map(VehicleDTOs.VehicleCardResponse::getEstimatedRangeKm)
                .filter(r -> r != null)
                .findFirst()
                .orElse(null);

        // Recent activity feed
        List<Map<String, Object>> recentActivity = allFuel.stream().limit(6).map(f -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("type", "FUEL");
            item.put("date", f.getRefillDate());
            item.put("title", vehNames.getOrDefault(f.getVehicleId(), "Vehicle") + " refilled");
            item.put("detail", String.format("%.2f %s • ₹%.2f",
                    f.getFuelQuantity(),
                    "CNG".equalsIgnoreCase(fuelTypeByVeh.get(f.getVehicleId())) ? "kg" : "L",
                    f.getTotalCost()));
            return item;
        }).toList();

        // Personalized recommendations from actual data
        List<String> recommendations = buildRecommendations(vehicles, overallBudget, maintOverview, mileageAnalytics, fuelPrices);

        // Mileage trend points across vehicles
        List<Map<String, Object>> mileageTrend = new ArrayList<>();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> vehAnalyticsList = (List<Map<String, Object>>) mileageAnalytics.get("vehicles");
        for (Map<String, Object> va : vehAnalyticsList) {
            MileageCalculator.VehicleMileageSummary s = (MileageCalculator.VehicleMileageSummary) va.get("summary");
            for (MileageCalculator.IntervalResult ir : s.intervals()) {
                if ("MEASURED".equals(ir.status()) && ir.mileage() != null) {
                    Map<String, Object> pt = new LinkedHashMap<>();
                    pt.put("date", ir.refillDate().toString());
                    pt.put("vehicleName", s.vehicleName());
                    pt.put("mileage", ir.mileage());
                    pt.put("unit", s.mileageUnit());
                    mileageTrend.add(pt);
                }
            }
        }
        mileageTrend.sort((a, b) -> ((String) a.get("date")).compareTo((String) b.get("date")));

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalVehicles", vehicles.size());
        stats.put("totalDistanceTravelled", totalMeasuredDistance.setScale(2, RoundingMode.HALF_UP));
        stats.put("totalFuelExpenses", totalExpenses.setScale(2, RoundingMode.HALF_UP));
        stats.put("totalLiquidFuelLitres", totalLiquidFuel.setScale(2, RoundingMode.HALF_UP));
        stats.put("totalCngKg", totalCngKg.setScale(2, RoundingMode.HALF_UP));
        stats.put("refillCount", allFuel.size());
        stats.put("averageMileage", avgLiquidMileage != null ? avgLiquidMileage : avgCngMileage);
        stats.put("averageMileageUnit", avgLiquidMileage != null ? "km/L" : (avgCngMileage != null ? "km/kg" : "km/L"));
        stats.put("monthlyBudget", overallBudget != null ? overallBudget.get("budgetAmount") : null);
        stats.put("remainingBudget", overallBudget != null ? overallBudget.get("remainingBudget") : null);
        stats.put("monthlySpent", budgetSummary.get("totalMonthSpent"));
        stats.put("estimatedRangeKm", primaryEstimatedRangeKm);
        stats.put("upcomingMaintenanceCount", maintOverview.get("upcomingCount"));
        stats.put("overdueMaintenanceCount", maintOverview.get("overdueCount"));
        stats.put("efficiencyScore", efficiency.get("fleetAverageScore"));
        stats.put("estimatedCarbonKg", emissions.get("totalEstimatedCo2Kg"));
        stats.put("predictedMonthlyExpense", prediction.predictedExpense());
        stats.put("unreadNotifications", notificationService.unreadCount(userId));

        Map<String, Object> dashboard = new LinkedHashMap<>();
        dashboard.put("stats", stats);
        dashboard.put("vehicles", vehicles);
        dashboard.put("monthlyExpenses", monthlyExpenseSeries);
        dashboard.put("vehicleExpenses", vehicleExpenses);
        dashboard.put("mileageTrend", mileageTrend);
        dashboard.put("activeBudget", overallBudget);
        dashboard.put("maintenance", maintOverview);
        dashboard.put("fuelPriceSummary", fuelPrices);
        dashboard.put("prediction", prediction);
        dashboard.put("recentActivity", recentActivity);
        dashboard.put("notifications", notificationService.listForUser(userId).stream().limit(6).toList());
        dashboard.put("recommendations", recommendations);
        dashboard.put("hasData", !vehicles.isEmpty() || !allFuel.isEmpty());
        return dashboard;
    }

    private List<String> buildRecommendations(
            List<VehicleDTOs.VehicleCardResponse> vehicles,
            Map<String, Object> overallBudget,
            Map<String, Object> maintOverview,
            Map<String, Object> mileageAnalytics,
            Map<String, Object> fuelPrices) {

        List<String> tips = new ArrayList<>();
        if (vehicles.isEmpty()) {
            tips.add("Add your first vehicle under Vehicle Management to unlock personalized mileage and expense intelligence.");
            return tips;
        }
        long overdue = ((Number) maintOverview.getOrDefault("overdueCount", 0)).longValue();
        if (overdue > 0) {
            tips.add("You have " + overdue + " overdue maintenance item(s). Timely servicing keeps efficiency and safety high.");
        }
        if (overallBudget != null) {
            String lvl = (String) overallBudget.get("alertLevel");
            if ("EXCEEDED".equals(lvl) || "WARNING".equals(lvl)) {
                tips.add("Your monthly fuel budget status is " + lvl + ". Consider consolidating short trips or reviewing station prices.");
            }
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> vehAnalyticsList = (List<Map<String, Object>>) mileageAnalytics.get("vehicles");
        for (Map<String, Object> va : vehAnalyticsList) {
            Object dropObj = va.get("dropAssessment");
            if (dropObj instanceof com.rideiq.analytics.MileageDropDetector.DropAssessment da) {
                if ("MODERATE_DROP".equals(da.severity()) || "SIGNIFICANT_DROP".equals(da.severity())) {
                    tips.add(da.summary() + " Check tyre pressure and riding/driving conditions.");
                }
            }
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> cheapest = (Map<String, Object>) fuelPrices.get("cheapestStation");
        if (cheapest != null) {
            tips.add("Lowest recorded historical price in your logs was at " + cheapest.get("stationName")
                    + " (" + cheapest.get("averagePrice") + " " + cheapest.get("unit") + ").");
        }
        if (tips.isEmpty()) {
            tips.add("Log consecutive full-tank refills so RideIQ can compute exact full-tank-to-full-tank mileage and trends.");
        }
        return tips;
    }
}
