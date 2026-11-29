package com.gamerzone.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ConfiguracionRequest(

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no es válido")
        @Size(max = 150, message = "El correo no puede pasar de 150 caracteres")
        String correo,

        @NotBlank(message = "El teléfono es obligatorio")
        @Size(max = 30, message = "El teléfono no puede pasar de 30 caracteres")
        @Pattern(regexp = "^[0-9+()\\-\\s]*$",
                message = "El teléfono solo puede tener números, espacios, +, - y paréntesis")
        String telefono,

        @NotBlank(message = "La ubicación es obligatoria")
        @Size(max = 100, message = "La ubicación no puede pasar de 100 caracteres")
        String ubicacion
) {
}