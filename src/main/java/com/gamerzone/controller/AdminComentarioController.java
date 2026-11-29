package com.gamerzone.controller;

import com.gamerzone.dto.ComentarioResponse;
import com.gamerzone.service.ComentarioService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

// Todo lo que está bajo /api/admin/ ya está reservado para ADMIN en SecurityConfig
@RestController
@RequestMapping("/api/admin/comentarios")
public class AdminComentarioController {

    private final ComentarioService comentarioService;

    public AdminComentarioController(ComentarioService comentarioService) {
        this.comentarioService = comentarioService;
    }

    @GetMapping
    public List<ComentarioResponse> listar() {
        return comentarioService.listarTodos();
    }

    @DeleteMapping("/{id}")
    public Map<String, String> eliminar(Authentication authentication, @PathVariable Long id) {
        comentarioService.eliminar(id, authentication.getName(), true);
        return Map.of("mensaje", "Comentario eliminado");
    }
}