package com.gamerzone.service;

import com.gamerzone.dto.AgregarCarritoRequest;
import com.gamerzone.dto.CarritoResponse;
import com.gamerzone.model.CarritoItem;
import com.gamerzone.model.Producto;
import com.gamerzone.model.Usuario;
import com.gamerzone.repository.CarritoItemRepository;
import com.gamerzone.repository.ProductoRepository;
import com.gamerzone.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CarritoService {

    private static final int MAX_POR_PRODUCTO = 99;

    private final CarritoItemRepository carritoRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    public CarritoService(CarritoItemRepository carritoRepository,
                          ProductoRepository productoRepository,
                          UsuarioRepository usuarioRepository) {
        this.carritoRepository = carritoRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public CarritoResponse ver(String email) {
        Usuario usuario = usuario(email);
        return respuesta(usuario);
    }

    @Transactional
    public CarritoResponse agregar(String email, AgregarCarritoRequest datos) {
        Usuario usuario = usuario(email);
        Producto producto = productoVisible(datos.productoId());
        int cantidad = datos.cantidad() == null ? 1 : datos.cantidad();

        CarritoItem item = carritoRepository
                .findByUsuarioIdAndProductoId(usuario.getId(), producto.getId())
                .orElse(null);

        // Si el producto ya estaba en el carrito, se suman las unidades
        int nueva = (item == null ? 0 : item.getCantidad()) + cantidad;
        validarCantidad(producto, nueva);

        if (item == null) {
            item = new CarritoItem();
            item.setUsuario(usuario);
            item.setProducto(producto);
        }
        item.setCantidad(nueva);
        carritoRepository.save(item);

        return respuesta(usuario);
    }

    // Cambia la cantidad exacta de un producto (sirve para aumentar y disminuir)
    @Transactional
    public CarritoResponse actualizar(String email, Long productoId, int cantidad) {
        Usuario usuario = usuario(email);
        CarritoItem item = carritoRepository.findByUsuarioIdAndProductoId(usuario.getId(), productoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Ese producto no está en tu carrito"));

        validarCantidad(item.getProducto(), cantidad);
        item.setCantidad(cantidad);
        carritoRepository.save(item);

        return respuesta(usuario);
    }

    @Transactional
    public CarritoResponse quitar(String email, Long productoId) {
        Usuario usuario = usuario(email);
        carritoRepository.findByUsuarioIdAndProductoId(usuario.getId(), productoId)
                .ifPresent(carritoRepository::delete);
        return respuesta(usuario);
    }

    @Transactional
    public CarritoResponse vaciar(String email) {
        Usuario usuario = usuario(email);
        carritoRepository.deleteByUsuarioId(usuario.getId());
        return respuesta(usuario);
    }

    private CarritoResponse respuesta(Usuario usuario) {
        return CarritoResponse.de(carritoRepository.findByUsuarioIdOrderByIdAsc(usuario.getId()));
    }

    private Usuario usuario(String email) {
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión"));
    }

    private Producto productoVisible(Long productoId) {
        Producto producto = productoRepository.findById(productoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));
        if (!producto.isActivo()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Este producto ya no está disponible");
        }
        return producto;
    }

    private void validarCantidad(Producto producto, int cantidad) {
        if (cantidad > MAX_POR_PRODUCTO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Máximo " + MAX_POR_PRODUCTO + " unidades por producto");
        }
        if (cantidad > producto.getStock()) {
            String mensaje = producto.getStock() <= 0
                    ? "Este producto está agotado"
                    : "Solo hay " + producto.getStock() + " unidad(es) disponible(s)";
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
        }
    }
}