package eeoc.tesoreria.Jwt;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletResponse;

@Component
public class CookieSesion {
    
    public static final String NOMBRE = "tesoreria_token";

    private static final long DURACION_SEGUNDOS = 10 * 60 * 60;

    // En producción (HTTPS) la cookie debe viajar solo por conexión segura. Se
    // deja configurable para no romper las pruebas locales por HTTP:
    @Value("${tesoreria.security.cookie-secure:false}")
    private boolean cookieSegura;

    public void emitir(HttpServletResponse response, String token) {
        response.addHeader(HttpHeaders.SET_COOKIE, construir(token, DURACION_SEGUNDOS));
    }

    public void borrar(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, construir("", 0));
    }

    private String construir(String valor, long maxAgeSegundos) {
        return ResponseCookie.from(NOMBRE, valor)
                // httpOnly evita que un script inyectado pueda leer el token.
                .httpOnly(true)
                .secure(cookieSegura)
                // Lax protege contra CSRF en peticiones desde otros sitios.
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAgeSegundos)
                .build()
                .toString();
    }

}
