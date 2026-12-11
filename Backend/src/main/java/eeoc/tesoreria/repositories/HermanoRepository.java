package eeoc.tesoreria.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import eeoc.tesoreria.entities.Hermano;
import eeoc.tesoreria.enums.TipoMiembro;

public interface HermanoRepository extends JpaRepository<Hermano, Long> {
    
    boolean existsByDni(String dni);

    @EntityGraph(attributePaths = "filial")
    Optional<Hermano> findWithFilialById(Long id);

    @EntityGraph(attributePaths = "filial")
    Optional<Hermano> findByDni(String dni);

    @EntityGraph(attributePaths = "filial")
    List<Hermano> findByTipoMiembro(TipoMiembro tipoMiembro);

    /** Búsqueda del censo por nombre o DNI (pantalla del tesorero). */
    @EntityGraph(attributePaths = "filial")
    Page<Hermano> findByNombreCompletoContainingIgnoreCaseOrDniContaining(
            String nombre, String dni, Pageable pageable);
}
