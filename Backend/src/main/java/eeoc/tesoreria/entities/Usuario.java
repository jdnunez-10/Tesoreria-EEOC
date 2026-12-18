package eeoc.tesoreria.entities;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.hibernate.annotations.CreationTimestamp;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import eeoc.tesoreria.enums.EstadoHermano;
import eeoc.tesoreria.enums.RolUsuario;
import eeoc.tesoreria.enums.TipoMiembro;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "usuario")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Usuario implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // EAGER a propósito: el usuario viaja en el SecurityContext y su username es el DNI,
    // así que el hermano debe venir cargado (open-in-view está desactivado).
    @OneToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "hermano_id", nullable = false, unique = true)
    private Hermano hermano;

    @Column(name = "clave_hash", nullable = false, length = 100)
    private String claveHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @Builder.Default
    private RolUsuario rol = RolUsuario.HERMANO;

    /** TRUE = Tesorería reinició el acceso: el hermano debe definir una clave nueva (activarse otra vez). */
    @Column(name = "debe_cambiar_clave", nullable = false)
    @Builder.Default
    private boolean debeCambiarClave = false;

    @Column(name = "intentos_fallidos", nullable = false)
    @Builder.Default
    private short intentosFallidos = 0;

    @Column(name = "bloqueado_hasta")
    private Instant bloqueadoHasta;

    @Column(name = "ultimo_acceso")
    private Instant ultimoAcceso;

    @Column(nullable = false)
    @Builder.Default
    private boolean activo = true;

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    // ---------- UserDetails ----------

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        List<GrantedAuthority> autoridades = new ArrayList<>();
        autoridades.add(new SimpleGrantedAuthority("ROLE_" + rol.name()));
        if (hermano.getTipoMiembro() == TipoMiembro.JUNTA_DIRECTIVA) {
            autoridades.add(new SimpleGrantedAuthority("ROLE_JUNTA"));
        }
        return autoridades;
    }

    @Override
    public String getPassword() {
        return claveHash;
    }

    @Override
    public String getUsername() {
        return hermano.getDni();
    }

    @Override
    public boolean isAccountNonLocked() {
        return bloqueadoHasta == null || bloqueadoHasta.isBefore(Instant.now());
    }

    /** Si Tesorería reinició el acceso, las sesiones y claves anteriores dejan de valer. */
    @Override
    public boolean isCredentialsNonExpired() {
        return !debeCambiarClave;
    }

    @Override
    public boolean isEnabled() {
        return activo && hermano.getEstado() == EstadoHermano.ACTIVO;
    }
}