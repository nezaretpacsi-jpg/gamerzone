package com.gamerzone.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record ResumenVentasResponse(
        BigDecimal totalVendido,
        long totalPedidos,
        long pedidosPendientes,
        long unidadesVendidas,
        long clientesRegistrados,
        long productosActivos,
        long productosStockBajo,
        Map<String, Long> pedidosPorEstado,
        List<VentaDia> ultimosDias,
        List<ProductoVendido> masVendidos
) {

    public record VentaDia(String fecha, long pedidos, BigDecimal total) {
    }

    public record ProductoVendido(Long productoId, String nombre, long unidades, BigDecimal total) {
    }
}