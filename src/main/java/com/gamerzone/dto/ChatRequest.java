package com.gamerzone.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatRequest(

        @NotBlank(message = "Escribe un mensaje")
        @Size(max = 300, message = "El mensaje no puede pasar de 300 caracteres")
        String mensaje
) {
}