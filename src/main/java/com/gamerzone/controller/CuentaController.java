package com.gamerzone.controller;

import com.gamerzone.dto.CambiarPasswordRequest;
import com.gamerzone.service.CuentaService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

// Todo lo que está bajo /api/cliente/ exige sesión iniciada; sirve para clientes y administrador
@RestController
@RequestMapping("/api/cliente/cuenta")
public class CuentaController {

    private final CuentaService cuentaService;

    public CuentaController(CuentaService cuentaService) {
        this.cuentaService = cuentaService;
    }

    @PostMapping("/password")
    public Map<String, String> cambiarPassword(Authentication authentication,
                                               @Valid @RequestBody CambiarPasswordRequest datos) {
        cuentaService.cambiarPassword(authentication.getName(), datos.actual(), datos.nueva());
        return Map.of("mensaje", "Contraseña actualizada correctamente");
    }
}