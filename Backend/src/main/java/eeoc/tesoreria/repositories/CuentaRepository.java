package eeoc.tesoreria.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import eeoc.tesoreria.entities.Cuenta;

public interface CuentaRepository extends JpaRepository<Cuenta, Short> {

    Optional<Cuenta> findByCodigo(String codigo);

    /** Todas las cuentas activas (vista del tesorero). */
    List<Cuenta> findByActivaTrueOrderByIdAsc();

    /** Cuentas que el hermano puede ver y elegir al registrar un pago. */
    List<Cuenta> findByActivaTrueAndSoloTesoreriaFalseOrderByIdAsc();
    
}
