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
    
    @GetMapping("/demo")
    public String test()
    {
    	return "booking-service is running";
    }

    public BookingController(
            BookingRepository repository,
            VehicleClient vehicleClient) {

        this.repository = repository;
        this.vehicleClient = vehicleClient;
    }

    @PostMapping
    public ResponseEntity<?> createBooking(@RequestBody Booking booking) {

        if (booking.getUserId() == null) {
            return ResponseEntity.badRequest().body("User ID is required");
        }

        if (booking.getVehicleId() == null) {
            return ResponseEntity.badRequest().body("Vehicle ID is required");
        }

        // Check dates
        if (booking.getStartDate() == null || booking.getEndDate() == null) {
            return ResponseEntity.badRequest().body("Start date and end date are required");
        }

        // Check date order
        if (booking.getEndDate().isBefore(booking.getStartDate())) {
            return ResponseEntity.badRequest().body("End date cannot be before start date");
        }

        // Get vehicle from vehicle-service via load-balanced Feign client
        VehicleResponse vehicle;
        try {
            vehicle = vehicleClient.getVehicle(booking.getVehicleId());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Vehicle does not exist or vehicle service is unavailable");
        }

        // Check vehicle availability
        if (vehicle == null || !"AVAILABLE".equalsIgnoreCase(vehicle.getStatus())) {
            return ResponseEntity.badRequest().body("Vehicle is not available");
        }

        // Check whether vehicle has overlapping reservations
        boolean overlap = repository.hasOverlappingBooking(
                booking.getVehicleId(),
                booking.getStartDate(),
                booking.getEndDate()
        );

        if (overlap) {
            return ResponseEntity.badRequest().body("Vehicle already booked for these dates");
        }

        // Calculate rental cost based on duration and vehicle daily rate
        long rentalDays = java.time.temporal.ChronoUnit.DAYS.between(booking.getStartDate(), booking.getEndDate()) + 1;
        double rate = (vehicle.getDailyRate() != null && vehicle.getDailyRate() > 0) ? vehicle.getDailyRate() : 50.0;
        booking.setTotalCost(rentalDays * rate);

        if (booking.getCreatedAt() == null) {
            booking.setCreatedAt(java.time.LocalDate.now());
        }

        // Set booking status
        booking.setStatus("CONFIRMED");

        // Save booking
        Booking saved = repository.save(booking);

        // Update vehicle state to BOOKED in vehicle-service
        try {
            vehicleClient.updateStatus(booking.getVehicleId(), "BOOKED");
        } catch (Exception e) {
            // Keep booking record even if telemetry update warning
        }

        return ResponseEntity.ok(saved);
    }

    @GetMapping
    public List<Booking> getBookings(@RequestParam(value = "status", required = false) String status) {
        if (status != null && !status.trim().isEmpty()) {
            return repository.findByStatus(status.trim().toUpperCase());
        }
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Booking> getBooking(@PathVariable("id") Long id) {
        return repository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/user/{userId}")
    public List<Booking> getBookingsByUser(@PathVariable("userId") Long userId) {
        return repository.findByUserId(userId);
    }

    @GetMapping("/vehicle/{vehicleId}")
    public List<Booking> getBookingsByVehicle(@PathVariable("vehicleId") Long vehicleId) {
        return repository.findByVehicleId(vehicleId);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateBooking(
            @PathVariable("id") Long id,
            @RequestBody Booking request) {

        return repository.findById(id)
                .map(booking -> {
                    if ("RETURNED".equalsIgnoreCase(booking.getStatus()) || "CANCELLED".equalsIgnoreCase(booking.getStatus())) {
                        return ResponseEntity.badRequest().body("Cannot modify a " + booking.getStatus() + " booking");
                    }

                    java.time.LocalDate newStart = request.getStartDate() != null ? request.getStartDate() : booking.getStartDate();
                    java.time.LocalDate newEnd = request.getEndDate() != null ? request.getEndDate() : booking.getEndDate();

                    if (newEnd.isBefore(newStart)) {
                        return ResponseEntity.badRequest().body("End date cannot be before start date");
                    }

                    // Check overlap excluding this booking
                    boolean overlap = repository.hasOverlappingBookingExcludingId(
                            booking.getVehicleId(),
                            booking.getId(),
                            newStart,
                            newEnd
                    );
                    if (overlap) {
                        return ResponseEntity.badRequest().body("Vehicle already booked for these updated dates");
                    }

                    booking.setStartDate(newStart);
                    booking.setEndDate(newEnd);

                    if (request.getPickupLocation() != null) {
                        booking.setPickupLocation(request.getPickupLocation().trim());
                    }
                    if (request.getReturnLocation() != null) {
                        booking.setReturnLocation(request.getReturnLocation().trim());
                    }

                    // Re-calculate cost if daily rate available
                    try {
                        VehicleResponse v = vehicleClient.getVehicle(booking.getVehicleId());
                        if (v != null && v.getDailyRate() != null && v.getDailyRate() > 0) {
                            long days = java.time.temporal.ChronoUnit.DAYS.between(newStart, newEnd) + 1;
                            booking.setTotalCost(days * v.getDailyRate());
                        }
                    } catch (Exception ignored) {
                    }

                    return ResponseEntity.ok(repository.save(booking));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/return")
    public ResponseEntity<?> returnVehicle(@PathVariable("id") Long id) {
        return repository.findById(id)
                .map(booking -> {

                    if ("RETURNED".equalsIgnoreCase(booking.getStatus())) {
                        return ResponseEntity.badRequest().body("Booking has already been returned");
                    }

                    if ("CANCELLED".equalsIgnoreCase(booking.getStatus())) {
                        return ResponseEntity.badRequest().body("Cannot return a cancelled booking");
                    }

                    // Change booking status and set return date
                    booking.setStatus("RETURNED");
                    booking.setReturnedDate(java.time.LocalDate.now());

                    // Save booking
                    Booking saved = repository.save(booking);

                    // Make vehicle available again in vehicle-service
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
    public ResponseEntity<?> cancelBooking(@PathVariable("id") Long id) {
        return repository.findById(id)
                .map(booking -> {

                    if ("CANCELLED".equalsIgnoreCase(booking.getStatus())) {
                        return ResponseEntity.badRequest().body("Booking is already cancelled");
                    }

                    if ("RETURNED".equalsIgnoreCase(booking.getStatus())) {
                        return ResponseEntity.badRequest().body("Cannot cancel a completed booking");
                    }

                    booking.setStatus("CANCELLED");
                    Booking saved = repository.save(booking);

                    // Release vehicle reservation back to AVAILABLE
                    try {
                        vehicleClient.updateStatus(booking.getVehicleId(), "AVAILABLE");
                    } catch (Exception e) {
                        // Log warning
                    }

                    return ResponseEntity.ok(saved);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteBooking(@PathVariable("id") Long id) {
        return repository.findById(id)
                .map(booking -> {
                    // If booking was active/confirmed, release vehicle
                    if ("CONFIRMED".equalsIgnoreCase(booking.getStatus()) || "ACTIVE".equalsIgnoreCase(booking.getStatus())) {
                        try {
                            vehicleClient.updateStatus(booking.getVehicleId(), "AVAILABLE");
                        } catch (Exception ignored) {
                        }
                    }
                    repository.delete(booking);
                    return ResponseEntity.ok(java.util.Map.of("message", "Booking deleted successfully", "id", id));
                })
                .orElse(ResponseEntity.notFound().build());
    }
}