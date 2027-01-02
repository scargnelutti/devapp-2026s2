package com.dappunq.model;

import com.dappunq.exception.InvalidUserDataException;
import com.dappunq.model.order.SaldoCreditos;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;

public class User implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private String nombre;
    private String email;
    private String passwordHash;
    private SaldoCreditos saldoCreditos;

    public User(Long id, String nombre, String email, String passwordHash, SaldoCreditos saldoCreditos) {
        setId(id);
        setNombre(nombre);
        setEmail(email);
        setPasswordHash(passwordHash);
        setSaldoCreditos(saldoCreditos);
    }

    public User(String nombre, String email, String passwordHash) {
        this(null, nombre, email, passwordHash, new SaldoCreditos(new BigDecimal("100.00"), new BigDecimal("0.00")));
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        if (id != null && id <= 0) {
            throw new InvalidUserDataException("El identificador del usuario debe ser positivo");
        }
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        if (nombre == null) {
            throw new InvalidUserDataException("El nombre es obligatorio");
        }
        String sanitized = nombre.trim();
        if (sanitized.isBlank()) {
            throw new InvalidUserDataException("El nombre es obligatorio");
        }
        this.nombre = sanitized;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (email == null || email.trim().isBlank()) {
            throw new InvalidUserDataException("El correo electrónico es obligatorio");
        }
        this.email = EmailNormalizer.normalize(email);
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        if (passwordHash == null || passwordHash.trim().isBlank()) {
            throw new InvalidUserDataException("La contraseña es obligatoria");
        }
        this.passwordHash = passwordHash.trim();
    }

    public void setSaldoCreditos(SaldoCreditos saldoCreditos) {
        if (saldoCreditos == null) {
            throw new InvalidUserDataException("El saldo de créditos es obligatorio");
        }
        this.saldoCreditos = saldoCreditos;
    }

    public SaldoCreditos getSaldoCreditos() {
        return saldoCreditos;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        User user = (User) o;
        return Objects.equals(id, user.id) && Objects.equals(nombre, user.nombre);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, nombre);
    }

    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", nombre='" + nombre + '\'' +
                '}';
    }
}
