package com.gamerzone.repository;

import com.gamerzone.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    // Productos que ve el cliente en la tienda
    List<Producto> findByActivoTrueOrderByIdDesc();

    // Sirve para impedir borrar una categoría que todavía tiene productos
    long countByCategoriaId(Long categoriaId);

    // Descuenta stock en una sola operación en la base de datos.
    // Solo lo hace si el producto está activo y hay unidades suficientes; devuelve 0 si no pudo.
    @Modifying
    @Query("update Producto p set p.stock = p.stock - :cantidad "
            + "where p.id = :id and p.activo = true and p.stock >= :cantidad")
    int descontarStock(@Param("id") Long id, @Param("cantidad") int cantidad);

    // Devuelve unidades al stock (se usará al cancelar un pedido)
    @Modifying
    @Query("update Producto p set p.stock = p.stock + :cantidad where p.id = :id")
    int devolverStock(@Param("id") Long id, @Param("cantidad") int cantidad);
}