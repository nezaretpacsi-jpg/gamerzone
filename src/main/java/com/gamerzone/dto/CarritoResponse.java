package com.gamerzone.dto;

import com.gamerzone.model.CarritoItem;
import com.gamerzone.model.Producto;

import java.math.BigDecimal;
import java.util.List;

public record CarritoResponse(List<Item> items, int totalUnidades, BigDecimal total) {

    // "disponible" es falso si el producto fue ocultado o si ya no hay stock suficiente
    public record Item(
            Long productoId,
            String nombre,
            String imagenUrl,
            BigDecimal precio,
            int cantidad,
            int stock,
            boolean disponible,
            BigDecimal subtotal
    ) {
    }

    public static CarritoResponse de(List<CarritoItem> carrito) {
        List<Item> items = carrito.stream().map(ci -> {
            Producto p = ci.getProducto();
            boolean disponible = p.isActivo() && ci.getCantidad() <= p.getStock();
            BigDecimal subtotal = p.getPrecio().multiply(BigDecimal.valueOf(ci.getCantidad()));
            return new Item(p.getId(), p.getNombre(), p.getImagenUrl(), p.getPrecio(),
                    ci.getCantidad(), p.getStock(), disponible, subtotal);
        }).toList();

        int unidades = items.stream().mapToInt(Item::cantidad).sum();

        // El total solo suma los productos que realmente se pueden comprar
        BigDecimal total = items.stream()
                .filter(Item::disponible)
                .map(Item::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new CarritoResponse(items, unidades, total);
    }
}