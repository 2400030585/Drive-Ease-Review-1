package com.fleet.vehicle.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.fleet.vehicle.entity.Vehicle;
import com.fleet.vehicle.repository.VehicleRepository;

@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {

    private final VehicleRepository repository;

    public VehicleController(VehicleRepository repository) {
        this.repository = repository;
    }

    @PostMapping
    public ResponseEntity<?> addVehicle(@RequestBody Vehicle vehicle) {

        if (vehicle.getRegistrationNumber() == null || vehicle.getRegistrationNumber().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Registration number is required");
        }

        String regNumber = vehicle.getRegistrationNumber().trim().toUpperCase();
        if (repository.findByRegistrationNumber(regNumber).isPresent()) {
            return ResponseEntity.badRequest().body("Vehicle with registration number " + regNumber + " already exists");
        }

        vehicle.setRegistrationNumber(regNumber);

        if (vehicle.getStatus() == null || vehicle.getStatus().trim().isEmpty()) {
            vehicle.setStatus("AVAILABLE");
        } else {
            vehicle.setStatus(vehicle.getStatus().trim().toUpperCase());
        }

        Vehicle saved = repository.save(vehicle);
        return ResponseEntity.ok(saved);
    }

    @GetMapping
    public List<Vehicle> getVehicles() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Vehicle> getVehicle(@PathVariable("id") Long id) {
        return repository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/available")
    public List<Vehicle> availableVehicles() {
        return repository.findByStatusIgnoreCase("AVAILABLE");
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateVehicle(
            @PathVariable("id") Long id,
            @RequestBody Vehicle request) {

        return repository.findById(id)
                .map(vehicle -> {
                    if (request.getModel() != null) {
                        vehicle.setModel(request.getModel().trim());
                    }
                    if (request.getCategory() != null) {
                        vehicle.setCategory(request.getCategory().trim());
                    }
                    if (request.getStatus() != null && !request.getStatus().trim().isEmpty()) {
                        vehicle.setStatus(request.getStatus().trim().toUpperCase());
                    }
                    if (request.getRegistrationNumber() != null && !request.getRegistrationNumber().trim().isEmpty()) {
                        String newReg = request.getRegistrationNumber().trim().toUpperCase();
                        if (!newReg.equalsIgnoreCase(vehicle.getRegistrationNumber()) &&
                            repository.findByRegistrationNumber(newReg).isPresent()) {
                            return ResponseEntity.badRequest().body("Registration number " + newReg + " is already in use");
                        }
                        vehicle.setRegistrationNumber(newReg);
                    }
                    return ResponseEntity.ok(repository.save(vehicle));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<Vehicle> updateStatus(
            @PathVariable("id") Long id,
            @RequestParam("status") String status) {

        return repository.findById(id)
                .map(vehicle -> {
                    vehicle.setStatus(status.trim().toUpperCase());
                    return ResponseEntity.ok(repository.save(vehicle));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteVehicle(@PathVariable("id") Long id) {
        return repository.findById(id)
                .map(vehicle -> {
                    repository.delete(vehicle);
                    return ResponseEntity.ok("Vehicle deleted successfully");
                })
                .orElse(ResponseEntity.notFound().build());
    }
}