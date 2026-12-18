package eeoc.tesoreria.services;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import eeoc.tesoreria.Jwt.AuthResponse;
import eeoc.tesoreria.Jwt.CookieSesion;
import eeoc.tesoreria.Jwt.JwtService;
import eeoc.tesoreria.Jwt.LoginRequest;
import eeoc.tesoreria.dtos.CambioClaveRequest;
import eeoc.tesoreria.dtos.UsuarioResponse;
import eeoc.tesoreria.entities.Usuario;
import eeoc.tesoreria.enums.RolUsuario;
import eeoc.tesoreria.repositories.UsuarioRepository;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final int MAXIMO_INTENTOS = 5;
    private static final Duration BLOQUEO = Duration.ofMinutes(15);

    private final UsuarioRepository usuarioRepository;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CookieSesion cookieSesion;

   // noRollbackFor: el contador de intentos fallidos debe guardarse aunque el login termine en error.
@Transactional(noRollbackFor = ResponseStatusException.class)
public AuthResponse login(LoginRequest dto, HttpServletResponse response) {
    String dni = dto.dni().trim();
    Usuario usuario = usuarioRepository.findByHermanoDni(dni).orElse(null);

    if (usuario != null && !usuario.isAccountNonLocked()) {
        throw new ResponseStatusException(HttpStatus.LOCKED,
                "Cuenta bloqueada por intentos fallidos. Intenta de nuevo en unos minutos.");
    }

    try {
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(dni, dto.clave()));
    } catch (DisabledException e) {
        throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Tu acceso está inactivo. Comunícate con Tesorería.");
    } catch (LockedException e) {
        throw new ResponseStatusException(HttpStatus.LOCKED,
                "Cuenta bloqueada por intentos fallidos. Intenta de nuevo en unos minutos.");
    } catch (AuthenticationException e) {
        registrarFallo(usuario);
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "DNI o clave incorrectos.");
    }

    // Si la autenticación pasó, el usuario existe; esta guarda solo cubre el caso imposible.
    if (usuario == null) {
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "DNI o clave incorrectos.");
    }

    usuario.setIntentosFallidos((short) 0);
    usuario.setBloqueadoHasta(null);
    usuario.setUltimoAcceso(Instant.now());
    cookieSesion.emitir(response, jwtService.getToken(usuario));
    return new AuthResponse(UsuarioResponse.from(usuario));
}

    private void registrarFallo(Usuario usuario) {
        if (usuario == null) {
            return;
        }
        short intentos = (short) (usuario.getIntentosFallidos() + 1);
        if (intentos >= MAXIMO_INTENTOS) {
            usuario.setBloqueadoHasta(Instant.now().plus(BLOQUEO));
            intentos = 0;
        }
        usuario.setIntentosFallidos(intentos);
    }

    public void logout(HttpServletResponse response) {
        cookieSesion.borrar(response);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse getMyProfile() {
        return UsuarioResponse.from(getUsuarioAutenticado());
    }

    @Transactional
    public UsuarioResponse cambiarClave(CambioClaveRequest request) {
        Usuario usuario = getUsuarioAutenticado();
        if (!passwordEncoder.matches(request.claveActual(), usuario.getClaveHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La clave actual no es correcta.");
        }
        usuario.setClaveHash(passwordEncoder.encode(request.claveNueva()));
        return UsuarioResponse.from(usuario);
    }

    /**
     * "Olvidé mi clave": Tesorería reinicia el acceso. El hermano vuelve a activarse en el formulario
     * del censo con su DNI y fecha de nacimiento. No se borra el usuario porque sus pagos lo referencian.
     */
    @Transactional
    public void reiniciarAcceso(Long hermanoId) {
        Usuario usuario = usuarioRepository.findByHermanoId(hermanoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Ese hermano todavía no tiene cuenta."));
        if (usuario.getRol() != RolUsuario.HERMANO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El acceso de Tesorería no se reinicia desde aquí.");
        }
        usuario.setClaveHash(passwordEncoder.encode(UUID.randomUUID().toString()));
        usuario.setDebeCambiarClave(true);
        usuario.setIntentosFallidos((short) 0);
        usuario.setBloqueadoHasta(null);
    }

    /** Recarga al usuario de la sesión: el principal del token queda fuera de transacción. */
    public Usuario getUsuarioAutenticado() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Usuario principal)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión no válida para esta operación");
        }
        return usuarioRepository.findByHermanoDni(principal.getUsername())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));
    }
}