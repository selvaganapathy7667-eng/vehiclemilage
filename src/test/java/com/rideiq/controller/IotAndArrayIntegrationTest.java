package com.rideiq.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class IotAndArrayIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void iotAuthDuplicatePreventionSimulationAndArraySnapshotFlow() throws Exception {
        String email = "iot.rider." + System.nanoTime() + "@rideiq.test";
        MvcResult reg = mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "IoT Rider",
                                "email", email,
                                "password", "IotPass123!"))))
                .andExpect(status().isCreated())
                .andReturn();
        MockHttpSession session = (MockHttpSession) reg.getRequest().getSession(false);

        MvcResult veh = mockMvc.perform(post("/api/vehicles")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("vehicleName", "Sensor Bike"),
                                Map.entry("brand", "Proto"),
                                Map.entry("model", "E32"),
                                Map.entry("registrationNumber", "KA01IOT01"),
                                Map.entry("vehicleType", "MOTORCYCLE"),
                                Map.entry("fuelType", "PETROL"),
                                Map.entry("initialOdometer", 100),
                                Map.entry("tankCapacity", 12),
                                Map.entry("targetMileage", 42)))))
                .andExpect(status().isCreated())
                .andReturn();
        long vehicleId = objectMapper.readTree(veh.getResponse().getContentAsString()).path("data").path("vehicleId").asLong();

        // 1. Register ESP32 device
        MvcResult devRes = mockMvc.perform(post("/api/iot/devices")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vehicleId", vehicleId,
                                "deviceName", "ESP32 Lab Node",
                                "wheelCircumferenceM", 1.850))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.deviceSecret").isNotEmpty())
                .andReturn();
        JsonNode devData = objectMapper.readTree(devRes.getResponse().getContentAsString()).path("data");
        String deviceId = devData.path("deviceId").asText();
        String deviceSecret = devData.path("deviceSecret").asText();

        // 2. Unauthenticated IoT reading rejected (401)
        String sensorBody = objectMapper.writeValueAsString(Map.ofEntries(
                Map.entry("deviceId", deviceId),
                Map.entry("readingId", "r-001"),
                Map.entry("vehicleId", vehicleId),
                Map.entry("wheelRotations", 200),
                Map.entry("fuelConsumedLitres", 0.0100),
                Map.entry("speedKmph", 36.0),
                Map.entry("fuelLevelPercent", 68),
                Map.entry("source", "IOT")));

        mockMvc.perform(post("/api/iot/readings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sensorBody))
                .andExpect(status().isUnauthorized());

        // 3. Authenticated ESP32 reading succeeds & computes distance (200 * 1.85 / 1000 = 0.37 km) & mileage (37.0 km/L)
        mockMvc.perform(post("/api/iot/readings")
                        .header("X-Device-Id", deviceId)
                        .header("X-Device-Key", deviceSecret)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sensorBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.duplicate").value(false))
                .andExpect(jsonPath("$.data.reading.distanceKm").value(0.37))
                .andExpect(jsonPath("$.data.reading.calculatedMileageKmpl").value(37.0));

        // 4. Duplicate readingId is safely ignored
        mockMvc.perform(post("/api/iot/readings")
                        .header("X-Device-Id", deviceId)
                        .header("X-Device-Key", deviceSecret)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sensorBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.duplicate").value(true));

        // 5. Device status shows ONLINE
        mockMvc.perform(get("/api/iot/device-status").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].online").value(true));

        // 6. Simulation mode keeps SIMULATED isolated unless includeSimulated=true
        mockMvc.perform(post("/api/iot/simulate")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vehicleId", vehicleId,
                                "wheelRotations", 50,
                                "fuelConsumedLitres", 0.0025,
                                "speedKmph", 45.0,
                                "fuelLevelPercent", 75.0))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.label").value("SIMULATED"));

        mockMvc.perform(get("/api/iot/history").param("includeSimulated", "false").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(get("/api/iot/history").param("includeSimulated", "true").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        mockMvc.perform(delete("/api/iot/simulate").session(session).with(csrf()))
                .andExpect(status().isOk());

        // 7. Array snapshot endpoint exposes Vehicle[], Distance[], IoTReading[]
        mockMvc.perform(get("/api/arrays/snapshot").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.vehicles.size").value(1))
                .andExpect(jsonPath("$.data.vehicles.capacity").value(100))
                .andExpect(jsonPath("$.data.distances.size").value(2))
                .andExpect(jsonPath("$.data.sensorReadings.size").value(1));
    }
}
