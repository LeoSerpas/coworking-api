package com.coworking.api.domain;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;

/**
 * Entidad de usuario.
 *
 * Decision de diseno: implementa UserDetails directamente en vez de tener
 * un UserDetailsAdapter separado. Es menos "puro" a nivel de capas, pero
 * para el alcance de esta prueba evita una clase extra que solo copiaria
 * campos de un lado a otro. Si el modelo de seguridad crece bastante,
 * separar el adapter es el primer refactor a considerar.
 *
 * Nota: "USER" es palabra reservada en varios motores de base de datos
 * (Oracle, PostgreSQL, entre otros), asi que la tabla se llama APP_USER
 * para evitar tener que escapar el nombre en cada query.
 */
@Entity
@Table(name = "APP_USER", uniqueConstraints = {
        @UniqueConstraint(name = "UK_APP_USER_USERNAME", columnNames = "USERNAME"),
        @UniqueConstraint(name = "UK_APP_USER_EMAIL", columnNames = "EMAIL")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "NAME", length = 150, nullable = false)
    private String name;

    @Column(name = "USERNAME", length = 100, nullable = false)
    private String username;

    @Column(name = "EMAIL", length = 200, nullable = false)
    private String email;

    @Column(name = "PASSWORD", length = 200, nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(name = "ROLE", length = 20, nullable = false)
    private Role role;

    @Builder.Default
    @Column(name = "ENABLED", nullable = false)
    private boolean enabled = true;

    @Column(name = "CREATED_AT", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "UPDATED_AT")
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now(ZoneId.systemDefault());
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now(ZoneId.systemDefault());
    }

    // ---- Metodos de UserDetails ----
    // Spring Security usa esta interfaz para saber quien es el usuario
    // autenticado y que puede hacer. Al implementarla aqui, la entidad
    // User puede pasarse directo al AuthenticationManager sin adaptador.

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        // Prefijo "ROLE_" porque Spring Security lo espera asi internamente
        // para que funcionen las anotaciones tipo hasRole("ADMIN").
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        // Se respeta el campo real "enabled": un usuario deshabilitado
        // por un ADMIN no puede autenticarse.
        return this.enabled;
    }
}