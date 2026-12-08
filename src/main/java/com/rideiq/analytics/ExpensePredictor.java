package com.rideiq.analytics;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

/**
 * Statistical Fuel Expense Forecasting engine in pure Java.
 *
 * Implements:
 * - Simple Moving Average (SMA)
 * - Weighted Moving Average (WMA)
 * - Ordinary Least Squares Linear Regression (OLS)
 *
 * Uses chronological walk-forward validation to compare MAE against the SMA baseline
 * and automatically selects the lowest-error method when >= 3 months exist.
 */
@Component
public class ExpensePredictor {

    public record MonthlySpendPoint(
            String month,
            BigDecimal actualExpense,
            BigDecimal fuelConsumed
    ) {}

    public record MethodError(
            String methodName,
            BigDecimal mae,
            BigDecimal nextMonthEstimate
    ) {}

    public record PredictionResult(
            boolean sufficientData,
            String selectedMethod,
            String methodologyExplanation,
            String targetMonth,
            BigDecimal predictedExpense,
            BigDecimal predictedRangeLow,
            BigDecimal predictedRangeHigh,
            BigDecimal predictedFuelQuantity,
            BigDecimal forecastMae,
            BigDecimal activeMonthlyBudget,
            String budgetRiskStatus, // WITHIN_BUDGET, AT_RISK, LIKELY_EXCEED, NO_BUDGET_SET
            List<MonthlySpendPoint> history,
            List<MethodError> methodComparisons
    ) {}

    public PredictionResult forecast(List<MonthlySpendPoint> chronologicalMonths, BigDecimal activeMonthlyBudget) {
        if (chronologicalMonths == null || chronologicalMonths.size() < 3) {
            return new PredictionResult(
                    false,
                    "INSUFFICIENT_DATA",
                    "At least 3 distinct calendar months of fuel expense records are required to build a statistical forecast and measure error.",
                    YearMonth.now().plusMonths(1).toString(),
                    null, null, null, null, null,
                    activeMonthlyBudget,
                    "NO_BUDGET_SET",
                    chronologicalMonths != null ? chronologicalMonths : List.of(),
                    List.of()
            );
        }

        List<Double> values = chronologicalMonths.stream()
                .map(p -> p.actualExpense().doubleValue())
                .toList();
        List<Double> quantities = chronologicalMonths.stream()
                .map(p -> p.fuelConsumed().doubleValue())
                .toList();

        // Chronological walk-forward error from index 2 onwards
        double smaErrSum = 0.0;
        double wmaErrSum = 0.0;
        double regErrSum = 0.0;
        int evalCount = 0;

        for (int i = 2; i < values.size(); i++) {
            List<Double> prefix = values.subList(0, i);
            double actual = values.get(i);
            smaErrSum += Math.abs(actual - simpleMovingAverage(prefix, 3));
            wmaErrSum += Math.abs(actual - weightedMovingAverage(prefix, 3));
            regErrSum += Math.abs(actual - linearRegressionNext(prefix));
            evalCount++;
        }

        double smaMae = evalCount > 0 ? smaErrSum / evalCount : 0.0;
        double wmaMae = evalCount > 0 ? wmaErrSum / evalCount : 0.0;
        double regMae = evalCount > 0 ? regErrSum / evalCount : 0.0;

        double smaNext = Math.max(0.0, simpleMovingAverage(values, 3));
        double wmaNext = Math.max(0.0, weightedMovingAverage(values, 3));
        double regNext = Math.max(0.0, linearRegressionNext(values));

        List<MethodError> comparisons = List.of(
                new MethodError("Moving Average (3M)", bd2(smaMae), bd2(smaNext)),
                new MethodError("Weighted Moving Average", bd2(wmaMae), bd2(wmaNext)),
                new MethodError("Linear Regression (OLS)", bd2(regMae), bd2(regNext))
        );

        String bestMethod = "Moving Average (3M)";
        double bestPred = smaNext;
        double bestMae = smaMae;

        if (wmaMae < bestMae) {
            bestMethod = "Weighted Moving Average";
            bestPred = wmaNext;
            bestMae = wmaMae;
        }
        if (regMae < bestMae) {
            bestMethod = "Linear Regression (OLS)";
            bestPred = regNext;
            bestMae = regMae;
        }

        double predictedFuel = Math.max(0.0, weightedMovingAverage(quantities, 3));
        double margin = Math.max(bestMae, bestPred * 0.08);
        double low = Math.max(0.0, bestPred - margin);
        double high = bestPred + margin;

        String budgetRisk = "NO_BUDGET_SET";
        if (activeMonthlyBudget != null && activeMonthlyBudget.compareTo(BigDecimal.ZERO) > 0) {
            double b = activeMonthlyBudget.doubleValue();
            if (bestPred > b) budgetRisk = "LIKELY_EXCEED";
            else if (bestPred >= b * 0.85) budgetRisk = "AT_RISK";
            else budgetRisk = "WITHIN_BUDGET";
        }

        YearMonth lastYm = YearMonth.parse(chronologicalMonths.get(chronologicalMonths.size() - 1).month());
        String targetMonth = lastYm.plusMonths(1).toString();

        String explanation = String.format(
                "Evaluated Moving Average (MAE ₹%.2f), Weighted Moving Average (MAE ₹%.2f), and Linear Regression (MAE ₹%.2f) using chronological walk-forward validation over %d months. Selected %s for lowest historical error.",
                smaMae, wmaMae, regMae, chronologicalMonths.size(), bestMethod);

        return new PredictionResult(
                true,
                bestMethod,
                explanation,
                targetMonth,
                bd2(bestPred),
                bd2(low),
                bd2(high),
                BigDecimal.valueOf(predictedFuel).setScale(2, RoundingMode.HALF_UP),
                bd2(bestMae),
                activeMonthlyBudget,
                budgetRisk,
                chronologicalMonths,
                comparisons
        );
    }

    private double simpleMovingAverage(List<Double> series, int window) {
        int start = Math.max(0, series.size() - window);
        double sum = 0.0;
        for (int i = start; i < series.size(); i++) sum += series.get(i);
        return sum / (series.size() - start);
    }

    private double weightedMovingAverage(List<Double> series, int window) {
        int start = Math.max(0, series.size() - window);
        double weightedSum = 0.0;
        double weightTotal = 0.0;
        int w = 1;
        for (int i = start; i < series.size(); i++) {
            weightedSum += series.get(i) * w;
            weightTotal += w;
            w++;
        }
        return weightTotal > 0 ? weightedSum / weightTotal : 0.0;
    }

    private double linearRegressionNext(List<Double> series) {
        int n = series.size();
        if (n < 2) return series.isEmpty() ? 0.0 : series.get(0);
        double sumX = 0, sumY = 0, sumXY = 0, sumX2 = 0;
        for (int i = 0; i < n; i++) {
            double x = i + 1.0;
            double y = series.get(i);
            sumX += x;
            sumY += y;
            sumXY += x * y;
            sumX2 += x * x;
        }
        double denom = (n * sumX2) - (sumX * sumX);
        if (Math.abs(denom) < 1e-9) {
            return sumY / n;
        }
        double slope = ((n * sumXY) - (sumX * sumY)) / denom;
        double intercept = (sumY - slope * sumX) / n;
        return intercept + slope * (n + 1.0);
    }

    private BigDecimal bd2(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP);
    }
}
