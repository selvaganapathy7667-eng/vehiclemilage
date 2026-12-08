package com.rideiq.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rideiq.util.CsvExportUtil;

@SpringBootTest
@AutoConfigureMockMvc
class Phase6SecurityAndEdgeCasesTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void csvExportNeutralizesSpreadsheetFormulaInjection() {
        String csv = CsvExportUtil.toCsv(
                List.of("Station", "Notes"),
                List.of(List.of("=CMD|' /C calc'!A0", "+100"), List.of("@SUM(A1)", "-50")));
        assertThat(csv).contains("\"'=CMD|' /C calc'!A0\"");
        assertThat(csv).contains("\"'+100\"");
        assertThat(csv).contains("\"'@SUM(A1)\"");
        assertThat(csv).contains("\"'-50\"");
    }

    @Test
    void enforcesRateLimitingSecurityHeadersInvalidUploadsOdometerOrderAndAccountDelete() throws Exception {
        String email = "sec.rider." + System.nanoTime() + "@rideiq.test";
        MvcResult reg = mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Security Rider",
                                "email", email,
                                "password", "SecPass123!"))))
                .andExpect(status().isCreated())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "SAMEORIGIN"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) reg.getRequest().getSession(false);

        // 1. Invalid image magic bytes rejected on receipt upload
        MockMultipartFile fakePng = new MockMultipartFile("file", "fake.png", "image/png", "not-a-real-png".getBytes());
        mockMvc.perform(multipart("/api/receipts/scan")
                        .file(fakePng)
                        .session(session)
                        .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        // 2. Vehicle + odometer ordering validation
        MvcResult veh = mockMvc.perform(post("/api/vehicles")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("vehicleName", "Guard 150"),
                                Map.entry("brand", "Shield"),
                                Map.entry("model", "G150"),
                                Map.entry("registrationNumber", "KA09SEC01"),
                                Map.entry("vehicleType", "MOTORCYCLE"),
                                Map.entry("fuelType", "PETROL"),
                                Map.entry("initialOdometer", 2000),
                                Map.entry("tankCapacity", 12),
                                Map.entry("targetMileage", 45)))))
                .andExpect(status().isCreated())
                .andReturn();
        long vehicleId = objectMapper.readTree(veh.getResponse().getContentAsString()).path("data").path("vehicleId").asLong();

        // Lower than initial odometer (2000) -> 400
        mockMvc.perform(post("/api/fuel")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vehicleId", vehicleId,
                                "refillDate", "2026-12-01",
                                "odometerReading", 1500,
                                "fuelQuantity", 5.0,
                                "pricePerUnit", 100.0,
                                "fullTank", true))))
                .andExpect(status().isBadRequest());

        // 3. Delete account requires DELETE confirmation & password, then invalidates session
        mockMvc.perform(delete("/api/profile")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "password", "SecPass123!",
                                "confirmation", "DELETE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(get("/api/vehicles").session(session))
                .andExpect(status().isUnauthorized());

        // 4. Rate limiter triggers 429 after 5 failed login attempts
        String bruteEmail = "brute." + System.nanoTime() + "@rideiq.test";
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "email", bruteEmail,
                                    "password", "WrongPass123!"))))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", bruteEmail,
                                "password", "WrongPass123!"))))
                .andExpect(status().isTooManyRequests());
    }
}
