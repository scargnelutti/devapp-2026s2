package com.dappunq.persistence;

import com.dappunq.exception.UserNotFoundException;
import com.dappunq.model.EmailNormalizer;
import com.dappunq.model.User;
import com.dappunq.model.order.SaldoCreditos;
import com.dappunq.persistence.entities.UserEntity;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class UserRepositoryImpl implements UserRepository {
    private final JpaUserEntityRepository jpaUserEntityRepository;
    private final UserMapper userMapper;

    public UserRepositoryImpl(JpaUserEntityRepository jpaUserEntityRepository, UserMapper userMapper) {
        this.jpaUserEntityRepository = jpaUserEntityRepository;
        this.userMapper = userMapper;
    }

    @Override
    public User crear(User user) {
        if (user == null) {
            throw new IllegalArgumentException("El usuario no puede ser nulo");
        }
        return userMapper.toDomain(jpaUserEntityRepository.save(userMapper.toEntity(user)));
    }

    @Override
    public void actualizar(User usuario) {
        if (usuario == null) {
            throw new IllegalArgumentException("El usuario no puede ser nulo");
        }
        if (usuario.getId() == null) {
            throw new IllegalArgumentException("El ID del usuario no puede ser nulo");
        }
        UserEntity existingEntity = jpaUserEntityRepository.findById(usuario.getId())
                .orElseThrow(UserNotFoundException::new);
        jpaUserEntityRepository.save(userMapper.actualizarDesdeModelo(existingEntity, usuario));
    }

    @Override
    public Optional<User> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return jpaUserEntityRepository.findById(id).map(userMapper::toDomain);
    }

    @Override
    public Optional<SaldoCreditos> findSaldoCreditosById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return jpaUserEntityRepository.findById(id)
                .map(user -> new SaldoCreditos(user.getCreditosDisponibles(), user.getCreditosBloqueados()));
    }

    @Override
    public Optional<User> findByNombreIgnoreCase(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return Optional.empty();
        }
        return jpaUserEntityRepository.findByNombreIgnoreCase(nombre.trim()).map(userMapper::toDomain);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return jpaUserEntityRepository.findByNormalizedEmail(EmailNormalizer.normalize(email))
                .map(userMapper::toDomain);
    }

    @Override
    public long countRegisteredUsers() {
        return jpaUserEntityRepository.count();
    }

    @Override
    public Optional<User> findByIdForUpdate(Long id) {
        return jpaUserEntityRepository.findByIdForUpdate(id).map(userMapper::toDomain);
    }

}
