package com.gamerzone.controller;

import com.gamerzone.dto.ConfiguracionRequest;
import com.gamerzone.dto.ConfiguracionResponse;
import com.gamerzone.service.ConfiguracionService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Todo lo que está bajo /api/admin/ ya está reservado para ADMIN en SecurityConfig
@RestController
@RequestMapping("/api/admin/configuracion")
public class AdminConfiguracionController {

    private final ConfiguracionService configuracionService;

    public AdminConfiguracionController(ConfiguracionService configuracionService) {
        this.configuracionService = configuracionService;
    }

    @GetMapping
    public ConfiguracionResponse obtener() {
        return ConfiguracionResponse.de(configuracionService.obtener());
    }

    @PutMapping
    public ConfiguracionResponse actualizar(@Valid @RequestBody ConfiguracionRequest datos) {
        return ConfiguracionResponse.de(configuracionService.actualizar(datos));
    }
}