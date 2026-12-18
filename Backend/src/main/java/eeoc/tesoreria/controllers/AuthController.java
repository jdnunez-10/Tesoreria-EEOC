package eeoc.tesoreria.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import eeoc.tesoreria.Jwt.AuthResponse;
import eeoc.tesoreria.Jwt.LoginRequest;
import eeoc.tesoreria.dtos.CambioClaveRequest;
import eeoc.tesoreria.dtos.RegistroCensoRequest;
import eeoc.tesoreria.dtos.UsuarioResponse;
import eeoc.tesoreria.services.AuthService;
import eeoc.tesoreria.services.CensoService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final CensoService censoService;

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest dto, HttpServletResponse response) {
        return ResponseEntity.ok(authService.login(dto, response));
    }

    /** Censo / activación: hermano nuevo o precargado que define su clave. Deja la sesión iniciada. */
    @PostMapping("/registro")
    public ResponseEntity<AuthResponse> registro(@Valid @RequestBody RegistroCensoRequest request,
            HttpServletResponse response) {
        return ResponseEntity.status(HttpStatus.CREATED).body(censoService.registrar(request, response));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletResponse response) {
        authService.logout(response);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public ResponseEntity<UsuarioResponse> getMyProfile() {
        return ResponseEntity.ok(authService.getMyProfile());
    }

    @PatchMapping("/clave")
    public ResponseEntity<UsuarioResponse> cambiarClave(@Valid @RequestBody CambioClaveRequest request) {
        return ResponseEntity.ok(authService.cambiarClave(request));
    }
}