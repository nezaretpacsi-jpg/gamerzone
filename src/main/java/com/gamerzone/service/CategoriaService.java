package com.gamerzone.service;

import com.gamerzone.dto.CategoriaRequest;
import com.gamerzone.model.Categoria;
import com.gamerzone.repository.CategoriaRepository;
import com.gamerzone.repository.ProductoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CategoriaService {

    private static final String ICONO_POR_DEFECTO = "🧩";

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    public CategoriaService(CategoriaRepository categoriaRepository, ProductoRepository productoRepository) {
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
    }

    public List<Categoria> listar() {
        return categoriaRepository.findAll(Sort.by("nombre"));
    }

    public Categoria crear(CategoriaRequest datos) {
        String nombre = datos.nombre().trim();
        if (categoriaRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una categoría con ese nombre");
        }
        Categoria categoria = new Categoria();
        aplicar(categoria, nombre, datos.icono());
        return categoriaRepository.save(categoria);
    }

    public Categoria actualizar(Long id, CategoriaRequest datos) {
        Categoria categoria = obtener(id);
        String nombre = datos.nombre().trim();
        if (categoriaRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una categoría con ese nombre");
        }
        aplicar(categoria, nombre, datos.icono());
        return categoriaRepository.save(categoria);
    }

    public void eliminar(Long id) {
        Categoria categoria = obtener(id);
        if (productoRepository.countByCategoriaId(id) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede eliminar: la categoría tiene productos asociados");
        }
        categoriaRepository.delete(categoria);
    }

    private Categoria obtener(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoría no encontrada"));
    }

    private void aplicar(Categoria categoria, String nombre, String icono) {
        categoria.setNombre(nombre);
        categoria.setIcono(icono == null || icono.isBlank() ? ICONO_POR_DEFECTO : icono.trim());
    }
}