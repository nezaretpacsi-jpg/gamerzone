package com.gamerzone.controller;

import com.gamerzone.dto.AgregarCarritoRequest;
import com.gamerzone.dto.CantidadRequest;
import com.gamerzone.dto.CarritoResponse;
import com.gamerzone.service.CarritoService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Todo lo que está bajo /api/cliente/ exige sesión iniciada (ver SecurityConfig).
// El carrito siempre es el del usuario que tiene la sesión: nadie puede ver ni tocar el de otro.
@RestController
@RequestMapping("/api/cliente/carrito")
public class CarritoController {

    private final CarritoService carritoService;

    public CarritoController(CarritoService carritoService) {
        this.carritoService = carritoService;
    }

    @GetMapping
    public CarritoResponse ver(Authentication authentication) {
        return carritoService.ver(authentication.getName());
    }

    @PostMapping
    public CarritoResponse agregar(Authentication authentication,
                                   @Valid @RequestBody AgregarCarritoRequest datos) {
        return carritoService.agregar(authentication.getName(), datos);
    }

    @PutMapping("/{productoId}")
    public CarritoResponse actualizar(Authentication authentication,
                                      @PathVariable Long productoId,
                                      @Valid @RequestBody CantidadRequest datos) {
        return carritoService.actualizar(authentication.getName(), productoId, datos.cantidad());
    }

    @DeleteMapping("/{productoId}")
    public CarritoResponse quitar(Authentication authentication, @PathVariable Long productoId) {
        return carritoService.quitar(authentication.getName(), productoId);
    }

    @DeleteMapping
    public CarritoResponse vaciar(Authentication authentication) {
        return carritoService.vaciar(authentication.getName());
    }
}