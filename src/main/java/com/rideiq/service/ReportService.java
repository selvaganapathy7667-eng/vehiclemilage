package com.rideiq.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;

import com.rideiq.analytics.MileageCalculator;
import com.rideiq.dao.FuelRecordDao;
import com.rideiq.dto.FuelDTOs;
import com.rideiq.dto.VehicleDTOs;
import com.rideiq.model.FuelRecord;
import com.rideiq.model.TripEstimate;
import com.rideiq.util.CsvExportUtil;
import com.rideiq.util.FormatUtil;

/**
 * Generates structured reports & formula-injection-safe CSV exports across all 9 report types.
 */
@Service
public class ReportService {

    private final VehicleService vehicleService;
    private final FuelRecordService fuelRecordService;
    private final FuelRecordDao fuelRecordDao;
    private final MileageService mileageService;
    private final MaintenanceService maintenanceService;
    private final BudgetService budgetService;
    private final TripCalculatorService tripCalculatorService;
    private final EmissionService emissionService;

    public ReportService(
            VehicleService vehicleService,
            FuelRecordService fuelRecordService,
            FuelRecordDao fuelRecordDao,
            MileageService mileageService,
            MaintenanceService maintenanceService,
            BudgetService budgetService,
            TripCalculatorService tripCalculatorService,
            EmissionService emissionService) {
        this.vehicleService = vehicleService;
        this.fuelRecordService = fuelRecordService;
        this.fuelRecordDao = fuelRecordDao;
        this.mileageService = mileageService;
        this.maintenanceService = maintenanceService;
        this.budgetService = budgetService;
        this.tripCalculatorService = tripCalculatorService;
        this.emissionService = emissionService;
    }

    public Map<String, Object> buildReport(Long userId, String type, Long vehicleId, LocalDate fromDate, LocalDate toDate) {
        String normType = type != null ? type.trim().toLowerCase() : "fuel-history";
        List<VehicleDTOs.VehicleCardResponse> vehicles = vehicleService.listVehicles(userId, null, null, null);
        if (vehicleId != null) {
            vehicles = vehicles.stream().filter(v -> v.getVehicleId().equals(vehicleId)).toList();
        }

        List<String> headers;
        List<List<String>> rows = new ArrayList<>();
        Map<String, Object> summary = new LinkedHashMap<>();
        String title;

        switch (normType) {
            case "monthly-expenses" -> {
                title = "Monthly Fuel Expenses Report";
                headers = List.of("Month", "Refill Count", "Total Expense (INR)");
                Map<YearMonth, BigDecimal> spend = new TreeMap<>();
                Map<YearMonth, Integer> counts = new TreeMap<>();
                for (FuelRecord r : filterFuel(userId, vehicleId, fromDate, toDate)) {
                    YearMonth ym = YearMonth.from(r.getRefillDate());
                    spend.merge(ym, r.getTotalCost(), BigDecimal::add);
                    counts.merge(ym, 1, Integer::sum);
                }
                BigDecimal grand = BigDecimal.ZERO;
                for (YearMonth ym : spend.keySet()) {
                    rows.add(List.of(ym.toString(), String.valueOf(counts.get(ym)), spend.get(ym).toPlainString()));
                    grand = grand.add(spend.get(ym));
                }
                summary.put("TotalMonths", spend.size());
                summary.put("TotalExpense", FormatUtil.formatInr(grand));
            }
            case "yearly-expenses" -> {
                title = "Yearly Fuel Expenses Report";
                headers = List.of("Year", "Refill Count", "Total Expense (INR)");
                Map<Integer, BigDecimal> spend = new TreeMap<>();
                Map<Integer, Integer> counts = new TreeMap<>();
                for (FuelRecord r : filterFuel(userId, vehicleId, fromDate, toDate)) {
                    int y = r.getRefillDate().getYear();
                    spend.merge(y, r.getTotalCost(), BigDecimal::add);
                    counts.merge(y, 1, Integer::sum);
                }
                for (Integer y : spend.keySet()) {
                    rows.add(List.of(String.valueOf(y), String.valueOf(counts.get(y)), spend.get(y).toPlainString()));
                }
                summary.put("YearsCovered", spend.size());
            }
            case "mileage-performance", "vehicle-comparison" -> {
                title = "vehicle-comparison".equals(normType) ? "Vehicle Performance Comparison Report" : "Mileage Performance Report";
                headers = List.of("Vehicle", "Fuel Type", "Measured Distance (km)", "Avg Mileage", "Latest Mileage", "Unit", "Total Expense (INR)", "Efficiency Score");
                for (VehicleDTOs.VehicleCardResponse v : vehicles) {
                    rows.add(List.of(
                            v.getVehicleName(),
                            v.getFuelType(),
                            str(v.getTotalDistanceTravelled()),
                            str(v.getAverageMileage()),
                            str(v.getLatestMileage()),
                            v.getMileageUnit(),
                            str(v.getTotalFuelExpenses()),
                            v.getEfficiencyScore() != null ? v.getEfficiencyScore() + "/100" : "Insufficient Data"
                    ));
                }
                summary.put("VehiclesIncluded", vehicles.size());
            }
            case "maintenance-history" -> {
                title = "Vehicle Maintenance History Report";
                headers = List.of("Vehicle", "Category", "Service Date", "Service Odometer", "Next Date", "Cost (INR)", "Status", "Service Centre");
                Map<String, Object> mOverview = maintenanceService.getMaintenanceOverview(userId, vehicleId);
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> mRows = (List<Map<String, Object>>) mOverview.get("records");
                for (Map<String, Object> m : mRows) {
                    rows.add(List.of(
                            String.valueOf(m.get("vehicleName")),
                            String.valueOf(m.get("maintenanceType")),
                            String.valueOf(m.get("serviceDate")),
                            str(m.get("serviceOdometer")),
                            str(m.get("nextServiceDate")),
                            str(m.get("maintenanceCost")),
                            String.valueOf(m.get("status")),
                            str(m.get("serviceCentre"))
                    ));
                }
                summary.put("TotalMaintenanceCost", FormatUtil.formatInr((BigDecimal) mOverview.get("totalMaintenanceCost")));
                summary.put("OverdueCount", mOverview.get("overdueCount"));
            }
            case "budget-analysis" -> {
                title = "Monthly Fuel Budget Analysis Report";
                headers = List.of("Period", "Scope", "Budget Amount (INR)", "Actual Spent (INR)");
                Map<String, Object> bSummary = budgetService.getBudgetSummary(userId, null, null);
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> hist = (List<Map<String, Object>>) bSummary.get("history");
                for (Map<String, Object> h : hist) {
                    rows.add(List.of(
                            String.valueOf(h.get("period")),
                            String.valueOf(h.get("label")),
                            str(h.get("budgetAmount")),
                            str(h.get("actualSpent"))
                    ));
                }
                summary.put("BudgetEntries", hist.size());
            }
            case "trip-estimates" -> {
                title = "Saved Trip Cost Estimates Report";
                headers = List.of("Trip Name", "Total Distance (km)", "Round Trip", "Mileage", "Fuel Required", "Estimated Cost (INR)", "Passengers", "Cost/Person (INR)");
                List<TripEstimate> trips = tripCalculatorService.listHistory(userId);
                for (TripEstimate t : trips) {
                    if (vehicleId != null && !t.getVehicleId().equals(vehicleId)) continue;
                    rows.add(List.of(
                            t.getTripName(),
                            str(t.getTotalDistance()),
                            t.isRoundTrip() ? "Yes" : "No",
                            str(t.getEstimatedMileage()),
                            str(t.getFuelRequired()),
                            str(t.getEstimatedCost()),
                            String.valueOf(t.getPassengerCount()),
                            str(t.getCostPerPerson())
                    ));
                }
                summary.put("SavedTrips", rows.size());
            }
            case "carbon-emissions" -> {
                title = "Carbon Emission Estimates Report";
                headers = List.of("Vehicle", "Fuel Type", "Fuel Consumed", "Unit", "Emission Factor", "Factor Unit", "Estimated CO2 (kg)");
                Map<String, Object> em = emissionService.getEmissionsReport(userId, vehicleId);
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> vc = (List<Map<String, Object>>) em.get("vehicleComparison");
                for (Map<String, Object> row : vc) {
                    rows.add(List.of(
                            String.valueOf(row.get("vehicleName")),
                            String.valueOf(row.get("fuelType")),
                            str(row.get("fuelConsumed")),
                            String.valueOf(row.get("fuelUnit")),
                            str(row.get("emissionFactor")),
                            String.valueOf(row.get("factorUnit")),
                            str(row.get("estimatedCo2Kg"))
                    ));
                }
                summary.put("TotalEstimatedCO2Kg", em.get("totalEstimatedCo2Kg") + " kg");
            }
            default -> {
                title = "Fuel Refill History Report";
                headers = List.of("Date", "Vehicle", "Odometer (km)", "Quantity", "Unit", "Price/Unit (INR)", "Total Cost (INR)", "Full Tank", "Mileage", "Station");
                List<FuelDTOs.FuelRecordResponse> items = fuelRecordService.listAllForExport(userId, vehicleId, fromDate, toDate);
                BigDecimal totalSpend = BigDecimal.ZERO;
                for (FuelDTOs.FuelRecordResponse r : items) {
                    rows.add(List.of(
                            String.valueOf(r.getRefillDate()),
                            r.getVehicleName(),
                            str(r.getOdometerReading()),
                            str(r.getFuelQuantity()),
                            r.getFuelUnit(),
                            str(r.getPricePerUnit()),
                            str(r.getTotalCost()),
                            r.isFullTank() ? "Yes" : "No",
                            r.getCalculatedMileage() != null ? r.getCalculatedMileage() + " " + r.getMileageUnit() : "-",
                            str(r.getFuelStation())
                    ));
                    if (r.getTotalCost() != null) totalSpend = totalSpend.add(r.getTotalCost());
                }
                summary.put("RecordCount", items.size());
                summary.put("TotalSpend", FormatUtil.formatInr(totalSpend));
            }
        }

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("brand", "RideIQ – Smart Vehicle & Fuel Analytics System");
        report.put("tagline", "Smarter Rides. Better Mileage.");
        report.put("reportType", normType);
        report.put("title", title);
        report.put("generatedDate", LocalDate.now().toString());
        report.put("fromDate", fromDate != null ? fromDate.toString() : "All Time");
        report.put("toDate", toDate != null ? toDate.toString() : LocalDate.now().toString());
        report.put("headers", headers);
        report.put("rows", rows);
        report.put("summary", summary);
        report.put("vehicles", vehicles);
        return report;
    }

    public String exportCsv(Long userId, String type, Long vehicleId, LocalDate fromDate, LocalDate toDate) {
        Map<String, Object> report = buildReport(userId, type, vehicleId, fromDate, toDate);
        @SuppressWarnings("unchecked")
        List<String> headers = (List<String>) report.get("headers");
        @SuppressWarnings("unchecked")
        List<List<String>> rows = (List<List<String>>) report.get("rows");
        return CsvExportUtil.toCsv(headers, rows);
    }

    private List<FuelRecord> filterFuel(Long userId, Long vehicleId, LocalDate fromDate, LocalDate toDate) {
        return fuelRecordDao.findAllByUser(userId).stream()
                .filter(r -> vehicleId == null || r.getVehicleId().equals(vehicleId))
                .filter(r -> fromDate == null || !r.getRefillDate().isBefore(fromDate))
                .filter(r -> toDate == null || !r.getRefillDate().isAfter(toDate))
                .toList();
    }

    private String str(Object o) {
        return o == null ? "-" : String.valueOf(o);
    }
}
