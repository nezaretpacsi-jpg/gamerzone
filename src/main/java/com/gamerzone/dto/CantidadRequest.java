package com.gamerzone.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CantidadRequest(

        @NotNull(message = "Falta indicar la cantidad")
        @Min(value = 1, message = "La cantidad debe ser al menos 1")
        @Max(value = 99, message = "Máximo 99 unidades por producto")
        Integer cantidad
) {
}