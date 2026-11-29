package com.gamerzone.dto;

import com.gamerzone.model.Pedido;

import java.math.BigDecimal;
import java.util.List;

public record PedidoResponse(
        Long id,
        String fecha,
        String estado,
        BigDecimal total,
        int totalUnidades,
        String direccionEnvio,
        String telefono,
        String clienteNombre,
        String clienteEmail,
        String metodoPago,
        String estadoPago,
        String ultimosDigitos,
        String codigoOperacion,
        List<Linea> lineas
) {

    public record Linea(
            Long productoId,
            String nombre,
            String imagenUrl,
            BigDecimal precioUnitario,
            int cantidad,
            BigDecimal subtotal
    ) {
    }

    public static PedidoResponse de(Pedido p) {
        List<Linea> lineas = p.getDetalles().stream()
                .map(d -> new Linea(
                        d.getProducto().getId(),
                        d.getNombreProducto(),
                        d.getProducto().getImagenUrl(),
                        d.getPrecioUnitario(),
                        d.getCantidad(),
                        d.getSubtotal()))
                .toList();

        int unidades = lineas.stream().mapToInt(Linea::cantidad).sum();

        return new PedidoResponse(
                p.getId(),
                p.getFechaPedido().toString(),
                p.getEstado().name(),
                p.getTotal(),
                unidades,
                p.getDireccionEnvio(),
                p.getTelefono(),
                p.getUsuario().getNombre(),
                p.getUsuario().getEmail(),
                p.getMetodoPago() == null ? null : p.getMetodoPago().name(),
                p.getEstadoPago() == null ? null : p.getEstadoPago().name(),
                p.getUltimosDigitos(),
                p.getCodigoOperacion(),
                lineas);
    }
}