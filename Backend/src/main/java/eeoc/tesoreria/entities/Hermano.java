package eeoc.tesoreria.entities;

import java.time.Instant;
import java.time.LocalDate;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import eeoc.tesoreria.enums.EstadoHermano;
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
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "hermano")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Hermano {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "filial_id", nullable = false)
    private Filial filial;

    @Column(name = "nombre_completo", nullable = false, length = 150)
    private String nombreCompleto;

    /** Formato 0801-1985-12345 (la base lo exige con un CHECK). */
    @Column(nullable = false, unique = true, length = 15)
    private String dni;

    @Column(name = "fecha_nacimiento", nullable = false)
    private LocalDate fechaNacimiento;

    @Column(nullable = false, length = 20)
    private String telefono;

    /** Opcional: los hermanos sin correo quedan en null. */
    @Column(length = 150)
    private String correo;

    @Column(nullable = false, length = 300)
    private String direccion;

    @Column(name = "ref_nombre", nullable = false, length = 150)
    private String refNombre;

    @Column(name = "ref_telefono", nullable = false, length = 20)
    private String refTelefono;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_miembro", nullable = false, length = 20)
    @Builder.Default
    private TipoMiembro tipoMiembro = TipoMiembro.HERMANO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    @Builder.Default
    private EstadoHermano estado = EstadoHermano.ACTIVO;

    @Column(name = "consentimiento_datos", nullable = false)
    private boolean consentimientoDatos;

    @Column(name = "fecha_consentimiento")
    private Instant fechaConsentimiento;

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    @UpdateTimestamp
    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;
    
}
