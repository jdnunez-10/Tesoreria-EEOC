package eeoc.tesoreria.dtos;

import java.math.BigDecimal;

import eeoc.tesoreria.entities.Cuenta;

public record CuentaDto(
        Short id,
        String codigo,
        String nombre,
        boolean esCuotaMensual,
        BigDecimal montoMensual,
        boolean soloJunta,
        boolean soloSedeCentral,
        boolean soloTesoreria
) {
    public static CuentaDto from(Cuenta c) {
        return new CuentaDto(c.getId(), c.getCodigo(), c.getNombre(), c.isEsCuotaMensual(),
                c.getMontoMensual(), c.isSoloJunta(), c.isSoloSedeCentral(), c.isSoloTesoreria());
    }
}