package com.gamerzone.service;

import com.gamerzone.dto.PedidoResponse;
import com.gamerzone.model.EstadoPago;
import com.gamerzone.model.EstadoPedido;
import com.gamerzone.model.MetodoPago;
import com.gamerzone.model.Pedido;
import com.gamerzone.model.PedidoDetalle;
import com.gamerzone.repository.PedidoRepository;
import com.gamerzone.repository.ProductoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class AdminPedidoService {

    private final PedidoRepository pedidoRepository;
    private final ProductoRepository productoRepository;

    public AdminPedidoService(PedidoRepository pedidoRepository, ProductoRepository productoRepository) {
        this.pedidoRepository = pedidoRepository;
        this.productoRepository = productoRepository;
    }

    // Todas las compras de la tienda, de la más reciente a la más antigua
    @Transactional(readOnly = true)
    public List<PedidoResponse> listar() {
        return pedidoRepository.findAllByOrderByFechaPedidoDesc()
                .stream().map(PedidoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public PedidoResponse obtener(Long id) {
        return PedidoResponse.de(buscar(id));
    }

    // Cambia el estado del pedido. Si se cancela, el stock se devuelve y un pago ya hecho pasa a reembolsado.
    @Transactional
    public PedidoResponse cambiarEstado(Long id, EstadoPedido nuevo) {
        Pedido pedido = buscar(id);
        validarCambio(pedido.getEstado(), nuevo);

        if (nuevo == EstadoPedido.CANCELADO) {
            for (PedidoDetalle detalle : pedido.getDetalles()) {
                productoRepository.devolverStock(detalle.getProducto().getId(), detalle.getCantidad());
            }
            if (pedido.getEstadoPago() == EstadoPago.PAGADO) {
                pedido.setEstadoPago(EstadoPago.REEMBOLSADO);
            }
        }

        // En pago contra entrega, el cliente paga al recibir el pedido
        if (nuevo == EstadoPedido.ENTREGADO
                && pedido.getMetodoPago() == MetodoPago.CONTRA_ENTREGA
                && pedido.getEstadoPago() == EstadoPago.PENDIENTE) {
            pedido.setEstadoPago(EstadoPago.PAGADO);
        }

        pedido.setEstado(nuevo);
        return PedidoResponse.de(pedidoRepository.save(pedido));
    }

    private Pedido buscar(Long id) {
        return pedidoRepository.findWithDetallesById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido no encontrado"));
    }

    private void validarCambio(EstadoPedido actual, EstadoPedido nuevo) {
        if (actual == nuevo) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El pedido ya está en ese estado");
        }
        if (actual == EstadoPedido.ENTREGADO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Un pedido entregado ya no se puede modificar");
        }
        if (actual == EstadoPedido.CANCELADO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Un pedido cancelado ya no se puede modificar");
        }
        // Solo se puede avanzar (Pendiente → Confirmado → Enviado → Entregado); cancelar siempre es posible
        if (nuevo != EstadoPedido.CANCELADO && nuevo.ordinal() < actual.ordinal()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No se puede retroceder el estado de un pedido");
        }
    }
}