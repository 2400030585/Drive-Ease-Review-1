package com.fleet.vehicle.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fleet.vehicle.entity.Vehicle;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    Optional<Vehicle> findByRegistrationNumber(String registrationNumber);

    List<Vehicle> findByStatusIgnoreCase(String status);

    List<Vehicle> findByCategoryIgnoreCase(String category);

    List<Vehicle> findByStatusIgnoreCaseAndCategoryIgnoreCase(String status, String category);
}