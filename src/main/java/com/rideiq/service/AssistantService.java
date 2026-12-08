package com.rideiq.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rideiq.analytics.ExpensePredictor;
import com.rideiq.analytics.MileageCalculator;
import com.rideiq.analytics.MileageDropDetector;
import com.rideiq.dao.AssistantHistoryDao;
import com.rideiq.dao.FuelRecordDao;
import com.rideiq.dto.VehicleDTOs;
import com.rideiq.model.AssistantHistory;
import com.rideiq.model.FuelRecord;
import com.rideiq.util.FormatUtil;
import com.rideiq.validation.InputSanitizer;

/**
 * RideIQ Smart Assistant built with deterministic Java intent recognition,
 * keyword matching, and user-scoped analytics queries.
 * Never generates or executes raw SQL from user messages.
 */
@Service
public class AssistantService {

    private final AssistantHistoryDao historyDao;
    private final VehicleService vehicleService;
    private final FuelRecordDao fuelRecordDao;
    private final MileageService mileageService;
    private final MaintenanceService maintenanceService;
    private final BudgetService budgetService;
    private final FuelPriceService fuelPriceService;
    private final PredictionService predictionService;
    private final EmissionService emissionService;

    public AssistantService(
            AssistantHistoryDao historyDao,
            VehicleService vehicleService,
            FuelRecordDao fuelRecordDao,
            MileageService mileageService,
            MaintenanceService maintenanceService,
            BudgetService budgetService,
            FuelPriceService fuelPriceService,
            PredictionService predictionService,
            EmissionService emissionService) {
        this.historyDao = historyDao;
        this.vehicleService = vehicleService;
        this.fuelRecordDao = fuelRecordDao;
        this.mileageService = mileageService;
        this.maintenanceService = maintenanceService;
        this.budgetService = budgetService;
        this.fuelPriceService = fuelPriceService;
        this.predictionService = predictionService;
        this.emissionService = emissionService;
    }

    public List<AssistantHistory> getHistory(Long userId) {
        return historyDao.findRecentByUser(userId, 30);
    }

    @Transactional
    public void clearHistory(Long userId) {
        historyDao.clearByUser(userId);
    }

    @Transactional
    public Map<String, Object> ask(Long userId, String rawMessage) {
        String message = InputSanitizer.cleanAndCap(rawMessage, 1000);
        String lower = message != null ? message.toLowerCase() : "";

        IntentResult resolved = resolveIntent(userId, lower);

        AssistantHistory record = new AssistantHistory();
        record.setUserId(userId);
        record.setUserMessage(message);
        record.setAssistantResponse(resolved.response());
        record.setDetectedIntent(resolved.intent());
        AssistantHistory saved = historyDao.create(record);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("conversationId", saved.getConversationId());
        out.put("intent", resolved.intent());
        out.put("response", resolved.response());
        out.put("followUps", resolved.followUps());
        out.put("createdAt", saved.getCreatedAt());
        return out;
    }

    private IntentResult resolveIntent(Long userId, String q) {
        List<VehicleDTOs.VehicleCardResponse> vehicles = vehicleService.listVehicles(userId, null, null, null);
        if (vehicles.isEmpty()) {
            return new IntentResult(
                    "NO_VEHICLES",
                    "Calculated Fact: You do not have any vehicles registered yet.\n\nSuggestion: Add your first motorcycle, scooter, or car under My Vehicles so I can analyze your real mileage, expenses, and service reminders.",
                    List.of("How do I add a vehicle?", "How does RideIQ calculate mileage?")
            );
        }

        // 1. Trip cost question (e.g. "How much will a 200 km trip cost?")
        if (q.contains("trip") || q.contains("km cost") || (q.contains("cost") && q.matches(".*\\b\\d+\\s*km\\b.*"))) {
            BigDecimal distance = extractDistanceKm(q).orElse(new BigDecimal("100"));
            VehicleDTOs.VehicleCardResponse v = vehicles.get(0);
            BigDecimal mileage = v.getAverageMileage() != null ? v.getAverageMileage() : v.getTargetMileage();
            List<FuelRecord> records = fuelRecordDao.findByVehicleChronological(v.getVehicleId(), userId);
            BigDecimal latestPrice = records.isEmpty() ? new BigDecimal("105.00")
                    : records.get(records.size() - 1).getPricePerUnit();
            BigDecimal fuelReq = distance.divide(mileage, 2, RoundingMode.HALF_UP);
            BigDecimal estCost = fuelReq.multiply(latestPrice).setScale(2, RoundingMode.HALF_UP);

            String resp = String.format(
                    "Calculated Fact (based on %s): A %.0f km trip using %.2f %s and your %s fuel price of ₹%.2f/%s requires roughly %.2f %s, costing approximately %s (excluding tolls/parking).\n\nSuggestion: Open the Trip Calculator to test round-trip distance, passengers, or compare all vehicles.",
                    v.getVehicleName(), distance, mileage, v.getMileageUnit(),
                    records.isEmpty() ? "default reference" : "latest recorded",
                    latestPrice, v.getFuelUnit(), fuelReq, v.getFuelUnit(), FormatUtil.formatInr(estCost));
            return new IntentResult("TRIP_ESTIMATE", resp, List.of("Compare my vehicles", "Am I exceeding my monthly budget?"));
        }

        // 2. Best vehicle / best mileage
        if (q.contains("best vehicle") || q.contains("best mileage") || q.contains("highest mileage")) {
            List<VehicleDTOs.VehicleCardResponse> withMileage = vehicles.stream()
                    .filter(v -> v.getAverageMileage() != null)
                    .sorted(Comparator.comparing(VehicleDTOs.VehicleCardResponse::getAverageMileage).reversed())
                    .toList();
            if (withMileage.isEmpty()) {
                return new IntentResult("BEST_VEHICLE",
                        "Calculated Fact: None of your vehicles have completed a full-tank-to-full-tank mileage interval yet.\n\nSuggestion: Log at least two full-tank refills for a vehicle to measure accurate mileage.",
                        List.of("How much did I spend this month?"));
            }
            VehicleDTOs.VehicleCardResponse best = withMileage.get(0);
            return new IntentResult("BEST_VEHICLE",
                    String.format("Calculated Fact: %s (%s %s) leads your garage with an average mileage of %.2f %s across %s km measured.",
                            best.getVehicleName(), best.getBrand(), best.getModel(),
                            best.getAverageMileage(), best.getMileageUnit(), best.getTotalDistanceTravelled()),
                    List.of("Has my mileage decreased?", "What is my carbon footprint?"));
        }

        // 3. Best / worst month
        if (q.contains("best") && q.contains("month")) {
            Map<String, Object> ma = mileageService.getAnalytics(userId, null, null, null);
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> list = (List<Map<String, Object>>) ma.get("vehicles");
            StringBuilder sb = new StringBuilder("Calculated Fact:\n");
            boolean found = false;
            for (Map<String, Object> item : list) {
                MileageCalculator.VehicleMileageSummary s = (MileageCalculator.VehicleMileageSummary) item.get("summary");
                if (s.bestMonth() != null) {
                    found = true;
                    sb.append(String.format("• %s: Best month was %s (%.2f %s), worst was %s (%.2f %s).\n",
                            s.vehicleName(), s.bestMonth(), s.bestMonthMileage(), s.mileageUnit(),
                            s.worstMonth(), s.worstMonthMileage(), s.mileageUnit()));
                }
            }
            if (!found) sb.append("Not enough completed full-tank intervals across months yet.");
            return new IntentResult("BEST_MONTH", sb.toString().trim(), List.of("Has my mileage decreased?", "What is my predicted fuel expense?"));
        }

        // 4. Mileage drop / decreased
        if (q.contains("decrease") || q.contains("drop") || q.contains("lower mileage")) {
            Map<String, Object> ma = mileageService.getAnalytics(userId, null, null, null);
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> list = (List<Map<String, Object>>) ma.get("vehicles");
            StringBuilder sb = new StringBuilder("Calculated Fact:\n");
            for (Map<String, Object> item : list) {
                MileageCalculator.VehicleMileageSummary s = (MileageCalculator.VehicleMileageSummary) item.get("summary");
                MileageDropDetector.DropAssessment d = (MileageDropDetector.DropAssessment) item.get("dropAssessment");
                sb.append("• ").append(s.vehicleName()).append(": ").append(d.summary()).append("\n");
            }
            sb.append("\nGeneral Suggestions: Common non-mechanical factors include heavier city traffic, tyre pressure, cargo/passenger load, aggressive acceleration, or overdue routine service.");
            return new IntentResult("MILEAGE_DROP", sb.toString(), List.of("When is my next vehicle service?", "How can I improve fuel efficiency?"));
        }

        // 5. Average mileage
        if (q.contains("average mileage") || q.contains("mileage")) {
            StringBuilder sb = new StringBuilder("Calculated Fact (Full-Tank-to-Full-Tank Method):\n");
            for (VehicleDTOs.VehicleCardResponse v : vehicles) {
                if (v.getAverageMileage() != null) {
                    sb.append(String.format("• %s: Avg %.2f %s (Latest: %.2f %s, Target: %.2f %s)\n",
                            v.getVehicleName(), v.getAverageMileage(), v.getMileageUnit(),
                            v.getLatestMileage(), v.getMileageUnit(), v.getTargetMileage(), v.getMileageUnit()));
                } else {
                    sb.append(String.format("• %s: Insufficient full-tank intervals (%d refill(s) logged).\n",
                            v.getVehicleName(), v.getRefillCount()));
                }
            }
            return new IntentResult("AVERAGE_MILEAGE", sb.toString().trim(),
                    List.of("Which vehicle has the best mileage?", "Has my mileage decreased?"));
        }

        // 6. Cheapest fuel station
        if (q.contains("cheapest") || q.contains("station") || q.contains("fuel price")) {
            Map<String, Object> prices = fuelPriceService.comparePrices(userId, null, null, null, null);
            @SuppressWarnings("unchecked")
            Map<String, Object> cheapest = (Map<String, Object>) prices.get("cheapestStation");
            if (cheapest == null) {
                return new IntentResult("FUEL_PRICE",
                        "Calculated Fact: No fuel station names were found in your fuel history yet.\n\nSuggestion: Add station names when logging refills to compare historical prices.",
                        List.of("How much did I spend this month?"));
            }
            return new IntentResult("FUEL_PRICE",
                    String.format("Calculated Fact (Historical Logs): Your cheapest recorded station is %s (%s) with an average of ₹%s (%s) and latest recorded rate ₹%s on %s.\n\nNote: These are your historical recorded prices, not live pump prices.",
                            cheapest.get("stationName"), cheapest.get("location"),
                            cheapest.get("averagePrice"), cheapest.get("unit"),
                            cheapest.get("latestRecordedPrice"), cheapest.get("latestRecordedDate")),
                    List.of("How much did I spend this month?", "What is my predicted fuel expense?"));
        }

        // 7. Budget check
        if (q.contains("budget") || q.contains("exceed")) {
            Map<String, Object> b = budgetService.getBudgetSummary(userId, null, null);
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> active = (List<Map<String, Object>>) b.get("activeBudgets");
            if (active.isEmpty()) {
                return new IntentResult("BUDGET_STATUS",
                        String.format("Calculated Fact: You have spent %s this month, and no monthly budget is configured yet.\n\nSuggestion: Set an overall or vehicle-specific budget in Budget Tracker to receive threshold alerts.",
                                FormatUtil.formatInr((BigDecimal) b.get("totalMonthSpent"))),
                        List.of("What is my predicted fuel expense?"));
            }
            StringBuilder sb = new StringBuilder("Calculated Fact (Current Month Budget Status):\n");
            for (Map<String, Object> item : active) {
                sb.append(String.format("• %s: Spent %s of %s (%s%% consumed, Status: %s, Projected month-end: %s)\n",
                        item.get("label"),
                        FormatUtil.formatInr((BigDecimal) item.get("amountSpent")),
                        FormatUtil.formatInr((BigDecimal) item.get("budgetAmount")),
                        item.get("percentageConsumed"),
                        item.get("alertLevel"),
                        FormatUtil.formatInr((BigDecimal) item.get("estimatedMonthEndSpending"))));
            }
            return new IntentResult("BUDGET_STATUS", sb.toString().trim(), List.of("Why did my fuel expenses increase?", "What is my predicted fuel expense?"));
        }

        // 8. Prediction
        if (q.contains("predict") || q.contains("next month") || q.contains("forecast")) {
            ExpensePredictor.PredictionResult p = predictionService.predictNextMonth(userId, null);
            if (!p.sufficientData()) {
                return new IntentResult("EXPENSE_PREDICTION",
                        "Calculated Fact: " + p.methodologyExplanation(),
                        List.of("How much did I spend this month?"));
            }
            return new IntentResult("EXPENSE_PREDICTION",
                    String.format("Calculated Fact: Predicted expense for %s is %s (estimated range %s – %s) using %s (historical MAE ₹%.2f). Budget risk: %s.",
                            p.targetMonth(), FormatUtil.formatInr(p.predictedExpense()),
                            FormatUtil.formatInr(p.predictedRangeLow()), FormatUtil.formatInr(p.predictedRangeHigh()),
                            p.selectedMethod(), p.forecastMae(), p.budgetRiskStatus()),
                    List.of("Am I exceeding my budget?", "How can I improve fuel efficiency?"));
        }

        // 9. Maintenance / next service
        if (q.contains("service") || q.contains("maintenance") || q.contains("insurance") || q.contains("puc")) {
            Map<String, Object> m = maintenanceService.getMaintenanceOverview(userId, null);
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> recs = (List<Map<String, Object>>) m.get("records");
            List<Map<String, Object>> pending = recs.stream()
                    .filter(r -> !"COMPLETED".equals(r.get("status")))
                    .toList();
            if (pending.isEmpty()) {
                return new IntentResult("MAINTENANCE_STATUS",
                        "Calculated Fact: You have no pending or overdue maintenance items logged.\n\nSuggestion: Add your insurance, PUC, or oil-change reminders in Maintenance Management.",
                        List.of("What is my average mileage?"));
            }
            StringBuilder sb = new StringBuilder("Calculated Fact (Pending / Overdue Services):\n");
            pending.stream().limit(5).forEach(r -> sb.append(String.format("• %s — %s (Status: %s, Due Date: %s)\n",
                    r.get("vehicleName"), r.get("maintenanceType"), r.get("status"), r.get("nextServiceDate"))));
            return new IntentResult("MAINTENANCE_STATUS", sb.toString().trim(), List.of("How much did I spend this month?"));
        }

        // 10. Carbon emissions
        if (q.contains("carbon") || q.contains("co2") || q.contains("emission")) {
            Map<String, Object> em = emissionService.getEmissionsReport(userId, null);
            return new IntentResult("CARBON_EMISSIONS",
                    String.format("Calculated Fact (Direct Combustion Estimate): Total estimated CO₂ emissions are %s kg (%s kg this month, %s kg this year). Improving mileage by 10%% could save roughly %s kg CO₂/year.",
                            em.get("totalEstimatedCo2Kg"), em.get("monthlyEstimatedCo2Kg"),
                            em.get("yearlyEstimatedCo2Kg"), em.get("potential10PctAnnualSavingKg")),
                    List.of("How can I improve fuel efficiency?"));
        }

        // 11. Spending / why expenses increased
        if (q.contains("spend") || q.contains("spent") || q.contains("expense") || q.contains("increase")) {
            LocalDate now = LocalDate.now();
            LocalDate prev = now.minusMonths(1);
            List<FuelRecord> all = fuelRecordDao.findAllByUser(userId);
            BigDecimal thisMonth = all.stream()
                    .filter(f -> f.getRefillDate().getYear() == now.getYear() && f.getRefillDate().getMonthValue() == now.getMonthValue())
                    .map(FuelRecord::getTotalCost).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal lastMonth = all.stream()
                    .filter(f -> f.getRefillDate().getYear() == prev.getYear() && f.getRefillDate().getMonthValue() == prev.getMonthValue())
                    .map(FuelRecord::getTotalCost).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal total = all.stream().map(FuelRecord::getTotalCost).reduce(BigDecimal.ZERO, BigDecimal::add);

            String resp = String.format("Calculated Fact: You spent %s this month compared to %s last month (all-time fuel spend: %s across %d refills).\n\nInsight: Monthly spend changes are driven by total fuel quantity logged and average pump price per unit.",
                    FormatUtil.formatInr(thisMonth), FormatUtil.formatInr(lastMonth), FormatUtil.formatInr(total), all.size());
            return new IntentResult("SPENDING_SUMMARY", resp, List.of("Am I exceeding my budget?", "What is my predicted fuel expense?"));
        }

        // 12. Efficiency tips
        if (q.contains("improve") || q.contains("tip") || q.contains("efficiency")) {
            return new IntentResult("EFFICIENCY_TIPS",
                    "General Suggestions to Improve Mileage & Efficiency:\n"
                            + "• Maintain cold tyre pressure at your manufacturer's recommended PSI.\n"
                            + "• Shift smoothly and avoid rapid throttle bursts in city traffic.\n"
                            + "• Keep air filters clean, chain lubricated (for motorcycles), and engine oil serviced on schedule.\n"
                            + "• Compare historical station prices in Fuel Price Comparison before long highway refills.",
                    List.of("What is my average mileage?", "When is my next vehicle service?"));
        }

        // Default helpful response
        return new IntentResult(
                "GENERAL_HELP",
                String.format("I have live access to your RideIQ garage (%d vehicle(s)). Ask me about your average mileage, monthly fuel spending, budget status, upcoming services, cheapest recorded station, mileage drops, trip cost estimates, or next-month expense prediction.",
                        vehicles.size()),
                List.of("What is my average mileage?", "How much did I spend this month?", "When is my next vehicle service?")
        );
    }

    private java.util.Optional<BigDecimal> extractDistanceKm(String text) {
        Matcher m = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*km").matcher(text);
        if (m.find()) {
            return java.util.Optional.of(new BigDecimal(m.group(1)));
        }
        return java.util.Optional.empty();
    }

    private record IntentResult(String intent, String response, List<String> followUps) {}
}
