package com.gamerzone.dto;

import com.gamerzone.model.MetodoPago;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PedidoRequest(

        @NotBlank(message = "La dirección de entrega es obligatoria")
        @Size(min = 5, max = 255, message = "La dirección debe tener entre 5 y 255 caracteres")
        String direccionEnvio,

        @NotBlank(message = "El teléfono es obligatorio")
        @Pattern(regexp = "^[0-9+\\-() ]{7,20}$", message = "El teléfono no es válido (solo números, de 7 a 20 caracteres)")
        String telefono,

        @NotNull(message = "Selecciona un método de pago")
        MetodoPago metodoPago,

        // Solo los últimos 4 dígitos. El número completo de la tarjeta nunca llega al servidor.
        @Pattern(regexp = "^\\d{4}$", message = "Los datos del pago no son válidos")
        String ultimosDigitos
) {
}