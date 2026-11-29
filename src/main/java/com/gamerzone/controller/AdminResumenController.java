package com.gamerzone.controller;

import com.gamerzone.dto.ResumenVentasResponse;
import com.gamerzone.service.ResumenService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Todo lo que está bajo /api/admin/ ya está reservado para ADMIN en SecurityConfig
@RestController
@RequestMapping("/api/admin/resumen")
public class AdminResumenController {

    private final ResumenService resumenService;

    public AdminResumenController(ResumenService resumenService) {
        this.resumenService = resumenService;
    }

    @GetMapping
    public ResumenVentasResponse resumen() {
        return resumenService.resumen();
    }
}