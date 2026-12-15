package com.smartstock.smartstock.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.smartstock.smartstock.entity.DemandForecast;
import com.smartstock.smartstock.entity.Product;
import com.smartstock.smartstock.entity.User;
import com.smartstock.smartstock.entity.Warehouse;
import com.smartstock.smartstock.repository.DemandForecastRepository;
import com.smartstock.smartstock.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DemandForecastServiceTest {
    @Mock
    private DemandForecastRepository forecastRepository;
    @Mock
    private UserRepository userRepository;

    private DemandForecastService service;

    @BeforeEach
    void setUp() {
        service = new DemandForecastService(
                forecastRepository, userRepository,
                new ObjectMapper().registerModule(new JavaTimeModule()));
    }

    @Test
    void warehouseManagerForecastsAreScopedToDatabaseAssignment() {
        Warehouse warehouse = new Warehouse();
        warehouse.setId(42L);
        User manager = User.builder()
                .email("manager@example.invalid")
                .role(User.Role.WAREHOUSE_MGR)
                .warehouse(warehouse)
                .build();
        when(userRepository.findByEmail(manager.getEmail()))
                .thenReturn(Optional.of(manager));
        when(forecastRepository.findLatestForecastsByWarehouseId(42L))
                .thenReturn(List.of());

        assertTrue(service.getCurrentForecasts(manager.getEmail()).isEmpty());

        verify(forecastRepository)
                .findLatestForecastsByWarehouseId(42L);
        verify(forecastRepository, never()).findAllByOrderByCreatedAtDesc();
    }

    @Test
    void historyEndpointAlsoUsesTheDatabaseAssignedWarehouse() {
        Warehouse warehouse = new Warehouse();
        warehouse.setId(42L);
        User manager = User.builder()
                .email("manager@example.invalid")
                .role(User.Role.WAREHOUSE_MGR)
                .warehouse(warehouse)
                .build();
        when(userRepository.findByEmail(manager.getEmail()))
                .thenReturn(Optional.of(manager));
        when(forecastRepository.findByWarehouseIdOrderByCreatedAtDesc(42L))
                .thenReturn(List.of());

        assertTrue(service.getForecasts(manager.getEmail()).isEmpty());

        verify(forecastRepository)
                .findByWarehouseIdOrderByCreatedAtDesc(42L);
        verify(forecastRepository, never()).findAllByOrderByCreatedAtDesc();
    }

    @Test
    void unassignedManagerDoesNotReceiveGlobalForecasts() {
        User manager = User.builder()
                .email("manager@example.invalid")
                .role(User.Role.WAREHOUSE_MGR)
                .build();
        when(userRepository.findByEmail(manager.getEmail()))
                .thenReturn(Optional.of(manager));

        assertTrue(service.getForecasts(manager.getEmail()).isEmpty());

        verify(forecastRepository, never()).findAllByOrderByCreatedAtDesc();
    }

    @Test
    void viewerCanReadForecastHorizonAndMethodWithoutWriting() {
        User viewer = User.builder()
                .email("viewer@example.invalid")
                .role(User.Role.VIEWER)
                .build();
        Product product = Product.builder()
                .id(7L)
                .name("Widget")
                .sku("W-7")
                .category("General")
                .unit("piece")
                .price(BigDecimal.ONE)
                .build();
        Warehouse warehouse = Warehouse.builder()
                .id(42L)
                .name("North")
                .build();
        DemandForecast forecast = DemandForecast.builder()
                .id(9L)
                .product(product)
                .warehouse(warehouse)
                .forecastNextDay(3)
                .forecastNextWeek(21)
                .forecastNextMonth(90)
                .confidenceScore(new BigDecimal("0.20"))
                .status(DemandForecast.ForecastStatus.SUCCESS)
                .modelName("Weighted moving average (last 1 days)")
                .historicalDemandJson(
                        "[{\"date\":\"2026-11-17\",\"units\":3}]")
                .dailyPredictionsJson(
                        "[{\"date\":\"2026-11-18\",\"units\":3}]")
                .accuracyComparisonJson("[]")
                .build();
        when(userRepository.findByEmail(viewer.getEmail()))
                .thenReturn(Optional.of(viewer));
        when(forecastRepository.findLatestForecastsByProductAndWarehouse())
                .thenReturn(List.of(forecast));

        var response = service.getCurrentForecasts(viewer.getEmail()).getFirst();

        assertEquals(3, response.forecastNextDay());
        assertEquals(21, response.forecastNextWeek());
        assertEquals(90, response.forecastNextMonth());
        assertEquals(1, response.historicalDaysAvailable());
        assertEquals("Weighted moving average", response.forecastMethod());
        assertTrue(response.preliminary());
        verify(forecastRepository).findLatestForecastsByProductAndWarehouse();
        verify(forecastRepository, never()).save(forecast);
    }
}
