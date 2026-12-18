package eeoc.tesoreria.config;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import eeoc.tesoreria.entities.Filial;
import eeoc.tesoreria.entities.Hermano;
import eeoc.tesoreria.entities.Usuario;
import eeoc.tesoreria.enums.RolUsuario;
import eeoc.tesoreria.enums.TipoMiembro;
import eeoc.tesoreria.repositories.FilialRepository;
import eeoc.tesoreria.repositories.HermanoRepository;
import eeoc.tesoreria.repositories.UsuarioRepository;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class BootstrapAdmin implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapAdmin.class);
    private static final int LONGITUD_MINIMA_PASSWORD = 12;
    private static final String CODIGO_SEDE_CENTRAL = "CENTRAL_LAS_MESAS";

    private final UsuarioRepository usuarioRepository;
    private final HermanoRepository hermanoRepository;
    private final FilialRepository filialRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${tesoreria.admin.dni:}")
    private String dni;
    @Value("${tesoreria.admin.password:}")
    private String password;
    @Value("${tesoreria.admin.nombre:}")
    private String nombre;
    @Value("${tesoreria.admin.fecha-nacimiento:}")
    private String fechaNacimiento;
    @Value("${tesoreria.admin.telefono:}")
    private String telefono;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        boolean hayTesoreria = usuarioRepository.existsByRolIn(List.of(RolUsuario.TESORERO, RolUsuario.ADMIN));

        if (dni.isBlank() && password.isBlank()) {
            if (!hayTesoreria) {
                log.warn("No hay ninguna cuenta de tesorería y no se configuró una. Define TESORERIA_ADMIN_DNI, "
                        + "TESORERIA_ADMIN_PASSWORD (mínimo {} caracteres), TESORERIA_ADMIN_NOMBRE, "
                        + "TESORERIA_ADMIN_FECHA_NACIMIENTO (aaaa-mm-dd) y TESORERIA_ADMIN_TELEFONO, y vuelve a arrancar.",
                        LONGITUD_MINIMA_PASSWORD);
            }
            return;
        }
        if (hayTesoreria) {
            log.info("Ya existe una cuenta de tesorería: las variables TESORERIA_ADMIN_* no hicieron nada. "
                    + "Puedes borrarlas de tu .env.");
            return;
        }
        if (dni.isBlank() || password.isBlank() || nombre.isBlank() || fechaNacimiento.isBlank()
                || telefono.isBlank()) {
            throw new IllegalStateException("Para crear la cuenta inicial hacen falta TESORERIA_ADMIN_DNI, "
                    + "TESORERIA_ADMIN_PASSWORD, TESORERIA_ADMIN_NOMBRE, TESORERIA_ADMIN_FECHA_NACIMIENTO y "
                    + "TESORERIA_ADMIN_TELEFONO.");
        }
        if (password.length() < LONGITUD_MINIMA_PASSWORD) {
            throw new IllegalStateException("TESORERIA_ADMIN_PASSWORD tiene " + password.length()
                    + " caracteres y el mínimo son " + LONGITUD_MINIMA_PASSWORD + ".");
        }

        String dniNormalizado = dni.trim();
        Hermano hermano = hermanoRepository.findByDni(dniNormalizado).orElseGet(() -> crearHermano(dniNormalizado));

        Usuario usuario = Usuario.builder()
                .hermano(hermano)
                .claveHash(passwordEncoder.encode(password))
                .rol(RolUsuario.TESORERO)
                .build();
        usuarioRepository.save(usuario);

        log.warn("""
                ==========================================================
                CUENTA INICIAL DE TESORERÍA CREADA
                DNI: {}
                Ingresa con ese DNI y la clave que configuraste.
                Ahora borra las variables TESORERIA_ADMIN_* de tu .env:
                ya no hacen falta.
                ==========================================================
                """, dniNormalizado);
    }

    private Hermano crearHermano(String dniNormalizado) {
        Filial central = filialRepository.findByCodigo(CODIGO_SEDE_CENTRAL)
                .orElseThrow(() -> new IllegalStateException("No existe la filial " + CODIGO_SEDE_CENTRAL));
        // Los datos que no se piden aquí quedan "Por completar" hasta que el tesorero los actualice.
        return hermanoRepository.save(Hermano.builder()
                .filial(central)
                .nombreCompleto(nombre.trim())
                .dni(dniNormalizado)
                .fechaNacimiento(LocalDate.parse(fechaNacimiento.trim()))
                .telefono(telefono.trim())
                .direccion("Por completar")
                .refNombre("Por completar")
                .refTelefono(telefono.trim())
                .tipoMiembro(TipoMiembro.JUNTA_DIRECTIVA)
                .fechaConsentimiento(Instant.now())
                .build());
    }
    
}
