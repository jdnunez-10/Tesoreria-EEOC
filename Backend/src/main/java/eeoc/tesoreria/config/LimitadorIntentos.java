package eeoc.tesoreria.config;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class LimitadorIntentos {
    
    private static final int MAXIMO_FALLOS = 5;
    private static final Duration VENTANA = Duration.ofMinutes(15);
    private static final int TOPE_REGISTROS = 10_000;

    private record Registro(int fallos, Instant desde) {
    }

    private final Map<String, Registro> registros = new ConcurrentHashMap<>();

    public void verificar(String clave) {
        Registro registro = registros.get(clave);
        if (registro != null
                && registro.desde().plus(VENTANA).isAfter(Instant.now())
                && registro.fallos() >= MAXIMO_FALLOS) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiados intentos. Espera unos minutos o comunícate con Tesorería.");
        }
    }

    public void registrarFallo(String clave) {
        if (registros.size() > TOPE_REGISTROS) {
            registros.clear();
        }
        Instant ahora = Instant.now();
        registros.merge(clave, new Registro(1, ahora), (actual, nuevo) ->
                actual.desde().plus(VENTANA).isBefore(ahora)
                        ? nuevo
                        : new Registro(actual.fallos() + 1, actual.desde()));
    }

    public void limpiar(String clave) {
        registros.remove(clave);
    }
}
