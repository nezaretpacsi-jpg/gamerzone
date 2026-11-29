package com.gamerzone.dto;

import com.gamerzone.model.ConfiguracionTienda;

public record ConfiguracionResponse(String correo, String telefono, String ubicacion) {

    public static ConfiguracionResponse de(ConfiguracionTienda c) {
        return new ConfiguracionResponse(c.getCorreo(), c.getTelefono(), c.getUbicacion());
    }
}