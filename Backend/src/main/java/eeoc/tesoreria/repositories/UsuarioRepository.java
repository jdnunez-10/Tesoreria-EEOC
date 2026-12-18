package eeoc.tesoreria.repositories;

import java.util.Collection;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import eeoc.tesoreria.entities.Usuario;
import eeoc.tesoreria.enums.RolUsuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    
    Optional<Usuario> findByHermanoDni(String dni);

    Optional<Usuario> findByHermanoId(Long hermanoId);

    boolean existsByRolIn(Collection<RolUsuario> roles);
    
}
