package eeoc.tesoreria.dtos;

import java.time.LocalDate;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Lo que envía el propio hermano en el formulario del censo.
 * A propósito NO trae tipoMiembro ni estado: un hermano no puede darse el rol de Junta.
 */
public record HermanoCensoRequest(

    @NotBlank @Size(max = 150) String nombreCompleto,
        @NotBlank @Pattern(regexp = "^\\d{4}-\\d{4}-\\d{5}$", message = "El DNI debe tener el formato 0801-1985-12345") String dni,
        @NotNull @Past LocalDate fechaNacimiento,
        @NotBlank @Size(max = 20) String telefono,
        @Email @Size(max = 150) String correo,
        @NotBlank @Size(max = 300) String direccion,
        @NotBlank @Size(max = 150) String refNombre,
        @NotBlank @Size(max = 20) String refTelefono,
        @NotNull Short filialId,
        @AssertTrue(message = "Debe aceptar el uso de sus datos personales") boolean consentimientoDatos


) {
    
}
