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

@SpringBootTest
@AutoConfigureMockMvc
class Phase5IntelTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void analyticsAssistantReceiptsNotificationsAndReportsWorkEndToEnd() throws Exception {
        String email = "phase5.rider." + System.nanoTime() + "@rideiq.test";
        MvcResult reg = mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Phase5 Rider",
                                "email", email,
                                "password", "Phase5Pass123!"))))
                .andExpect(status().isCreated())
                .andReturn();
        MockHttpSession session = (MockHttpSession) reg.getRequest().getSession(false);

        MvcResult veh = mockMvc.perform(post("/api/vehicles")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("vehicleName", "Intel 250"),
                                Map.entry("brand", "Aether"),
                                Map.entry("model", "S250"),
                                Map.entry("registrationNumber", "DL01ZZ7777"),
                                Map.entry("vehicleType", "MOTORCYCLE"),
                                Map.entry("fuelType", "PETROL"),
                                Map.entry("initialOdometer", 1000),
                                Map.entry("tankCapacity", 14),
                                Map.entry("targetMileage", 45)))))
                .andExpect(status().isCreated())
                .andReturn();
        long vehicleId = objectMapper.readTree(veh.getResponse().getContentAsString()).path("data").path("vehicleId").asLong();

        // Log refills across 3 months (with a steep mileage drop in the final interval to trigger drop alert!)
        logFuel(session, vehicleId, "2026-09-05", 1100, 10.0, 100.0); // baseline (10 L)
        logFuel(session, vehicleId, "2026-10-10", 1550, 10.0, 102.0); // 450/10 = 45.0 km/L
        logFuel(session, vehicleId, "2026-11-12", 2000, 10.0, 104.0); // 450/10 = 45.0 km/L
        logFuel(session, vehicleId, "2026-12-01", 2300, 10.0, 105.0); // 300/10 = 30.0 km/L (>33% drop!)

        // 1. Analytics: Efficiency, Mileage Drop, Prediction, Emissions (40 L * 2.31 = 92.40 kg CO2)
        mockMvc.perform(get("/api/analytics/efficiency").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fleetAverageScore").isNumber());

        mockMvc.perform(get("/api/analytics/mileage-drops").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.vehicles[0].dropAssessment.severity").value("SIGNIFICANT_DROP"));

        mockMvc.perform(get("/api/analytics/prediction").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.predictedExpense").isNumber());

        mockMvc.perform(get("/api/analytics/emissions").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalEstimatedCo2Kg").value(92.4));

        // 2. Assistant: Ask & History & Clear
        mockMvc.perform(post("/api/assistant/ask")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("message", "What is my average mileage?"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.intent").isNotEmpty())
                .andExpect(jsonPath("$.data.response").isNotEmpty());

        mockMvc.perform(get("/api/assistant/history").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(delete("/api/assistant/history").session(session).with(csrf()))
                .andExpect(status().isOk());

        // 3. Receipt OCR Scan + SHA-256 duplicate detection
        byte[] validPngHeader = new byte[] {
                (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
                0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
        };
        MockMultipartFile receiptImg = new MockMultipartFile("file", "pump_bill.png", "image/png", validPngHeader);
        String ocrText = "IndianOil Fuel Station\nDate: 2026-12-01\nQTY: 8.500\nRATE: 102.00\nTOTAL: 867.00";

        mockMvc.perform(multipart("/api/receipts/scan")
                        .file(receiptImg)
                        .param("vehicleId", String.valueOf(vehicleId))
                        .param("extractedText", ocrText)
                        .session(session)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.receipt.extractedStation").value("IndianOil"))
                .andExpect(jsonPath("$.data.receipt.extractedTotal").value(867.0))
                .andExpect(jsonPath("$.data.duplicateReceiptWarning").value(false));

        // Second upload of same bytes triggers duplicateReceiptWarning = true
        mockMvc.perform(multipart("/api/receipts/scan")
                        .file(receiptImg)
                        .param("vehicleId", String.valueOf(vehicleId))
                        .param("extractedText", ocrText)
                        .session(session)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.duplicateReceiptWarning").value(true));

        // 4. Notifications (should include WELCOME, VEHICLE_ADDED, FUEL_SAVED, MILEAGE_DROP)
        mockMvc.perform(get("/api/notifications").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").isNumber())
                .andExpect(jsonPath("$.data.unreadCount").value(org.hamcrest.Matchers.greaterThan(0)));

        mockMvc.perform(post("/api/notifications/read-all").session(session).with(csrf()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/notifications").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(0));

        // 5. Reports JSON + CSV export
        mockMvc.perform(get("/api/reports").param("type", "carbon-emissions").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Carbon Emission Estimates Report"))
                .andExpect(jsonPath("$.data.rows[0][6]").value("92.40"));

        MvcResult csvRes = mockMvc.perform(get("/api/reports/csv").param("type", "fuel-history").session(session))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("rideiq-fuel-history.csv")))
                .andReturn();
        assertThat(csvRes.getResponse().getContentAsString()).contains("Intel 250");
    }

    private void logFuel(MockHttpSession session, long vehicleId, String date, double odo, double qty, double price) throws Exception {
        mockMvc.perform(post("/api/fuel")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vehicleId", vehicleId,
                                "refillDate", date,
                                "odometerReading", odo,
                                "fuelQuantity", qty,
                                "pricePerUnit", price,
                                "fullTank", true))))
                .andExpect(status().isCreated());
    }
}
