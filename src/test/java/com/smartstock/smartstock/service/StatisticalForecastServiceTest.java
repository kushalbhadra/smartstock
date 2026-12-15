package com.smartstock.smartstock.service;

import com.smartstock.smartstock.dto.ForecastDataPoint;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StatisticalForecastServiceTest {
    private final StatisticalForecastService service =
            new StatisticalForecastService();

    @Test
    void producesConservativeForecastAcrossAvailableHistoryRanges() {
        assertForecast(1, 0.20, 7, 49, 210);
        assertForecast(7, 0.35, 7, 49, 210);
        assertForecast(15, 0.50, 7, 49, 210);
        assertForecast(30, 0.65, 7, 49, 210);
    }

    @Test
    void refusesToForecastWithoutPositiveRecordedOutboundDemand() {
        assertThrows(IllegalArgumentException.class,
                () -> service.forecastDemand(List.of(),
                        LocalDate.of(2026, 11, 18)));
        assertThrows(IllegalArgumentException.class,
                () -> service.forecastDemand(List.of(
                                new ForecastDataPoint(
                                        LocalDate.of(2026, 11, 17), 0)),
                        LocalDate.of(2026, 11, 18)));
    }

    private void assertForecast(
            int historyDays,
            double confidence,
            int dailyUnits,
            int weeklyUnits,
            int monthlyUnits) {
        List<ForecastDataPoint> history = new ArrayList<>();
        for (int day = historyDays; day > 0; day--) {
            history.add(new ForecastDataPoint(
                    LocalDate.of(2026, 11, 18).minusDays(day), 7));
        }

        GroqAiService.ForecastResult result = service.forecastDemand(
                history, LocalDate.of(2026, 11, 18));

        assertEquals(dailyUnits, result.forecastNextDay());
        assertEquals(weeklyUnits, result.forecastNextWeek());
        assertEquals(monthlyUnits, result.forecastNextMonth());
        assertEquals(BigDecimal.valueOf(confidence),
                result.confidenceScore());
        assertEquals(30, result.dailyPredictions().size());
        assertEquals("Weighted moving average (last "
                + Math.min(historyDays, 14)
                + (historyDays == 1 ? " day)" : " days)"), result.modelName());
    }
}
