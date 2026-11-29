package com.gamerzone.dto;

import com.gamerzone.model.Usuario;

import java.math.BigDecimal;

// Nunca incluye la contraseña
public record UsuarioAdminResponse(
        Long id,
        String nombre,
        String email,
        String rol,
        boolean activo,
        String fechaRegistro,
        long totalPedidos,
        BigDecimal totalGastado
) {

    public static UsuarioAdminResponse de(Usuario u, long totalPedidos, BigDecimal totalGastado) {
        return new UsuarioAdminResponse(
                u.getId(),
                u.getNombre(),
                u.getEmail(),
                u.getRol().name(),
                u.isActivo(),
                u.getFechaRegistro().toString(),
                totalPedidos,
                totalGastado);
    }
}