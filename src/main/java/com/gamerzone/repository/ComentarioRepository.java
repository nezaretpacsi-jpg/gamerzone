package com.gamerzone.repository;

import com.gamerzone.model.Comentario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ComentarioRepository extends JpaRepository<Comentario, Long> {
    List<Comentario> findByProductoIdOrderByFechaDesc(Long productoId);
    boolean existsByProductoIdAndUsuarioId(Long productoId, Long usuarioId);
    List<Comentario> findAllByOrderByFechaDesc();
}
