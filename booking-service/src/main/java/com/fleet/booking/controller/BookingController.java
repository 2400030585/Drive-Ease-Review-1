package com.fleet.booking.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.fleet.booking.client.VehicleClient;
import com.fleet.booking.dto.VehicleResponse;
import com.fleet.booking.entity.Booking;
import com.fleet.booking.repository.BookingRepository;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingRepository repository;
    private final VehicleClient vehicleClient;

    public BookingController(
            BookingRepository repository,
            VehicleClient vehicleClient) {

        this.repository = repository;
        this.vehicleClient = vehicleClient;
    }

    @PostMapping
    public ResponseEntity<?> createBooking(
            @RequestBody Booking booking) {

        if (booking.getUserId() == null) {
            return ResponseEntity.badRequest()
                    .body("User ID is required");
        }

        if (booking.getVehicleId() == null) {
            return ResponseEntity.badRequest()
                    .body("Vehicle ID is required");
        }

        // Check dates
        if (booking.getStartDate() == null ||
            booking.getEndDate() == null) {

            return ResponseEntity.badRequest()
                    .body("Start date and end date are required");
        }

        // Check date order
        if (booking.getEndDate().isBefore(booking.getStartDate())) {

            return ResponseEntity.badRequest()
                    .body("End date cannot be before start date");
        }

        // Get vehicle from vehicle-service
        VehicleResponse vehicle;

        try {
            vehicle = vehicleClient.getVehicle(booking.getVehicleId());
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body("Vehicle does not exist or vehicle service is unavailable");
        }

        // Check vehicle availability
        if (vehicle == null || !"AVAILABLE".equalsIgnoreCase(vehicle.getStatus())) {
            return ResponseEntity.badRequest()
                    .body("Vehicle is not available");
        }

        // Check whether vehicle is already booked
        boolean overlap = repository
                .existsByVehicleIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        booking.getVehicleId(),
                        "CONFIRMED",
                        booking.getEndDate(),
                        booking.getStartDate()
                );

        if (overlap) {
            return ResponseEntity.badRequest()
                    .body("Vehicle already booked for these dates");
        }

        // Set booking status
        booking.setStatus("CONFIRMED");

        // Save booking
        Booking saved = repository.save(booking);

        // Change vehicle status to BOOKED
        try {
            vehicleClient.updateStatus(booking.getVehicleId(), "BOOKED");
        } catch (Exception e) {
            // Log warning if needed, booking is recorded
        }

        return ResponseEntity.ok(saved);
    }

    @GetMapping
    public List<Booking> getBookings() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Booking> getBooking(
            @PathVariable("id") Long id) {

        return repository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/user/{userId}")
    public List<Booking> getBookingsByUser(
            @PathVariable("userId") Long userId) {

        return repository.findByUserId(userId);
    }

    @PutMapping("/{id}/return")
    public ResponseEntity<?> returnVehicle(
            @PathVariable("id") Long id) {

        return repository.findById(id)
                .map(booking -> {

                    if ("RETURNED".equalsIgnoreCase(booking.getStatus())) {
                        return ResponseEntity.badRequest()
                                .body("Booking has already been returned");
                    }

                    // Change booking status
                    booking.setStatus("RETURNED");

                    // Save booking
                    Booking saved = repository.save(booking);

                    // Make vehicle available again
                    try {
                        vehicleClient.updateStatus(booking.getVehicleId(), "AVAILABLE");
                    } catch (Exception e) {
                        // Log warning
                    }

                    return ResponseEntity.ok(saved);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<?> cancelBooking(
            @PathVariable("id") Long id) {

        return repository.findById(id)
                .map(booking -> {

                    if ("CANCELLED".equalsIgnoreCase(booking.getStatus())) {
                        return ResponseEntity.badRequest()
                                .body("Booking is already cancelled");
                    }

                    if ("RETURNED".equalsIgnoreCase(booking.getStatus())) {
                        return ResponseEntity.badRequest()
                                .body("Cannot cancel a completed booking");
                    }

                    booking.setStatus("CANCELLED");
                    Booking saved = repository.save(booking);

                    // Make vehicle available again
                    try {
                        vehicleClient.updateStatus(booking.getVehicleId(), "AVAILABLE");
                    } catch (Exception e) {
                        // Log warning
                    }

                    return ResponseEntity.ok(saved);
                })
                .orElse(ResponseEntity.notFound().build());
    }
}