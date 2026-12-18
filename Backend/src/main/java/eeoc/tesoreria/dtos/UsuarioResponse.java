package eeoc.tesoreria.dtos;

import java.time.Instant;

import eeoc.tesoreria.entities.Hermano;
import eeoc.tesoreria.entities.Usuario;
import eeoc.tesoreria.enums.RolUsuario;
import eeoc.tesoreria.enums.TipoMiembro;

public record UsuarioResponse (
        Long id,
        Long hermanoId,
        String nombreCompleto,
        String dni,
        RolUsuario rol,
        TipoMiembro tipoMiembro,
        FilialDto filial,
        boolean debeCambiarClave,
        Instant ultimoAcceso
) {
    public static UsuarioResponse from(Usuario u) {
        Hermano h = u.getHermano();
        return new UsuarioResponse(u.getId(), h.getId(), h.getNombreCompleto(), h.getDni(), u.getRol(),
                h.getTipoMiembro(), FilialDto.from(h.getFilial()), u.isDebeCambiarClave(), u.getUltimoAcceso());
    
            } 
    

}
