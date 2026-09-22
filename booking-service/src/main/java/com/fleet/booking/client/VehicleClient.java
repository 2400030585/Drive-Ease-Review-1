package com.fleet.booking.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import com.fleet.booking.dto.VehicleResponse;

@FeignClient(name = "vehicle-service")
public interface VehicleClient {

    @GetMapping("/api/vehicles/{id}")
    VehicleResponse getVehicle(@PathVariable("id") Long id);

    @PutMapping("/api/vehicles/{id}/status")
    VehicleResponse updateStatus(
            @PathVariable("id") Long id,
            @RequestParam("status") String status);
}