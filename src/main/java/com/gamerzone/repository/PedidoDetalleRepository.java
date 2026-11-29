package com.gamerzone.repository;

import com.gamerzone.model.EstadoPedido;
import com.gamerzone.model.PedidoDetalle;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PedidoDetalleRepository extends JpaRepository<PedidoDetalle, Long> {

    // Total de unidades vendidas, sin contar los pedidos del estado indicado (los cancelados)
    @Query("select sum(d.cantidad) from PedidoDetalle d where d.pedido.estado <> :excluido")
    Long sumarUnidadesExcepto(@Param("excluido") EstadoPedido excluido);

    // Por cada producto: [id, nombre, unidades vendidas, total vendido], de mayor a menor venta
    @Query("select d.producto.id, max(d.nombreProducto), sum(d.cantidad), sum(d.subtotal) "
            + "from PedidoDetalle d where d.pedido.estado <> :excluido "
            + "group by d.producto.id order by sum(d.cantidad) desc")
    List<Object[]> masVendidos(@Param("excluido") EstadoPedido excluido, Pageable limite);
}