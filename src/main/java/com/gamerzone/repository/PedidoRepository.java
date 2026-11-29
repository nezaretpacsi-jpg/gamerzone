package com.gamerzone.repository;

import com.gamerzone.model.EstadoPedido;
import com.gamerzone.model.Pedido;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

// El EntityGraph carga junto con el pedido sus productos, para poder leerlos sin errores
public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    // Los pedidos de un cliente (lo que ve el cliente en "Mis pedidos")
    @EntityGraph(attributePaths = "detalles")
    List<Pedido> findByUsuarioIdOrderByFechaPedidoDesc(Long usuarioId);

    // Todos los pedidos (lo que ve el administrador)
    @EntityGraph(attributePaths = "detalles")
    List<Pedido> findAllByOrderByFechaPedidoDesc();

    @EntityGraph(attributePaths = "detalles")
    Optional<Pedido> findWithDetallesById(Long id);

    // ===== Estadísticas para el administrador =====

    long countByEstado(EstadoPedido estado);

    // Suma de los totales de todos los pedidos, excepto los del estado indicado (los cancelados)
    @Query("select sum(p.total) from Pedido p where p.estado <> :excluido")
    BigDecimal sumarTotalExcepto(@Param("excluido") EstadoPedido excluido);

    // Por cada usuario: [id del usuario, cantidad de pedidos, total gastado]
    @Query("select p.usuario.id, count(p), sum(p.total) from Pedido p "
            + "where p.estado <> :excluido group by p.usuario.id")
    List<Object[]> resumenPorUsuario(@Param("excluido") EstadoPedido excluido);

    // Pedidos desde una fecha, sin contar los del estado indicado
    List<Pedido> findByFechaPedidoGreaterThanEqualAndEstadoNot(LocalDateTime desde, EstadoPedido estado);
}