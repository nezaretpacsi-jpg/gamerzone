package com.gamerzone.dto;

import java.util.List;

// Lo que ve la tienda al abrir un producto: promedio de estrellas, cantidad y la lista de comentarios
public record ComentariosProductoResponse(
        double promedio,
        int total,
        List<ComentarioResponse> comentarios
) {
}