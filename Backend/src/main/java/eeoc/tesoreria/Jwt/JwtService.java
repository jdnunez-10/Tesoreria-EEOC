package eeoc.tesoreria.Jwt;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import eeoc.tesoreria.entities.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;


@Service
public class JwtService {
    
 private static final long EXPIRATION_MS = 1000L * 60 * 60 * 10; // 10 horas
    private static final int LONGITUD_MINIMA_SECRETO = 32;

    /**
     * Secreto con el que se firma cada token de sesión. La firma evita que alguien
     * modifique el token y se haga pasar por otro hermano o por el tesorero.
     *
     * No tiene valor por defecto: si falta, la aplicación falla al arrancar en lugar
     * de usar una clave conocida.
     */
    private final SecretKey clave;

    public JwtService(@Value("${tesoreria.jwt.secret}") String secreto) {
        if (secreto == null || secreto.strip().length() < LONGITUD_MINIMA_SECRETO) {
            throw new IllegalStateException(
                    "tesoreria.jwt.secret debe tener al menos " + LONGITUD_MINIMA_SECRETO
                            + " caracteres. Genera una con: openssl rand -base64 48");
        }
        this.clave = Keys.hmacShaKeyFor(secreto.strip().getBytes(StandardCharsets.UTF_8));
    }

    public String getToken(Usuario usuario) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("hermanoId", usuario.getHermano().getId());
        claims.put("rol", usuario.getRol().name());
        claims.put("nombre", usuario.getHermano().getNombreCompleto());
        return getToken(claims, usuario);
    }

    public String getToken(Map<String, Object> claims, UserDetails usuario) {
        return Jwts.builder()
                .claims(claims)
                .subject(usuario.getUsername())
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + EXPIRATION_MS))
                .signWith(clave)
                .compact();
    }

    public String getUsernameFromToken(String token) {
        return getClaim(token, Claims::getSubject);
    }

    public Long getHermanoIdFromToken(String token) {
        return getClaim(token, claims -> claims.get("hermanoId", Long.class));
    }

    public String getRolFromToken(String token) {
        return getClaim(token, claims -> claims.get("rol", String.class));
    }

    public boolean isTokenValid(String token, UserDetails userDetails) {
        final String username = getUsernameFromToken(token);
        return username.equals(userDetails.getUsername()) && !isTokenExpired(token);
    }

    private Claims getAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(clave)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public <T> T getClaim(String token, Function<Claims, T> resolver) {
        return resolver.apply(getAllClaims(token));
    }

    private Date getExpiration(String token) {
        return getClaim(token, Claims::getExpiration);
    }

    private boolean isTokenExpired(String token) {
        return getExpiration(token).before(new Date());
    }
    
}
