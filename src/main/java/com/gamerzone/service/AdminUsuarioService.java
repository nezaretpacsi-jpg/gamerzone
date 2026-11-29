package com.gamerzone.service;

import com.gamerzone.dto.UsuarioAdminResponse;
import com.gamerzone.model.EstadoPedido;
import com.gamerzone.repository.PedidoRepository;
import com.gamerzone.repository.UsuarioRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminUsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PedidoRepository pedidoRepository;

    public AdminUsuarioService(UsuarioRepository usuarioRepository, PedidoRepository pedidoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.pedidoRepository = pedidoRepository;
    }

    // Todos los usuarios registrados, con cuántos pedidos hicieron y cuánto gastaron (sin contar cancelados)
    @Transactional(readOnly = true)
    public List<UsuarioAdminResponse> listar() {
        Map<Long, Object[]> compras = new HashMap<>();
        for (Object[] fila : pedidoRepository.resumenPorUsuario(EstadoPedido.CANCELADO)) {
            compras.put((Long) fila[0], fila);
        }

        return usuarioRepository.findAll(Sort.by(Sort.Direction.DESC, "id")).stream()
                .map(u -> {
                    Object[] fila = compras.get(u.getId());
                    long pedidos = fila == null ? 0 : ((Number) fila[1]).longValue();
                    BigDecimal gastado = fila == null ? BigDecimal.ZERO : (BigDecimal) fila[2];
                    return UsuarioAdminResponse.de(u, pedidos, gastado);
                })
                .toList();
    }
}