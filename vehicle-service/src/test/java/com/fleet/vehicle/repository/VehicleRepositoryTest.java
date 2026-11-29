package com.fleet.vehicle.repository;

import com.fleet.vehicle.entity.Vehicle;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class VehicleRepositoryTest {

    @Autowired
    private VehicleRepository repository;

    @Test
    @DisplayName("Should save and find vehicle by registration number")
    void shouldFindVehicleByRegistrationNumber() {
        Vehicle vehicle = new Vehicle(
                null,
                "KA-01-AB-1234",
                "Tesla Model 3",
                "ELECTRIC",
                "AVAILABLE",
                85.0,
                12500.0,
                92,
                "Downtown Station",
                LocalDate.now()
        );
        repository.save(vehicle);

        Optional<Vehicle> found = repository.findByRegistrationNumber("KA-01-AB-1234");
        assertThat(found).isPresent();
        assertThat(found.get().getModel()).isEqualTo("Tesla Model 3");
        assertThat(found.get().getDailyRate()).isEqualTo(85.0);
    }

    @Test
    @DisplayName("Should find vehicles by status and category ignoring case")
    void shouldFindVehiclesByStatusAndCategory() {
        repository.save(new Vehicle(null, "KA-01-1111", "Toyota Camry", "SEDAN", "AVAILABLE", 60.0, 5000.0, 100, "Depot 1", null));
        repository.save(new Vehicle(null, "KA-01-2222", "Honda Civic", "SEDAN", "BOOKED", 55.0, 8000.0, 75, "Depot 1", null));
        repository.save(new Vehicle(null, "KA-01-3333", "Ford F-150", "TRUCK", "AVAILABLE", 110.0, 20000.0, 80, "Depot 2", null));

        List<Vehicle> available = repository.findByStatusIgnoreCase("available");
        assertThat(available).hasSize(2);

        List<Vehicle> sedans = repository.findByCategoryIgnoreCase("sedan");
        assertThat(sedans).hasSize(2);

        List<Vehicle> availableSedans = repository.findByStatusIgnoreCaseAndCategoryIgnoreCase("available", "sedan");
        assertThat(availableSedans).hasSize(1);
        assertThat(availableSedans.get(0).getModel()).isEqualTo("Toyota Camry");
    }
}
