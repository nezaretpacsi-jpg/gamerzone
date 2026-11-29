package com.gamerzone.dto;

import com.gamerzone.model.Producto;

import java.math.BigDecimal;

public record ProductoResponse(
        Long id,
        String nombre,
        String descripcion,
        BigDecimal precio,
        BigDecimal precioAnterior,
        int stock,
        String etiqueta,
        boolean destacado,
        boolean activo,
        String imagenUrl,
        String videoUrl,
        Long categoriaId,
        String categoriaNombre
) {

    public static ProductoResponse de(Producto p) {
        return new ProductoResponse(
                p.getId(),
                p.getNombre(),
                p.getDescripcion(),
                p.getPrecio(),
                p.getPrecioAnterior(),
                p.getStock(),
                p.getEtiqueta(),
                p.isDestacado(),
                p.isActivo(),
                p.getImagenUrl(),
                p.getVideoUrl(),
                p.getCategoria().getId(),
                p.getCategoria().getNombre()
        );
    }
}