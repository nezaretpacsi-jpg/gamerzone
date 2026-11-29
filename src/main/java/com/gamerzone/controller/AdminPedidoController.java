package com.gamerzone.controller;

import com.gamerzone.dto.EstadoPedidoRequest;
import com.gamerzone.dto.PedidoResponse;
import com.gamerzone.service.AdminPedidoService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Todo lo que está bajo /api/admin/ ya está reservado para ADMIN en SecurityConfig
@RestController
@RequestMapping("/api/admin/pedidos")
public class AdminPedidoController {

    private final AdminPedidoService adminPedidoService;

    public AdminPedidoController(AdminPedidoService adminPedidoService) {
        this.adminPedidoService = adminPedidoService;
    }

    @GetMapping
    public List<PedidoResponse> listar() {
        return adminPedidoService.listar();
    }

    @GetMapping("/{id}")
    public PedidoResponse obtener(@PathVariable Long id) {
        return adminPedidoService.obtener(id);
    }

    @PutMapping("/{id}/estado")
    public PedidoResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoPedidoRequest datos) {
        return adminPedidoService.cambiarEstado(id, datos.estado());
    }
}