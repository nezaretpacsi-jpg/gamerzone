package com.gamerzone.dto;

import com.gamerzone.model.EstadoPedido;
import jakarta.validation.constraints.NotNull;

public record EstadoPedidoRequest(

        @NotNull(message = "Falta indicar el nuevo estado")
        EstadoPedido estado
) {
}   