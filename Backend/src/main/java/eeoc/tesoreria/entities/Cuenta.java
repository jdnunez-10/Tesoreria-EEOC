package eeoc.tesoreria.entities;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "cuenta")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Cuenta {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Short id;

    @Column(nullable = false, unique = true, length = 50)
    private String codigo;

    @Column(nullable = false, length = 80)
    private String nombre;

    /** TRUE = lleva control por mes (cuota voluntaria y cuota de directivos). */
    @Column(name = "es_cuota_mensual", nullable = false)
    private boolean esCuotaMensual;

    @Column(name = "monto_mensual", precision = 12, scale = 2)
    private BigDecimal montoMensual;

    @Column(name = "solo_junta", nullable = false)
    private boolean soloJunta;

    /** TRUE = los hermanos de filiales no la pagan a Tesorería General. */
    @Column(name = "solo_sede_central", nullable = false)
    private boolean soloSedeCentral;

    /** TRUE = colecta global (ofrenda, cocina); no se muestra al hermano. */
    @Column(name = "solo_tesoreria", nullable = false)
    private boolean soloTesoreria;

    @Column(nullable = false)
    @Builder.Default
    private boolean activa = true;

}
