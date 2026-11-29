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

    List<Booking> findByStatus(String status);

    List<Booking> findByUserIdAndStatus(Long userId, String status);

    boolean existsByVehicleIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            Long vehicleId,
            String status,
            LocalDate endDate,
            LocalDate startDate);

    @org.springframework.data.jpa.repository.Query(
        "SELECT CASE WHEN COUNT(b) > 0 THEN true ELSE false END FROM Booking b " +
        "WHERE b.vehicleId = :vehicleId " +
        "AND b.status IN ('CONFIRMED', 'ACTIVE') " +
        "AND b.startDate <= :endDate " +
        "AND b.endDate >= :startDate"
    )
    boolean hasOverlappingBooking(
            @org.springframework.data.repository.query.Param("vehicleId") Long vehicleId,
            @org.springframework.data.repository.query.Param("startDate") LocalDate startDate,
            @org.springframework.data.repository.query.Param("endDate") LocalDate endDate);

    @org.springframework.data.jpa.repository.Query(
        "SELECT CASE WHEN COUNT(b) > 0 THEN true ELSE false END FROM Booking b " +
        "WHERE b.vehicleId = :vehicleId " +
        "AND b.id <> :bookingId " +
        "AND b.status IN ('CONFIRMED', 'ACTIVE') " +
        "AND b.startDate <= :endDate " +
        "AND b.endDate >= :startDate"
    )
    boolean hasOverlappingBookingExcludingId(
            @org.springframework.data.repository.query.Param("vehicleId") Long vehicleId,
            @org.springframework.data.repository.query.Param("bookingId") Long bookingId,
            @org.springframework.data.repository.query.Param("startDate") LocalDate startDate,
            @org.springframework.data.repository.query.Param("endDate") LocalDate endDate);
}