package eeoc.tesoreria.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import eeoc.tesoreria.entities.Filial;

public interface FilialRepository extends JpaRepository<Filial, Short> {

    Optional<Filial> findByCodigo(String codigo);

    List<Filial> findByActivaTrueOrderByNombreAsc();
    
}
