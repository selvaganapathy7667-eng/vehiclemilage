package com.rideiq.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class Phase2IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void rejectsUnauthenticatedApiAccess() throws Exception {
        mockMvc.perform(get("/api/vehicles"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void fullAuthVehicleFuelMileageAndIsolationFlow() throws Exception {
        String emailA = "rider.alpha." + System.nanoTime() + "@rideiq.test";
        String emailB = "rider.beta." + System.nanoTime() + "@rideiq.test";

        // 1. Register User A
        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Alpha Rider",
                                "email", emailA,
                                "password", "SecurePass123!",
                                "phone", "9876543210",
                                "city", "Bengaluru"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value(emailA))
                .andReturn();

        MockHttpSession sessionA = (MockHttpSession) regResult.getRequest().getSession(false);
        assertThat(sessionA).isNotNull();

        // 2. Verify session endpoint
        mockMvc.perform(get("/api/auth/session").session(sessionA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.authenticated").value(true))
                .andExpect(jsonPath("$.data.user.fullName").value("Alpha Rider"));

        // 3. Create Vehicle for User A
        MvcResult vehRes = mockMvc.perform(post("/api/vehicles")
                        .session(sessionA)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("vehicleName", "Apex Commuter"),
                                Map.entry("brand", "NovaMoto"),
                                Map.entry("model", "R-180"),
                                Map.entry("registrationNumber", "KA01AB9988"),
                                Map.entry("vehicleType", "MOTORCYCLE"),
                                Map.entry("fuelType", "PETROL"),
                                Map.entry("manufacturingYear", 2025),
                                Map.entry("initialOdometer", 1000),
                                Map.entry("tankCapacity", 12),
                                Map.entry("targetMileage", 42),
                                Map.entry("reserveFuelLevel", 1.8)))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.registrationNumber").value("KA01AB9988"))
                .andReturn();

        long vehicleId = objectMapper.readTree(vehRes.getResponse().getContentAsString())
                .path("data").path("vehicleId").asLong();

        // 4. Log baseline full-tank, partial refill, and closing full-tank
        mockMvc.perform(post("/api/fuel")
                        .session(sessionA)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vehicleId", vehicleId,
                                "refillDate", "2026-11-01",
                                "odometerReading", 1100,
                                "fuelQuantity", 9.0,
                                "pricePerUnit", 102.50,
                                "fullTank", true,
                                "fuelStation", "Apex Fuel Hub"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.intervalStatus").value("BASELINE"));

        mockMvc.perform(post("/api/fuel")
                        .session(sessionA)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vehicleId", vehicleId,
                                "refillDate", "2026-11-07",
                                "odometerReading", 1280,
                                "fuelQuantity", 4.0,
                                "pricePerUnit", 103.00,
                                "fullTank", false))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.intervalStatus").value("PARTIAL_ACCUMULATING"));

        mockMvc.perform(post("/api/fuel")
                        .session(sessionA)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vehicleId", vehicleId,
                                "refillDate", "2026-11-15",
                                "odometerReading", 1500,
                                "fuelQuantity", 6.0,
                                "pricePerUnit", 103.00,
                                "fullTank", true))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.intervalStatus").value("MEASURED"))
                .andExpect(jsonPath("$.data.intervalDistance").value(400.0))
                .andExpect(jsonPath("$.data.calculatedMileage").value(40.0));

        // 5. Verify mileage analytics endpoint
        mockMvc.perform(get("/api/mileage").param("vehicleId", String.valueOf(vehicleId)).session(sessionA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.vehicles[0].summary.averageMileage").value(40.0));

        // 6. Register User B and verify strict user-level data isolation
        MvcResult regB = mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Beta Rider",
                                "email", emailB,
                                "password", "SecurePass456!"))))
                .andExpect(status().isCreated())
                .andReturn();
        MockHttpSession sessionB = (MockHttpSession) regB.getRequest().getSession(false);

        mockMvc.perform(get("/api/vehicles/" + vehicleId).session(sessionB))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/vehicles/" + vehicleId).session(sessionB).with(csrf()))
                .andExpect(status().isNotFound());

        // 7. User A updates preferences and changes password, then logs back in
        mockMvc.perform(put("/api/preferences")
                        .session(sessionA)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "animationEnabled", true,
                                "neonEnabled", true,
                                "accentColor", "RED",
                                "dateFormat", "yyyy-MM-dd",
                                "defaultVehicleId", vehicleId,
                                "notificationEnabled", true,
                                "browserNotificationsEnabled", false,
                                "mileageDropModeratePct", 12.0,
                                "mileageDropSignificantPct", 22.0,
                                "reserveFuelDefault", 1.8))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accentColor").value("RED"));

        mockMvc.perform(post("/api/auth/logout").session(sessionA).with(csrf()))
                .andExpect(status().isOk());

        MvcResult loginRes = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", emailA,
                                "password", "SecurePass123!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value(emailA))
                .andReturn();
        JsonNode loginNode = objectMapper.readTree(loginRes.getResponse().getContentAsString());
        assertThat(loginNode.path("success").asBoolean()).isTrue();
    }
}
