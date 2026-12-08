package com.rideiq.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class Phase4ToolsTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void tripRangeMaintenanceBudgetAndFuelPriceFlowsWorkEndToEnd() throws Exception {
        String email = "phase4.rider." + System.nanoTime() + "@rideiq.test";
        MvcResult reg = mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Phase4 Rider",
                                "email", email,
                                "password", "Phase4Pass123!"))))
                .andExpect(status().isCreated())
                .andReturn();
        MockHttpSession session = (MockHttpSession) reg.getRequest().getSession(false);

        MvcResult veh = mockMvc.perform(post("/api/vehicles")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("vehicleName", "Tourer 300"),
                                Map.entry("brand", "Velo"),
                                Map.entry("model", "T300"),
                                Map.entry("registrationNumber", "MH12PQ1111"),
                                Map.entry("vehicleType", "MOTORCYCLE"),
                                Map.entry("fuelType", "PETROL"),
                                Map.entry("initialOdometer", 1000),
                                Map.entry("tankCapacity", 15),
                                Map.entry("targetMileage", 35),
                                Map.entry("reserveFuelLevel", 2.0)))))
                .andExpect(status().isCreated())
                .andReturn();
        long vehicleId = objectMapper.readTree(veh.getResponse().getContentAsString())
                .path("data").path("vehicleId").asLong();

        // Log two refills at two stations this month so price comparison & current-month budget have real data
        LocalDate now = LocalDate.now();
        LocalDate firstRefillDate = now.getDayOfMonth() > 1 ? now.minusDays(1) : now;
        mockMvc.perform(post("/api/fuel")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vehicleId", vehicleId,
                                "refillDate", firstRefillDate.toString(),
                                "odometerReading", 1200,
                                "fuelQuantity", 10.0,
                                "pricePerUnit", 100.0,
                                "fullTank", true,
                                "fuelStation", "Alpha Pump",
                                "stationLocation", "Central"))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/fuel")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vehicleId", vehicleId,
                                "refillDate", now.toString(),
                                "odometerReading", 1600,
                                "fuelQuantity", 10.0,
                                "pricePerUnit", 106.0,
                                "fullTank", true,
                                "fuelStation", "Beta Pump",
                                "stationLocation", "North"))))
                .andExpect(status().isCreated());

        // 1. Trip Calculator (40 km/L measured -> 200 km roundTrip = 400 km -> 10 L * 100 + 150 toll + 50 parking = 1200 / 2 = 600)
        MvcResult tripRes = mockMvc.perform(post("/api/trips/calculate")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("vehicleId", vehicleId),
                                Map.entry("tripName", "Hill Loop"),
                                Map.entry("distance", 200),
                                Map.entry("roundTrip", true),
                                Map.entry("fuelPrice", 100),
                                Map.entry("passengerCount", 2),
                                Map.entry("tollCost", 150),
                                Map.entry("parkingCost", 50),
                                Map.entry("saveEstimate", true)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalDistance").value(400.0))
                .andExpect(jsonPath("$.data.mileageSource").value("HISTORICAL_AVERAGE"))
                .andExpect(jsonPath("$.data.fuelRequired").value(10.0))
                .andExpect(jsonPath("$.data.totalTripCost").value(1200.0))
                .andExpect(jsonPath("$.data.costPerPerson").value(600.0))
                .andReturn();

        long tripId = objectMapper.readTree(tripRes.getResponse().getContentAsString()).path("data").path("tripId").asLong();
        mockMvc.perform(get("/api/trips").session(session)).andExpect(status().isOk()).andExpect(jsonPath("$.data[0].tripId").value(tripId));
        mockMvc.perform(delete("/api/trips/" + tripId).session(session).with(csrf())).andExpect(status().isOk());

        // 2. Fuel Range Estimator (5 L remaining - 2 L reserve = 3 L usable * 40 km/L = 120 km)
        mockMvc.perform(post("/api/range/estimate")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vehicleId", vehicleId,
                                "remainingFuel", 5.0))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.usableFuelAfterReserve").value(3.0))
                .andExpect(jsonPath("$.data.estimatedUsableRangeKm").value(120.0))
                .andExpect(jsonPath("$.data.estimatedTotalRangeKm").value(200.0));

        // 3. Maintenance schedule + record + complete
        mockMvc.perform(post("/api/maintenance/schedules")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vehicleId", vehicleId,
                                "maintenanceType", "Oil Change",
                                "intervalDays", 90,
                                "intervalKm", 3000,
                                "enabled", true))))
                .andExpect(status().isOk());

        MvcResult maintRes = mockMvc.perform(post("/api/maintenance")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vehicleId", vehicleId,
                                "maintenanceType", "Oil Change",
                                "serviceDate", now.toString(),
                                "serviceOdometer", 1600,
                                "maintenanceCost", 850,
                                "status", "UPCOMING"))))
                .andExpect(status().isCreated())
                .andReturn();
        long maintId = objectMapper.readTree(maintRes.getResponse().getContentAsString()).path("data").path("maintenanceId").asLong();

        mockMvc.perform(post("/api/maintenance/" + maintId + "/complete").session(session).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        mockMvc.perform(get("/api/maintenance").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records.length()").value(2));

        // 4. Budget (total spent this month = 1000 + 1060 = 2060; budget = 2000 -> EXCEEDED)
        mockMvc.perform(post("/api/budgets")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "budgetMonth", now.getMonthValue(),
                                "budgetYear", now.getYear(),
                                "budgetAmount", 2000))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/budgets").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activeBudgets[0].amountSpent").value(2060.0))
                .andExpect(jsonPath("$.data.activeBudgets[0].alertLevel").value("EXCEEDED"));

        // 5. Historical Fuel Price Comparison (Alpha Pump 100 vs Beta Pump 106 -> savings per 10 = 60)
        mockMvc.perform(get("/api/fuel-prices").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cheapestStation.stationName").value("Alpha Pump"))
                .andExpect(jsonPath("$.data.mostExpensiveStation.stationName").value("Beta Pump"))
                .andExpect(jsonPath("$.data.potentialSavingsPer10Units").value(60.0));
    }
}
