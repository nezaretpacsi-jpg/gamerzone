package com.gamerzone.repository;

import com.gamerzone.model.CarritoItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CarritoItemRepository extends JpaRepository<CarritoItem, Long> {

    List<CarritoItem> findByUsuarioIdOrderByIdAsc(Long usuarioId);

    Optional<CarritoItem> findByUsuarioIdAndProductoId(Long usuarioId, Long productoId);

    // Vacía el carrito del usuario (se usa al confirmar una compra)
    void deleteByUsuarioId(Long usuarioId);
}