package eeoc.tesoreria.dtos;

import java.time.LocalDate;

import eeoc.tesoreria.entities.Hermano;
import eeoc.tesoreria.enums.EstadoHermano;
import eeoc.tesoreria.enums.TipoMiembro;

public record HermanoResponse(
        Long id,
        String nombreCompleto,
        String dni,
        LocalDate fechaNacimiento,
        String telefono,
        String correo,
        String direccion,
        String refNombre,
        String refTelefono,
        TipoMiembro tipoMiembro,
        EstadoHermano estado,
        FilialDto filial
) {
    
    public static HermanoResponse from(Hermano h) {
        return new HermanoResponse(h.getId(), h.getNombreCompleto(), h.getDni(), h.getFechaNacimiento(),
                h.getTelefono(), h.getCorreo(), h.getDireccion(), h.getRefNombre(), h.getRefTelefono(),
                h.getTipoMiembro(), h.getEstado(), FilialDto.from(h.getFilial()));
    }
}

