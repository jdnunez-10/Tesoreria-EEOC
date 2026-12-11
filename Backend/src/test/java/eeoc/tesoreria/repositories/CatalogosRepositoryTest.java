package eeoc.tesoreria.repositories;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import eeoc.tesoreria.dtos.HermanoResponse;
import eeoc.tesoreria.entities.Cuenta;
import eeoc.tesoreria.entities.Filial;
import eeoc.tesoreria.entities.Hermano;
import eeoc.tesoreria.enums.EstadoHermano;
import eeoc.tesoreria.enums.TipoMiembro;

/** Usa la base real (Flyway ya aplicó el esquema). Cada prueba se revierte al terminar. */
@SpringBootTest
@Transactional
class CatalogosRepositoryTest {

    @Autowired FilialRepository filialRepository;
    @Autowired CuentaRepository cuentaRepository;
    @Autowired HermanoRepository hermanoRepository;

    @Test
    void filialesSembradasPorFlyway() {
        assertThat(filialRepository.findAll()).hasSize(5);
        Filial central = filialRepository.findByCodigo("CENTRAL_LAS_MESAS").orElseThrow();
        assertThat(central.isEsCentral()).isTrue();
    }

    @Test
    void cuentasSembradasConSusReglas() {
        Cuenta directivos = cuentaRepository.findByCodigo("CUOTA_DIRECTIVOS").orElseThrow();
        assertThat(directivos.isSoloJunta()).isTrue();
        assertThat(directivos.getMontoMensual()).isEqualByComparingTo("100.00");

        Cuenta voluntaria = cuentaRepository.findByCodigo("CUOTA_VOLUNTARIA").orElseThrow();
        assertThat(voluntaria.isSoloSedeCentral()).isTrue();
        assertThat(voluntaria.getMontoMensual()).isEqualByComparingTo("100.00");

        assertThat(cuentaRepository.findByActivaTrueAndSoloTesoreriaFalseOrderByIdAsc())
                .extracting(Cuenta::getCodigo)
                .doesNotContain("INGRESOS_OFRENDA_DOMINICAL", "INGRESOS_COCINA");
    }

    @Test
    void hermanoSeGuardaYSeLeeConSuFilial() {
        Filial central = filialRepository.findByCodigo("CENTRAL_LAS_MESAS").orElseThrow();
        Hermano nuevo = Hermano.builder()
                .filial(central)
                .nombreCompleto("Prueba Uno")
                .dni("0801-1990-00001")
                .fechaNacimiento(LocalDate.of(1990, 1, 1))
                .telefono("+504 9999-0001")
                .direccion("Tegucigalpa")
                .refNombre("Contacto Prueba")
                .refTelefono("+504 9999-0002")
                .build();
        hermanoRepository.saveAndFlush(nuevo);

        Hermano leido = hermanoRepository.findWithFilialById(nuevo.getId()).orElseThrow();
        assertThat(leido.getTipoMiembro()).isEqualTo(TipoMiembro.HERMANO);
        assertThat(leido.getEstado()).isEqualTo(EstadoHermano.ACTIVO);
        assertThat(leido.getCreadoEn()).isNotNull();
        assertThat(HermanoResponse.from(leido).filial().codigo()).isEqualTo("CENTRAL_LAS_MESAS");
        assertThat(hermanoRepository.existsByDni("0801-1990-00001")).isTrue();
    }
}