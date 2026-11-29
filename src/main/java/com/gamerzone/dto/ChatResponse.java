package com.gamerzone.dto;

import java.math.BigDecimal;
import java.util.List;

public record ChatResponse(
        String respuesta,
        List<String> sugerencias,
        List<ProductoChat> productos,
        List<EnlaceChat> enlaces
) {

    // Datos mínimos de un producto para mostrarlo como tarjeta dentro del chat
    public record ProductoChat(
            Long id,
            String nombre,
            BigDecimal precio,
            BigDecimal precioAnterior,
            int stock,
            String etiqueta,
            String imagenUrl
    ) {
    }

    public record EnlaceChat(String texto, String url) {
    }
}