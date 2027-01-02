package com.dappunq.persistence;

import com.dappunq.model.User;
import com.dappunq.model.order.SaldoCreditos;

import java.util.Optional;

public interface UserRepository {
    User crear(User user);
    Optional<User> findById(Long id);
    Optional<SaldoCreditos> findSaldoCreditosById(Long id);
    Optional<User> findByNombreIgnoreCase(String nombre);
    Optional<User> findByEmail(String email);
    long countRegisteredUsers();

    Optional<User> findByIdForUpdate(Long id);

    void actualizar(User usuario);
}
