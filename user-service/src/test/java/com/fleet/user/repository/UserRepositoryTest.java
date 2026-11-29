package com.fleet.user.repository;

import com.fleet.user.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class UserRepositoryTest {

    @Autowired
    private UserRepository repository;

    @Test
    @DisplayName("Should save and find user by username")
    void shouldSaveAndFindByUsername() {
        User user = new User(null, "johndoe", "hashedpassword123", "USER", "John Doe", "john@fleet.com");
        repository.save(user);

        Optional<User> found = repository.findByUsername("johndoe");
        assertThat(found).isPresent();
        assertThat(found.get().getUsername()).isEqualTo("johndoe");
        assertThat(found.get().getRole()).isEqualTo("USER");
        assertThat(found.get().getEmail()).isEqualTo("john@fleet.com");
    }

    @Test
    @DisplayName("Should verify user existence by username")
    void shouldCheckExistsByUsername() {
        User user = new User(null, "fleetmanager", "pass123", "FLEET_MANAGER");
        repository.save(user);

        assertThat(repository.existsByUsername("fleetmanager")).isTrue();
        assertThat(repository.existsByUsername("unknownuser")).isFalse();
    }
}
