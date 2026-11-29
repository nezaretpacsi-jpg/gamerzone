package com.gamerzone.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ComentarioRequest(

        @NotNull(message = "Falta indicar el producto")
        Long productoId,

        @NotNull(message = "Elige una calificación de 1 a 5 estrellas")
        @Min(value = 1, message = "La calificación va de 1 a 5 estrellas")
        @Max(value = 5, message = "La calificación va de 1 a 5 estrellas")
        Integer calificacion,

        @NotBlank(message = "Escribe tu comentario")
        @Size(max = 500, message = "El comentario no puede pasar de 500 caracteres")
        String texto
) {
}