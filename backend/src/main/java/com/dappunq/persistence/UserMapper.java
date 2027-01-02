package com.dappunq.persistence;

import com.dappunq.model.User;
import com.dappunq.model.order.SaldoCreditos;
import com.dappunq.persistence.entities.UserEntity;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public User toDomain(UserEntity entity) {
        if (entity == null) {
            return null;
        }
        return new User(entity.getId(), entity.getNombre(), entity.getEmail(), entity.getPasswordHash(),
            new SaldoCreditos(entity.getCreditosDisponibles(), entity.getCreditosBloqueados()));
    }

    public UserEntity toEntity(User user) {
        if (user == null) {
            return null;
        }
        SaldoCreditos saldo = user.getSaldoCreditos();
        return new UserEntity(user.getId(), user.getNombre(), user.getEmail(), user.getPasswordHash(), saldo.getDisponibles(), saldo.getBloqueados(), null);
    }

    public UserEntity actualizarDesdeModelo(UserEntity existingEntity, User usuario) {
        existingEntity.setNombre(usuario.getNombre());
        existingEntity.setEmail(usuario.getEmail());
        existingEntity.setPasswordHash(usuario.getPasswordHash());
        existingEntity.actualizarSaldoCreditos(usuario.getSaldoCreditos().getDisponibles(), usuario.getSaldoCreditos().getBloqueados());
        return existingEntity;
    }
}
