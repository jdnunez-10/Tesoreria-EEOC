package eeoc.tesoreria.services;

import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import eeoc.tesoreria.Jwt.AuthResponse;
import eeoc.tesoreria.Jwt.CookieSesion;
import eeoc.tesoreria.Jwt.JwtService;
import eeoc.tesoreria.config.LimitadorIntentos;
import eeoc.tesoreria.dtos.RegistroCensoRequest;
import eeoc.tesoreria.dtos.UsuarioResponse;
import eeoc.tesoreria.entities.Filial;
import eeoc.tesoreria.entities.Hermano;
import eeoc.tesoreria.entities.Usuario;
import eeoc.tesoreria.enums.EstadoHermano;
import eeoc.tesoreria.repositories.FilialRepository;
import eeoc.tesoreria.repositories.HermanoRepository;
import eeoc.tesoreria.repositories.UsuarioRepository;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CensoService {

    private static final String MENSAJE_NO_VERIFICADO =
            "No pudimos verificar tu identidad. Revisa tu DNI y tu fecha de nacimiento, "
                    + "o comunícate con Tesorería.";

    private final HermanoRepository hermanoRepository;
    private final FilialRepository filialRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CookieSesion cookieSesion;
    private final LimitadorIntentos limitador;

    /**
     * Tres casos:
     *  1. DNI precargado sin cuenta: se verifica con la fecha de nacimiento, se actualizan sus datos y define su clave.
     *  2. DNI con acceso reiniciado por Tesorería: igual que el caso 1, define una clave nueva.
     *  3. DNI que no existe: entra directo como hermano nuevo.
     */
    @Transactional
    public AuthResponse registrar(RegistroCensoRequest request, HttpServletResponse response) {
        String dni = request.dni().trim();
        String claveLimitador = "registro:" + dni;
        limitador.verificar(claveLimitador);

        Hermano hermano = hermanoRepository.findByDni(dni).orElse(null);
        Usuario usuario;

        if (hermano == null) {
            hermano = hermanoRepository.save(nuevoHermano(request, dni));
            usuario = crearUsuario(hermano, request.clave());
        } else {
            if (!hermano.getFechaNacimiento().equals(request.fechaNacimiento())) {
                limitador.registrarFallo(claveLimitador);
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, MENSAJE_NO_VERIFICADO);
            }
            if (hermano.getEstado() == EstadoHermano.INACTIVO) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Tu registro está inactivo. Comunícate con Tesorería.");
            }
            Usuario existente = usuarioRepository.findByHermanoId(hermano.getId()).orElse(null);
            if (existente != null && !existente.isDebeCambiarClave()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Este DNI ya tiene una cuenta. Ingresa con tu clave; si la olvidaste, "
                                + "pide a Tesorería que reinicie tu acceso.");
            }
            actualizarDatos(hermano, request);
            if (existente == null) {
                usuario = crearUsuario(hermano, request.clave());
            } else {
                existente.setClaveHash(passwordEncoder.encode(request.clave()));
                existente.setDebeCambiarClave(false);
                existente.setIntentosFallidos((short) 0);
                existente.setBloqueadoHasta(null);
                usuario = existente;
            }
        }

        limitador.limpiar(claveLimitador);
        usuario.setUltimoAcceso(Instant.now());
        cookieSesion.emitir(response, jwtService.getToken(usuario));
        return new AuthResponse(UsuarioResponse.from(usuario));
    }

    private Hermano nuevoHermano(RegistroCensoRequest r, String dni) {
        Filial filial = filialRepository.findById(r.filialId())
                .filter(Filial::isActiva)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "La filial indicada no existe."));
        return Hermano.builder()
                .filial(filial)
                .nombreCompleto(r.nombreCompleto().trim())
                .dni(dni)
                .fechaNacimiento(r.fechaNacimiento())
                .telefono(r.telefono().trim())
                .correo(normalizarCorreo(r.correo()))
                .direccion(r.direccion().trim())
                .refNombre(r.refNombre().trim())
                .refTelefono(r.refTelefono().trim())
                .consentimientoDatos(true)
                .fechaConsentimiento(Instant.now())
                .build(); // tipoMiembro = HERMANO y estado = ACTIVO por defecto: entra directo
    }

    /** No toca DNI, fecha de nacimiento, filial, rol ni estado: esos los controla Tesorería. */
    private void actualizarDatos(Hermano h, RegistroCensoRequest r) {
        h.setNombreCompleto(r.nombreCompleto().trim());
        h.setTelefono(r.telefono().trim());
        h.setCorreo(normalizarCorreo(r.correo()));
        h.setDireccion(r.direccion().trim());
        h.setRefNombre(r.refNombre().trim());
        h.setRefTelefono(r.refTelefono().trim());
        h.setConsentimientoDatos(true);
        h.setFechaConsentimiento(Instant.now());
        if (h.getEstado() == EstadoHermano.PENDIENTE) {
            h.setEstado(EstadoHermano.ACTIVO);
        }
    }

    private Usuario crearUsuario(Hermano hermano, String clave) {
        return usuarioRepository.save(Usuario.builder()
                .hermano(hermano)
                .claveHash(passwordEncoder.encode(clave))
                .build());
    }

    private String normalizarCorreo(String correo) {
        return (correo == null || correo.isBlank()) ? null : correo.trim().toLowerCase();
    }
}