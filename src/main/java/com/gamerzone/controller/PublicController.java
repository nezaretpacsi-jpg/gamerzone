package com.gamerzone.controller;

import com.gamerzone.dto.ProductoResponse;
import com.gamerzone.model.Categoria;
import com.gamerzone.dto.ComentarioResponse;
import com.gamerzone.service.CategoriaService;
import com.gamerzone.service.ComentarioService;
import com.gamerzone.service.ConfiguracionService;
import com.gamerzone.service.ProductoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import com.gamerzone.dto.ConfiguracionResponse;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Todo lo que está bajo /api/public/ es accesible sin iniciar sesión (ver SecurityConfig)
@RestController
@RequestMapping("/api/public")
public class PublicController {

    private final CategoriaService categoriaService;
    private final ProductoService productoService;
    private final ConfiguracionService configuracionService;
    private final ComentarioService comentarioService;

    public PublicController(CategoriaService categoriaService, ProductoService productoService, ConfiguracionService configuracionService, ComentarioService comentarioService) {
        this.categoriaService = categoriaService;
        this.productoService = productoService;
        this.configuracionService = configuracionService;
        this.comentarioService = comentarioService;
    }

    @GetMapping("/categorias")
    public List<Categoria> categorias() {
        return categoriaService.listar();
    }

    // Solo los productos marcados como visibles en la tienda
    @GetMapping("/productos")
    public List<ProductoResponse> productos() {
        return productoService.listarActivos().stream().map(ProductoResponse::de).toList();
    }
    @GetMapping("/configuracion")
    public ConfiguracionResponse configuracion() {
        return ConfiguracionResponse.de(configuracionService.obtener());
    }
    @GetMapping("/comentarios")
    public List<ComentarioResponse> comentarios() {
        return comentarioService.listarTodos();
    }
}
