package com.gamerzone.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProductoRequest(

        @NotBlank(message = "El nombre del producto es obligatorio")
        @Size(max = 150, message = "El nombre no puede pasar de 150 caracteres")
        String nombre,

        @Size(max = 1000, message = "La descripción no puede pasar de 1000 caracteres")
        String descripcion,

        @NotNull(message = "El precio es obligatorio")
        @DecimalMin(value = "0.0", inclusive = false, message = "El precio debe ser mayor que 0")
        @Digits(integer = 8, fraction = 2, message = "El precio no es válido (máximo 2 decimales)")
        BigDecimal precio,

        @Digits(integer = 8, fraction = 2, message = "El precio anterior no es válido (máximo 2 decimales)")
        BigDecimal precioAnterior,

        @NotNull(message = "El stock es obligatorio")
        @Min(value = 0, message = "El stock no puede ser negativo")
        Integer stock,

        @Size(max = 20, message = "La etiqueta no puede pasar de 20 caracteres")
        String etiqueta,

        Boolean destacado,

        Boolean activo,

        @NotNull(message = "Selecciona una categoría")
        Long categoriaId
) {
}