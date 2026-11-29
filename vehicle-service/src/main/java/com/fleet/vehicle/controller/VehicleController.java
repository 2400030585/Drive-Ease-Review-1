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
    
    @GetMapping("/demo")
    public String test()
    {
    	return "vehicle-service is running";
    }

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

        if (vehicle.getDailyRate() == null || vehicle.getDailyRate() <= 0) {
            vehicle.setDailyRate(50.0);
        }

        if (vehicle.getMileage() == null) {
            vehicle.setMileage(0.0);
        }

        if (vehicle.getFuelLevel() == null) {
            vehicle.setFuelLevel(100);
        }

        if (vehicle.getLocation() == null || vehicle.getLocation().trim().isEmpty()) {
            vehicle.setLocation("Main Fleet Hub");
        }

        Vehicle saved = repository.save(vehicle);
        return ResponseEntity.ok(saved);
    }

    @GetMapping
    public List<Vehicle> getVehicles(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "category", required = false) String category) {

        if (status != null && category != null) {
            return repository.findByStatusIgnoreCaseAndCategoryIgnoreCase(status.trim(), category.trim());
        } else if (status != null) {
            return repository.findByStatusIgnoreCase(status.trim());
        } else if (category != null) {
            return repository.findByCategoryIgnoreCase(category.trim());
        }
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

    @GetMapping("/category/{category}")
    public List<Vehicle> getVehiclesByCategory(@PathVariable("category") String category) {
        return repository.findByCategoryIgnoreCase(category);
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
                    if (request.getDailyRate() != null && request.getDailyRate() > 0) {
                        vehicle.setDailyRate(request.getDailyRate());
                    }
                    if (request.getMileage() != null) {
                        vehicle.setMileage(request.getMileage());
                    }
                    if (request.getFuelLevel() != null) {
                        vehicle.setFuelLevel(request.getFuelLevel());
                    }
                    if (request.getLocation() != null) {
                        vehicle.setLocation(request.getLocation().trim());
                    }
                    if (request.getLastServiceDate() != null) {
                        vehicle.setLastServiceDate(request.getLastServiceDate());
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

    @PutMapping("/{id}/telematics")
    public ResponseEntity<?> updateTelematics(
            @PathVariable("id") Long id,
            @RequestParam(value = "mileage", required = false) Double mileage,
            @RequestParam(value = "fuelLevel", required = false) Integer fuelLevel,
            @RequestParam(value = "location", required = false) String location) {

        return repository.findById(id)
                .map(vehicle -> {
                    if (mileage != null) vehicle.setMileage(mileage);
                    if (fuelLevel != null) vehicle.setFuelLevel(fuelLevel);
                    if (location != null) vehicle.setLocation(location.trim());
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