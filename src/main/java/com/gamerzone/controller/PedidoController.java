package com.gamerzone.controller;

import com.gamerzone.dto.PedidoRequest;
import com.gamerzone.dto.PedidoResponse;
import com.gamerzone.service.PedidoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Todo lo que está bajo /api/cliente/ exige sesión iniciada (ver SecurityConfig)
@RestController
@RequestMapping("/api/cliente/pedidos")
public class PedidoController {

    private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    // Confirmar la compra con lo que hay en el carrito
    @PostMapping
    public ResponseEntity<PedidoResponse> crear(Authentication authentication,
                                                @Valid @RequestBody PedidoRequest datos) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(pedidoService.crear(authentication.getName(), datos));
    }

    @GetMapping
    public List<PedidoResponse> misPedidos(Authentication authentication) {
        return pedidoService.misPedidos(authentication.getName());
    }

    @GetMapping("/{id}")
    public PedidoResponse detalle(Authentication authentication, @PathVariable Long id) {
        return pedidoService.detalle(authentication.getName(), id);
    }
}