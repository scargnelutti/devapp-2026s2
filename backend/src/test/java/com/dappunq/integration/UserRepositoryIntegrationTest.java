package com.dappunq.integration;

import com.dappunq.model.User;
import com.dappunq.persistence.JpaUserEntityRepository;
import com.dappunq.persistence.UserMapper;
import com.dappunq.persistence.UserRepository;
import com.dappunq.persistence.UserRepositoryImpl;
import com.dappunq.persistence.entities.UserEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static com.dappunq.config.TestcontainersConfig.POSTGRES_IMAGE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Testcontainers
@Import({UserRepositoryImpl.class, UserMapper.class})
class UserRepositoryIntegrationTest {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(POSTGRES_IMAGE);

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", POSTGRES::getDriverClassName);
    }

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JpaUserEntityRepository jpaUserEntityRepository;

    @Test
    @DisplayName("Should crear a new User, assign database ID, and retrieve it by ID")
    void shouldSaveAndRetrieveNewUser() {
        User user = new User("juanPerez", "juan@example.com", "hashedPassword123");

        User saved = userRepository.crear(user);

        assertThat(saved).isNotNull();
        assertThat(saved.getId()).isNotNull().isPositive();
        assertThat(saved.getNombre()).isEqualTo("juanPerez");
        assertThat(saved.getEmail()).isEqualTo("juan@example.com");
        assertThat(saved.getPasswordHash()).isEqualTo("hashedPassword123");
        assertThat(saved.getSaldoCreditos().getDisponibles()).isEqualByComparingTo("100.00");
        assertThat(saved.getSaldoCreditos().getBloqueados()).isEqualByComparingTo("0.00");

        Optional<User> found = userRepository.findById(saved.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(saved.getId());
        assertThat(found.get().getNombre()).isEqualTo("juanPerez");
        assertThat(found.get().getEmail()).isEqualTo("juan@example.com");
        assertThat(found.get().getPasswordHash()).isEqualTo("hashedPassword123");
        assertThat(found.get().getSaldoCreditos().getDisponibles()).isEqualByComparingTo("100.00");
        assertThat(found.get().getSaldoCreditos().getBloqueados()).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("Should find user by nombre case-insensitively and handle whitespace")
    void shouldFindUserByNombreIgnoreCase() {
        User user = new User("MariaLopez", "maria@example.com", "passHash456");
        userRepository.crear(user);

        Optional<User> exactMatch = userRepository.findByNombreIgnoreCase("MariaLopez");
        Optional<User> lowerMatch = userRepository.findByNombreIgnoreCase("marialopez");
        Optional<User> upperMatch = userRepository.findByNombreIgnoreCase("MARIALOPEZ");
        Optional<User> paddedMatch = userRepository.findByNombreIgnoreCase("  marialopez  ");

        assertThat(exactMatch).isPresent();
        assertThat(lowerMatch).isPresent();
        assertThat(upperMatch).isPresent();
        assertThat(paddedMatch).isPresent();
        assertThat(lowerMatch.get().getNombre()).isEqualTo("MariaLopez");
    }

    @Test
    @DisplayName("Should return empty optional when finding by unknown id or non-existent name")
    void shouldReturnEmptyWhenNotFound() {
        assertThat(userRepository.findById(999999L)).isEmpty();
        assertThat(userRepository.findById(null)).isEmpty();
        assertThat(userRepository.findByNombreIgnoreCase("noExiste")).isEmpty();
        assertThat(userRepository.findByNombreIgnoreCase(null)).isEmpty();
        assertThat(userRepository.findByNombreIgnoreCase("   ")).isEmpty();
    }

    @Test
    @DisplayName("Should preserve persistence-only metadata (createdAt) on UserEntity without leaking to domain")
    void shouldPreservePersistenceMetadataOnUserEntityWithoutLeakingToDomain() {
        LocalDateTime beforeSave = LocalDateTime.now().minusSeconds(1);

        User saved = userRepository.crear(new User("metaUser", "meta@example.com", "metaHash"));

        UserEntity entity = jpaUserEntityRepository.findById(saved.getId()).orElseThrow();
        assertThat(entity.getCreatedAt()).isNotNull();
        assertThat(entity.getCreatedAt()).isAfterOrEqualTo(beforeSave);
        assertThat(entity.getCreatedAt()).isBeforeOrEqualTo(LocalDateTime.now(ZoneOffset.UTC).plusSeconds(1));
        assertThat(entity.getNombre()).isEqualTo("metaUser");
        assertThat(entity.getPasswordHash()).isEqualTo("metaHash");

        // The domain User has no reference to createdAt and no persistence annotations
        assertThat(saved.getClass().getAnnotations()).noneMatch(a -> a.annotationType().getName().startsWith("jakarta.persistence"));
    }

    @Test
    @DisplayName("Should update existing user and preserve original createdAt")
    void shouldUpdateExistingUserAndPreserveCreatedAt() {
        User saved = userRepository.crear(new User("userBeforeUpdate", "before@example.com", "oldHash"));

        UserEntity initialEntity = jpaUserEntityRepository.findById(saved.getId()).orElseThrow();
        LocalDateTime originalCreatedAt = initialEntity.getCreatedAt();
        assertThat(originalCreatedAt).isNotNull();

        saved.setNombre("userAfterUpdate");
        saved.setPasswordHash("newHash");
        userRepository.actualizar(saved);

        UserEntity reloadedEntity = jpaUserEntityRepository.findById(saved.getId()).orElseThrow();
        assertThat(reloadedEntity.getNombre()).isEqualTo("userAfterUpdate");
        assertThat(reloadedEntity.getPasswordHash()).isEqualTo("newHash");
        assertThat(reloadedEntity.getCreatedAt()).isEqualTo(originalCreatedAt);
    }

    @Test
    @DisplayName("Should reject duplicate username with DataIntegrityViolationException")
    void shouldRejectDuplicateUsername() {
        userRepository.crear(new User("uniqueUser", "unique1@example.com", "hash1"));
        User duplicateUser = new User("uniqueUser", "unique2@example.com", "hash2");

        assertThatThrownBy(() -> userRepository.crear(duplicateUser))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Should reject duplicate email with DataIntegrityViolationException")
    void shouldRejectDuplicateEmail() {
        userRepository.crear(new User("emailUserOne", "shared@example.com", "hash1"));
        User userWithDuplicateEmail = new User("emailUserTwo", "shared@example.com", "hash2");

        assertThatThrownBy(() -> userRepository.crear(userWithDuplicateEmail))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Should reject null email at the database boundary")
    void shouldRejectNullEmail() {
        UserEntity userWithoutEmail = new UserEntity("noEmail", null, "hash");
        assertThatThrownBy(() -> jpaUserEntityRepository.saveAndFlush(userWithoutEmail))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when saving null user")
    void shouldThrowWhenSavingNullUser() {
        assertThatThrownBy(() -> userRepository.crear(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Debe contar cero filas y reflejar altas persistidas")
    void shouldCountPersistedRegisteredUsers() {
        assertThat(userRepository.countRegisteredUsers()).isZero();

        userRepository.crear(new User("primerUsuario", "primer@example.com", "hash1"));
        userRepository.crear(new User("segundoUsuario", "segundo@example.com", "hash2"));

        assertThat(userRepository.countRegisteredUsers()).isEqualTo(2);
    }
}
