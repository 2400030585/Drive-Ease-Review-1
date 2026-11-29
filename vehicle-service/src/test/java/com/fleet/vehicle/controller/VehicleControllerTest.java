package com.fleet.vehicle.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fleet.vehicle.entity.Vehicle;
import com.fleet.vehicle.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class VehicleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private VehicleRepository repository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
    }

    @Test
    @DisplayName("POST /api/vehicles - Should add a new vehicle with default telematics and status")
    void shouldAddVehicle() throws Exception {
        Vehicle vehicle = new Vehicle();
        vehicle.setRegistrationNumber("DL-01-XX-9999");
        vehicle.setModel("Hyundai Ioniq 5");
        vehicle.setCategory("ELECTRIC");
        vehicle.setDailyRate(95.0);

        mockMvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(vehicle)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registrationNumber").value("DL-01-XX-9999"))
                .andExpect(jsonPath("$.status").value("AVAILABLE"))
                .andExpect(jsonPath("$.fuelLevel").value(100));

        assertThat(repository.findByRegistrationNumber("DL-01-XX-9999")).isPresent();
    }

    @Test
    @DisplayName("POST /api/vehicles - Should reject duplicate registration number")
    void shouldRejectDuplicateRegistration() throws Exception {
        Vehicle v1 = new Vehicle(null, "MH-02-AA-1111", "Mahindra Thar", "SUV", "AVAILABLE");
        repository.save(v1);

        Vehicle v2 = new Vehicle(null, "MH-02-AA-1111", "Mahindra Thar", "SUV", "AVAILABLE");

        mockMvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(v2)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Vehicle with registration number MH-02-AA-1111 already exists"));
    }

    @Test
    @DisplayName("Complete CRUD and telematics operations for Vehicle")
    void shouldPerformCompleteVehicleCrud() throws Exception {
        // 1. Create
        Vehicle vehicle = new Vehicle(null, "AP-09-CC-7777", "Ford Transit", "VAN", "AVAILABLE", 80.0, 15000.0, 90, "Central Depot", null);
        String res = mockMvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(vehicle)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Long id = objectMapper.readTree(res).get("id").asLong();

        // 2. Read all and Available
        mockMvc.perform(get("/api/vehicles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].model").value("Ford Transit"));

        mockMvc.perform(get("/api/vehicles/available"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("AVAILABLE"));

        // 3. Read by ID
        mockMvc.perform(get("/api/vehicles/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registrationNumber").value("AP-09-CC-7777"));

        // 4. Update status
        mockMvc.perform(put("/api/vehicles/" + id + "/status?status=MAINTENANCE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("MAINTENANCE"));

        // Verify available returns empty now
        mockMvc.perform(get("/api/vehicles/available"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        // 5. Update telematics
        mockMvc.perform(put("/api/vehicles/" + id + "/telematics?mileage=15250.0&fuelLevel=85&location=North Terminal"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mileage").value(15250.0))
                .andExpect(jsonPath("$.fuelLevel").value(85))
                .andExpect(jsonPath("$.location").value("North Terminal"));

        // 6. Delete
        mockMvc.perform(delete("/api/vehicles/" + id))
                .andExpect(status().isOk())
                .andExpect(content().string("Vehicle deleted successfully"));

        mockMvc.perform(get("/api/vehicles/" + id))
                .andExpect(status().isNotFound());
    }
}
