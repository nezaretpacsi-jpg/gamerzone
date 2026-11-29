package com.gamerzone.controller;

import com.gamerzone.dto.UsuarioAdminResponse;
import com.gamerzone.service.AdminUsuarioService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Todo lo que está bajo /api/admin/ ya está reservado para ADMIN en SecurityConfig
@RestController
@RequestMapping("/api/admin/usuarios")
public class AdminUsuarioController {

    private final AdminUsuarioService adminUsuarioService;

    public AdminUsuarioController(AdminUsuarioService adminUsuarioService) {
        this.adminUsuarioService = adminUsuarioService;
    }

    @GetMapping
    public List<UsuarioAdminResponse> listar() {
        return adminUsuarioService.listar();
    }
}