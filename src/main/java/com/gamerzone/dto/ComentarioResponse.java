package com.gamerzone.dto;

import com.gamerzone.model.Comentario;

public record ComentarioResponse(
        Long id,
        Long productoId,
        String productoNombre,
        String autor,
        int calificacion,
        String texto,
        String fecha,
        boolean mio
) {

    // "mio" indica si el comentario es de la persona que lo está viendo (así puede borrarlo)
    public static ComentarioResponse de(Comentario c, boolean mio) {
        return new ComentarioResponse(
                c.getId(),
                c.getProducto().getId(),
                c.getProducto().getNombre(),
                c.getUsuario().getNombre(),
                c.getCalificacion(),
                c.getTexto(),
                c.getFecha().toString(),
                mio
        );
    }
}