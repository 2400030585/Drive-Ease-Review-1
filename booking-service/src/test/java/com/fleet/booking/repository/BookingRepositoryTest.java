package com.fleet.booking.repository;

import com.fleet.booking.entity.Booking;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class BookingRepositoryTest {

    @Autowired
    private BookingRepository repository;

    @Test
    @DisplayName("Should detect overlapping reservations accurately")
    void shouldDetectOverlappingBookings() {
        LocalDate start = LocalDate.of(2026, 11, 10);
        LocalDate end = LocalDate.of(2026, 11, 15);

        Booking existing = new Booking(null, 1L, 100L, start, end, "CONFIRMED");
        repository.save(existing);

        // 1. Identical date range -> Overlap
        assertThat(repository.hasOverlappingBooking(100L, start, end)).isTrue();

        // 2. Partial overlap: 2026-11-12 to 2026-11-18 -> Overlap
        assertThat(repository.hasOverlappingBooking(100L, LocalDate.of(2026, 11, 12), LocalDate.of(2026, 11, 18))).isTrue();

        // 3. Different vehicle ID -> No overlap
        assertThat(repository.hasOverlappingBooking(200L, start, end)).isFalse();

        // 4. Non-overlapping dates: 2026-11-16 to 2026-11-20 -> No overlap
        assertThat(repository.hasOverlappingBooking(100L, LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 20))).isFalse();
    }

    @Test
    @DisplayName("Should ignore CANCELLED and RETURNED bookings during overlap detection")
    void shouldIgnoreReturnedAndCancelledBookingsForOverlap() {
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 5);

        Booking cancelled = new Booking(null, 1L, 300L, start, end, "CANCELLED");
        repository.save(cancelled);

        Booking returned = new Booking(null, 2L, 400L, start, end, "RETURNED");
        repository.save(returned);

        assertThat(repository.hasOverlappingBooking(300L, start, end)).isFalse();
        assertThat(repository.hasOverlappingBooking(400L, start, end)).isFalse();
    }
}
