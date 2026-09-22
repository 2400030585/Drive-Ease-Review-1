package com.fleet.booking.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fleet.booking.entity.Booking;

public interface BookingRepository
        extends JpaRepository<Booking, Long> {

    List<Booking> findByUserId(Long userId);

    List<Booking> findByVehicleId(Long vehicleId);

    List<Booking> findByVehicleIdAndStatus(
            Long vehicleId,
            String status);

    boolean existsByVehicleIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            Long vehicleId,
            String status,
            LocalDate endDate,
            LocalDate startDate);
}