package com.gamerzone.service;

import com.gamerzone.dto.ProductoRequest;
import com.gamerzone.model.Categoria;
import com.gamerzone.model.Producto;
import com.gamerzone.repository.CategoriaRepository;
import com.gamerzone.repository.ProductoRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final ArchivoService archivoService;

    public ProductoService(ProductoRepository productoRepository,
                           CategoriaRepository categoriaRepository,
                           ArchivoService archivoService) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.archivoService = archivoService;
    }

    // El administrador ve todos los productos, también los inactivos
    public List<Producto> listar() {
        return productoRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));
    }

    // La tienda solo muestra los productos activos
    public List<Producto> listarActivos() {
        return productoRepository.findByActivoTrueOrderByIdDesc();
    }

    public Producto obtener(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));
    }

    public Producto crear(ProductoRequest datos) {
        Producto producto = new Producto();
        aplicar(producto, datos);
        return productoRepository.save(producto);
    }

    public Producto actualizar(Long id, ProductoRequest datos) {
        Producto producto = obtener(id);
        aplicar(producto, datos);
        return productoRepository.save(producto);
    }

    public void eliminar(Long id) {
        Producto producto = obtener(id);
        try {
            productoRepository.delete(producto);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede eliminar: el producto tiene pedidos asociados. Desactívalo en su lugar");
        }
        // Solo si se eliminó de la base de datos, se borran sus imágenes y vídeos
        archivoService.borrarArchivosDe(producto);
    }

    // Copia los datos recibidos al producto, validando las reglas del negocio
    private void aplicar(Producto producto, ProductoRequest datos) {
        if (datos.precioAnterior() != null && datos.precioAnterior().compareTo(datos.precio()) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El precio anterior debe ser mayor que el precio actual");
        }

        Categoria categoria = categoriaRepository.findById(datos.categoriaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La categoría seleccionada no existe"));

        producto.setNombre(datos.nombre().trim());
        producto.setDescripcion(limpiar(datos.descripcion()));
        producto.setPrecio(datos.precio());
        producto.setPrecioAnterior(datos.precioAnterior());
        producto.setStock(datos.stock());
        producto.setEtiqueta(limpiar(datos.etiqueta()));
        producto.setDestacado(Boolean.TRUE.equals(datos.destacado()));
        producto.setActivo(datos.activo() == null || datos.activo());
        producto.setCategoria(categoria);
    }

    private String limpiar(String texto) {
        return (texto == null || texto.isBlank()) ? null : texto.trim();
    }
}