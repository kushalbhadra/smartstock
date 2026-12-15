package com.smartstock.smartstock.service;

import com.smartstock.smartstock.dto.ForecastDataPoint;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class StatisticalForecastService {
    private static final int FORECAST_HORIZON_DAYS = 30;
    private static final int WEEK_HORIZON_DAYS = 7;
    private static final int MAXIMUM_BASELINE_DAYS = 14;

    public GroqAiService.ForecastResult forecastDemand(
            List<ForecastDataPoint> historicalDemand,
            LocalDate forecastStartDate) {
        List<ForecastDataPoint> usableHistory = historicalDemand.stream()
                .filter(point -> point.units() >= 0)
                .toList();
        if (usableHistory.isEmpty()
                || usableHistory.stream().noneMatch(point -> point.units() > 0)) {
            throw new IllegalArgumentException(
                    "A statistical forecast requires recorded outbound demand.");
        }

        int sampleSize = Math.min(
                usableHistory.size(), MAXIMUM_BASELINE_DAYS);
        List<ForecastDataPoint> recentHistory =
                usableHistory.subList(usableHistory.size() - sampleSize,
                        usableHistory.size());
        long weightedUnits = 0;
        long totalWeight = 0;
        for (int index = 0; index < recentHistory.size(); index++) {
            long weight = index + 1L;
            weightedUnits += recentHistory.get(index).units() * weight;
            totalWeight += weight;
        }

        int dailyDemand = Math.toIntExact(
                Math.round((double) weightedUnits / totalWeight));
        List<ForecastDataPoint> predictions =
                new ArrayList<>(FORECAST_HORIZON_DAYS);
        int nextWeek = 0;
        int nextMonth = 0;
        for (int day = 0; day < FORECAST_HORIZON_DAYS; day++) {
            predictions.add(new ForecastDataPoint(
                    forecastStartDate.plusDays(day), dailyDemand));
            nextMonth = Math.addExact(nextMonth, dailyDemand);
            if (day < WEEK_HORIZON_DAYS) {
                nextWeek = Math.addExact(nextWeek, dailyDemand);
            }
        }

        int availableDays = usableHistory.size();
        BigDecimal confidence = BigDecimal.valueOf(
                availableDays < 7 ? 0.20
                        : availableDays < 14 ? 0.35
                        : availableDays < 30 ? 0.50 : 0.65);
        String method = "Weighted moving average (last "
                + sampleSize + (sampleSize == 1 ? " day)" : " days)");

        return new GroqAiService.ForecastResult(
                List.copyOf(predictions),
                dailyDemand,
                nextWeek,
                nextMonth,
                confidence,
                false,
                "Preliminary estimate based on a recency-weighted average "
                        + "of recorded daily outbound demand.",
                0,
                method);
    }
}
