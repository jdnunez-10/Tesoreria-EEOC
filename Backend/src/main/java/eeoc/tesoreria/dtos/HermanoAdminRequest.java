package eeoc.tesoreria.dtos;

import java.time.LocalDate;

import eeoc.tesoreria.enums.EstadoHermano;
import eeoc.tesoreria.enums.TipoMiembro;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record HermanoAdminRequest(
   
        @NotBlank @Size(max = 150) String nombreCompleto,
        @NotBlank @Pattern(regexp = "^\\d{4}-\\d{4}-\\d{5}$", message = "El DNI debe tener el formato 0801-1985-12345") String dni,
        @NotNull @Past LocalDate fechaNacimiento,
        @NotBlank @Size(max = 20) String telefono,
        @Email @Size(max = 150) String correo,
        @NotBlank @Size(max = 300) String direccion,
        @NotBlank @Size(max = 150) String refNombre,
        @NotBlank @Size(max = 20) String refTelefono,
        @NotNull Short filialId,
        @NotNull TipoMiembro tipoMiembro,
        EstadoHermano estado
) {
    
}
