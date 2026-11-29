package com.gamerzone.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AgregarCarritoRequest(

        @NotNull(message = "Falta indicar el producto")
        Long productoId,

        // Si no se envía, se agrega 1 unidad
        @Min(value = 1, message = "La cantidad debe ser al menos 1")
        Integer cantidad
) {
}