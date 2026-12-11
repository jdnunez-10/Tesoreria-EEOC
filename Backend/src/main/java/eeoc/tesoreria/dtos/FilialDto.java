package eeoc.tesoreria.dtos;

import eeoc.tesoreria.entities.Filial;

public record FilialDto(
        Short id,
        String codigo,
        String nombre,
        String ubicacion,
        boolean esCentral
) {
    public static FilialDto from(Filial f) {
        return new FilialDto(f.getId(), f.getCodigo(), f.getNombre(), f.getUbicacion(), f.isEsCentral());
    }
}