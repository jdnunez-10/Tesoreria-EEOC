package eeoc.tesoreria.Jwt;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record LoginRequest(
    @NotBlank @Pattern(regexp = "^\\d{4}-\\d{4}-\\d{5}$", message = "El DNI debe tener el formato 0801-1985-12345") String dni,
    @NotBlank String clave
) {
}
