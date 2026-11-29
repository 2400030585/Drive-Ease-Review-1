package com.fleet.booking.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fleet.booking.client.VehicleClient;
import com.fleet.booking.dto.VehicleResponse;
import com.fleet.booking.entity.Booking;
import com.fleet.booking.repository.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class BookingWorkflowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BookingRepository repository;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private VehicleClient vehicleClient;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
    }

    private VehicleResponse createMockVehicle(Long id, String status, Double dailyRate) {
        VehicleResponse response = new VehicleResponse();
        response.setId(id);
        response.setRegistrationNumber("REG-" + id);
        response.setModel("Sedan Prime");
        response.setCategory("SEDAN");
        response.setStatus(status);
        response.setDailyRate(dailyRate);
        return response;
    }

    @Test
    @DisplayName("Complete Rental Lifecycle: Booking -> Overlap Prevention -> Return -> Availability")
    void testFullBookingWorkflow() throws Exception {
        Long vehicleId = 101L;
        Long userId = 1L;
        LocalDate startDate = LocalDate.now().plusDays(2);
        LocalDate endDate = LocalDate.now().plusDays(5); // 4 days duration

        // Mock Vehicle Service returning AVAILABLE vehicle with 70.0 dailyRate
        Mockito.when(vehicleClient.getVehicle(vehicleId))
                .thenReturn(createMockVehicle(vehicleId, "AVAILABLE", 70.0));
        Mockito.when(vehicleClient.updateStatus(eq(vehicleId), anyString()))
                .thenReturn(createMockVehicle(vehicleId, "BOOKED", 70.0));

        // 1. Successfully create booking
        Booking booking = new Booking();
        booking.setUserId(userId);
        booking.setVehicleId(vehicleId);
        booking.setStartDate(startDate);
        booking.setEndDate(endDate);
        booking.setPickupLocation("Airport Station");

        String bookingJson = mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(booking)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.totalCost").value(280.0)) // 4 days * 70.0 = 280.0
                .andReturn().getResponse().getContentAsString();

        Long bookingId = objectMapper.readTree(bookingJson).get("id").asLong();

        // Verify vehicle status was updated to BOOKED
        Mockito.verify(vehicleClient).updateStatus(vehicleId, "BOOKED");

        // 2. Prevent overlapping booking for the same vehicle
        Booking overlappingBooking = new Booking();
        overlappingBooking.setUserId(2L);
        overlappingBooking.setVehicleId(vehicleId);
        overlappingBooking.setStartDate(startDate.plusDays(1));
        overlappingBooking.setEndDate(endDate.plusDays(2));

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(overlappingBooking)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Vehicle already booked for these dates"));

        // 3. Return vehicle lifecycle
        Mockito.when(vehicleClient.updateStatus(eq(vehicleId), eq("AVAILABLE")))
                .thenReturn(createMockVehicle(vehicleId, "AVAILABLE", 70.0));

        mockMvc.perform(put("/api/bookings/" + bookingId + "/return"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETURNED"))
                .andExpect(jsonPath("$.returnedDate").isNotEmpty());

        // Verify vehicle status was updated back to AVAILABLE
        Mockito.verify(vehicleClient).updateStatus(vehicleId, "AVAILABLE");

        // Verify double return is rejected
        mockMvc.perform(put("/api/bookings/" + bookingId + "/return"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Booking has already been returned"));
    }

    @Test
    @DisplayName("Should reject booking when end date is before start date")
    void shouldRejectInvalidDateOrder() throws Exception {
        Booking booking = new Booking();
        booking.setUserId(1L);
        booking.setVehicleId(202L);
        booking.setStartDate(LocalDate.now().plusDays(5));
        booking.setEndDate(LocalDate.now().plusDays(2));

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(booking)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("End date cannot be before start date"));
    }

    @Test
    @DisplayName("Should cancel booking and release vehicle to AVAILABLE")
    void shouldCancelBookingSuccessfully() throws Exception {
        Long vehicleId = 303L;
        Mockito.when(vehicleClient.getVehicle(vehicleId))
                .thenReturn(createMockVehicle(vehicleId, "AVAILABLE", 50.0));

        Booking booking = new Booking(null, 1L, vehicleId, LocalDate.now().plusDays(10), LocalDate.now().plusDays(12), "CONFIRMED");
        Booking saved = repository.save(booking);

        mockMvc.perform(put("/api/bookings/" + saved.getId() + "/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        Mockito.verify(vehicleClient).updateStatus(vehicleId, "AVAILABLE");
    }

    @Test
    @DisplayName("Should delete booking and delete record")
    void shouldDeleteBooking() throws Exception {
        Booking booking = new Booking(null, 1L, 404L, LocalDate.now().plusDays(15), LocalDate.now().plusDays(16), "CONFIRMED");
        Booking saved = repository.save(booking);

        mockMvc.perform(delete("/api/bookings/" + saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Booking deleted successfully"));

        assertThat(repository.findById(saved.getId())).isEmpty();
    }
}
