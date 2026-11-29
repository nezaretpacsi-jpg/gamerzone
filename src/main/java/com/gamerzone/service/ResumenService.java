package com.gamerzone.service;

import com.gamerzone.dto.ResumenVentasResponse;
import com.gamerzone.dto.ResumenVentasResponse.ProductoVendido;
import com.gamerzone.dto.ResumenVentasResponse.VentaDia;
import com.gamerzone.model.EstadoPedido;
import com.gamerzone.model.Pedido;
import com.gamerzone.model.Producto;
import com.gamerzone.model.Rol;
import com.gamerzone.repository.PedidoDetalleRepository;
import com.gamerzone.repository.PedidoRepository;
import com.gamerzone.repository.ProductoRepository;
import com.gamerzone.repository.UsuarioRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ResumenService {

    // Los pedidos cancelados no cuentan como venta
    private static final EstadoPedido EXCLUIDO = EstadoPedido.CANCELADO;
    private static final int STOCK_BAJO = 5;
    private static final int DIAS = 7;
    private static final int TOP = 5;

    private final PedidoRepository pedidoRepository;
    private final PedidoDetalleRepository detalleRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    public ResumenService(PedidoRepository pedidoRepository,
                          PedidoDetalleRepository detalleRepository,
                          ProductoRepository productoRepository,
                          UsuarioRepository usuarioRepository) {
        this.pedidoRepository = pedidoRepository;
        this.detalleRepository = detalleRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public ResumenVentasResponse resumen() {
        BigDecimal totalVendido = pedidoRepository.sumarTotalExcepto(EXCLUIDO);
        if (totalVendido == null) {
            totalVendido = BigDecimal.ZERO;
        }

        Map<String, Long> porEstado = new LinkedHashMap<>();
        for (EstadoPedido estado : EstadoPedido.values()) {
            porEstado.put(estado.name(), pedidoRepository.countByEstado(estado));
        }

        Long unidades = detalleRepository.sumarUnidadesExcepto(EXCLUIDO);

        List<Producto> activos = productoRepository.findByActivoTrueOrderByIdDesc();
        long stockBajo = activos.stream().filter(p -> p.getStock() <= STOCK_BAJO).count();

        long clientes = usuarioRepository.findAll().stream()
                .filter(u -> u.getRol() == Rol.USER).count();

        return new ResumenVentasResponse(
                totalVendido,
                pedidoRepository.count(),
                porEstado.get(EstadoPedido.PENDIENTE.name()),
                unidades == null ? 0 : unidades,
                clientes,
                activos.size(),
                stockBajo,
                porEstado,
                ventasUltimosDias(),
                masVendidos());
    }

    // Ventas de los últimos 7 días (incluido hoy), día por día; los días sin ventas aparecen en cero
    private List<VentaDia> ventasUltimosDias() {
        LocalDate desde = LocalDate.now().minusDays(DIAS - 1);
        List<Pedido> recientes = pedidoRepository
                .findByFechaPedidoGreaterThanEqualAndEstadoNot(desde.atStartOfDay(), EXCLUIDO);

        List<VentaDia> dias = new ArrayList<>();
        for (int i = 0; i < DIAS; i++) {
            LocalDate dia = desde.plusDays(i);
            List<Pedido> delDia = recientes.stream()
                    .filter(p -> p.getFechaPedido().toLocalDate().equals(dia))
                    .toList();
            BigDecimal total = delDia.stream()
                    .map(Pedido::getTotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            dias.add(new VentaDia(dia.toString(), delDia.size(), total));
        }
        return dias;
    }

    private List<ProductoVendido> masVendidos() {
        return detalleRepository.masVendidos(EXCLUIDO, PageRequest.of(0, TOP)).stream()
                .map(f -> new ProductoVendido(
                        (Long) f[0],
                        (String) f[1],
                        ((Number) f[2]).longValue(),
                        (BigDecimal) f[3]))
                .toList();
    }
}