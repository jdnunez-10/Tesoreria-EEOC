package eeoc.tesoreria.controllers;


import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import eeoc.tesoreria.services.AuthService;
import lombok.RequiredArgsConstructor;

/** Solo Tesorería (ver SecurityConfig: /api/usuarios/**). */
@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final AuthService authService;

    @PostMapping("/{hermanoId}/reiniciar-acceso")
    public ResponseEntity<Void> reiniciarAcceso(@PathVariable Long hermanoId) {
        authService.reiniciarAcceso(hermanoId);
        return ResponseEntity.noContent().build();
    }
}