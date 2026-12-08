package com.rideiq.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
class Phase3DashboardTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void staticPagesAndAssetsServeSuccessfully() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/register")).andExpect(status().isOk());
        mockMvc.perform(get("/app")).andExpect(status().isOk());
        mockMvc.perform(get("/css/styles.css")).andExpect(status().isOk());
        mockMvc.perform(get("/js/svg-assets.js")).andExpect(status().isOk());
        mockMvc.perform(get("/js/animations.js")).andExpect(status().isOk());
        mockMvc.perform(get("/js/app.js")).andExpect(status().isOk());
    }

    @Test
    void dashboardReflectsRealDatabaseStatsForAuthenticatedUser() throws Exception {
        mockMvc.perform(get("/api/dashboard")).andExpect(status().isUnauthorized());

        String email = "dash.rider." + System.nanoTime() + "@rideiq.test";
        MvcResult reg = mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Dash Rider",
                                "email", email,
                                "password", "DashPass123!"))))
                .andExpect(status().isCreated())
                .andReturn();
        MockHttpSession session = (MockHttpSession) reg.getRequest().getSession(false);

        // Fresh account: zero hardcoded stats
        mockMvc.perform(get("/api/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hasData").value(false))
                .andExpect(jsonPath("$.data.stats.totalVehicles").value(0));

        // Add vehicle + 2 full-tank refills
        MvcResult veh = mockMvc.perform(post("/api/vehicles")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("vehicleName", "Pulse X"),
                                Map.entry("brand", "Astra"),
                                Map.entry("model", "250"),
                                Map.entry("registrationNumber", "KA05XY4321"),
                                Map.entry("vehicleType", "MOTORCYCLE"),
                                Map.entry("fuelType", "PETROL"),
                                Map.entry("initialOdometer", 500),
                                Map.entry("tankCapacity", 13),
                                Map.entry("targetMileage", 40)))))
                .andExpect(status().isCreated())
                .andReturn();

        long vehicleId = objectMapper.readTree(veh.getResponse().getContentAsString())
                .path("data").path("vehicleId").asLong();

        mockMvc.perform(post("/api/fuel")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vehicleId", vehicleId,
                                "refillDate", "2026-11-10",
                                "odometerReading", 600,
                                "fuelQuantity", 8.0,
                                "pricePerUnit", 100.0,
                                "fullTank", true))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/fuel")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vehicleId", vehicleId,
                                "refillDate", "2026-11-20",
                                "odometerReading", 1020,
                                "fuelQuantity", 10.0,
                                "pricePerUnit", 100.0,
                                "fullTank", true))))
                .andExpect(status().isCreated());

        // Real dashboard metrics: 420 km / 10 L = 42.0 km/L, total spend = 1800
        mockMvc.perform(get("/api/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hasData").value(true))
                .andExpect(jsonPath("$.data.stats.totalVehicles").value(1))
                .andExpect(jsonPath("$.data.stats.refillCount").value(2))
                .andExpect(jsonPath("$.data.stats.totalDistanceTravelled").value(420.0))
                .andExpect(jsonPath("$.data.stats.totalFuelExpenses").value(1800.0))
                .andExpect(jsonPath("$.data.stats.averageMileage").value(42.0));
    }
}
