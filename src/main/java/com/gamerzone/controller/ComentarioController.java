package com.gamerzone.controller;

import com.gamerzone.dto.ComentarioRequest;
import com.gamerzone.dto.ComentarioResponse;
import com.gamerzone.dto.ComentariosProductoResponse;
import com.gamerzone.service.ComentarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

// Leer comentarios es público (/api/public). Escribirlos o borrarlos exige sesión (/api/cliente)
@RestController
@RequestMapping("/api")
public class ComentarioController {

    private final ComentarioService comentarioService;

    public ComentarioController(ComentarioService comentarioService) {
        this.comentarioService = comentarioService;
    }

    @GetMapping("/public/productos/{id}/comentarios")
    public ComentariosProductoResponse listar(@PathVariable Long id, Authentication authentication) {
        return comentarioService.listarDeProducto(id, emailDe(authentication));
    }

    @PostMapping("/cliente/comentarios")
    public ResponseEntity<ComentarioResponse> crear(Authentication authentication,
                                                    @Valid @RequestBody ComentarioRequest datos) {
        ComentarioResponse creado = comentarioService.crear(authentication.getName(), datos);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @DeleteMapping("/cliente/comentarios/{id}")
    public Map<String, String> eliminar(Authentication authentication, @PathVariable Long id) {
        boolean esAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        comentarioService.eliminar(id, authentication.getName(), esAdmin);
        return Map.of("mensaje", "Comentario eliminado");
    }

    // Correo de quien tiene la sesión iniciada, o null si es un visitante
    private String emailDe(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return authentication.getName();
    }
}