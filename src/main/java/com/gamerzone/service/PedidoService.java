package com.gamerzone.service;

import com.gamerzone.dto.PedidoRequest;
import com.gamerzone.dto.PedidoResponse;
import com.gamerzone.model.CarritoItem;
import com.gamerzone.model.EstadoPago;
import com.gamerzone.model.EstadoPedido;
import com.gamerzone.model.MetodoPago;
import com.gamerzone.model.Pedido;
import com.gamerzone.model.PedidoDetalle;
import com.gamerzone.model.Producto;
import com.gamerzone.model.Usuario;
import com.gamerzone.repository.CarritoItemRepository;
import com.gamerzone.repository.PedidoRepository;
import com.gamerzone.repository.ProductoRepository;
import com.gamerzone.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class PedidoService {

    private final SecureRandom azar = new SecureRandom();

    private final PedidoRepository pedidoRepository;
    private final CarritoItemRepository carritoRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    public PedidoService(PedidoRepository pedidoRepository,
                         CarritoItemRepository carritoRepository,
                         ProductoRepository productoRepository,
                         UsuarioRepository usuarioRepository) {
        this.pedidoRepository = pedidoRepository;
        this.carritoRepository = carritoRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // Convierte el carrito del usuario en un pedido. Si algo falla, no se guarda nada (ni se toca el stock).
    @Transactional
    public PedidoResponse crear(String email, PedidoRequest datos) {
        Usuario usuario = usuario(email);

        // El pago es simulado: Yape, Plin y tarjeta se aprueban al instante; contra entrega queda pendiente
        MetodoPago metodo = datos.metodoPago();
        boolean pagoEnLinea = metodo != MetodoPago.CONTRA_ENTREGA;
        if (pagoEnLinea && datos.ultimosDigitos() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Faltan los datos del pago");
        }

        List<CarritoItem> items = new ArrayList<>(
                carritoRepository.findByUsuarioIdOrderByIdAsc(usuario.getId()));
        if (items.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tu carrito está vacío");
        }

        // Siempre en el mismo orden, para que dos compras simultáneas no se bloqueen entre sí
        items.sort(Comparator.comparing(i -> i.getProducto().getId()));

        Pedido pedido = new Pedido();
        pedido.setUsuario(usuario);
        pedido.setEstado(EstadoPedido.PENDIENTE);
        pedido.setDireccionEnvio(datos.direccionEnvio().trim());
        pedido.setTelefono(datos.telefono().trim());
        pedido.setMetodoPago(metodo);
        if (pagoEnLinea) {
            pedido.setEstadoPago(EstadoPago.PAGADO);
            pedido.setUltimosDigitos(datos.ultimosDigitos());
            pedido.setCodigoOperacion(generarCodigoOperacion());
        } else {
            pedido.setEstadoPago(EstadoPago.PENDIENTE);
        }

        BigDecimal total = BigDecimal.ZERO;
        for (CarritoItem item : items) {
            Producto producto = item.getProducto();

            // Descuento atómico: si no hay stock suficiente o el producto fue ocultado, devuelve 0
            int filas = productoRepository.descontarStock(producto.getId(), item.getCantidad());
            if (filas == 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "«" + producto.getNombre() + "» ya no está disponible en la cantidad que pediste. "
                                + "Revisa tu carrito y vuelve a intentarlo");
            }

            // Se copian el nombre y el precio del momento de la compra
            PedidoDetalle detalle = new PedidoDetalle();
            detalle.setProducto(producto);
            detalle.setNombreProducto(producto.getNombre());
            detalle.setPrecioUnitario(producto.getPrecio());
            detalle.setCantidad(item.getCantidad());
            BigDecimal subtotal = producto.getPrecio().multiply(BigDecimal.valueOf(item.getCantidad()));
            detalle.setSubtotal(subtotal);
            pedido.agregarDetalle(detalle);

            total = total.add(subtotal);
        }
        pedido.setTotal(total);

        Pedido guardado = pedidoRepository.save(pedido);
        carritoRepository.deleteByUsuarioId(usuario.getId());

        return PedidoResponse.de(guardado);
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> misPedidos(String email) {
        Usuario usuario = usuario(email);
        return pedidoRepository.findByUsuarioIdOrderByFechaPedidoDesc(usuario.getId())
                .stream().map(PedidoResponse::de).toList();
    }

    // Un cliente solo puede ver sus propios pedidos; el de otra persona responde "no encontrado"
    @Transactional(readOnly = true)
    public PedidoResponse detalle(String email, Long pedidoId) {
        Usuario usuario = usuario(email);
        Pedido pedido = pedidoRepository.findWithDetallesById(pedidoId)
                .filter(p -> p.getUsuario().getId().equals(usuario.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido no encontrado"));
        return PedidoResponse.de(pedido);
    }

    private Usuario usuario(String email) {
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión"));
    }

    // Número de operación del pago, por ejemplo GZ-04827193
    private String generarCodigoOperacion() {
        return String.format("GZ-%08d", azar.nextInt(100_000_000));
    }
}