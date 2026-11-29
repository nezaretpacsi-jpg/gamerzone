package com.gamerzone.service;

import com.gamerzone.dto.ComentarioRequest;
import com.gamerzone.dto.ComentarioResponse;
import com.gamerzone.dto.ComentariosProductoResponse;
import com.gamerzone.model.Comentario;
import com.gamerzone.model.Producto;
import com.gamerzone.model.Usuario;
import com.gamerzone.repository.ComentarioRepository;
import com.gamerzone.repository.ProductoRepository;
import com.gamerzone.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ComentarioService {

    private final ComentarioRepository comentarioRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    public ComentarioService(ComentarioRepository comentarioRepository,
                             ProductoRepository productoRepository,
                             UsuarioRepository usuarioRepository) {
        this.comentarioRepository = comentarioRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // Comentarios de un producto visible en la tienda. emailActual es null si nadie ha iniciado sesión
    @Transactional(readOnly = true)
    public ComentariosProductoResponse listarDeProducto(Long productoId, String emailActual) {
        Producto producto = productoRepository.findById(productoId)
                .filter(Producto::isActivo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));

        List<Comentario> lista = comentarioRepository.findByProductoIdOrderByFechaDesc(producto.getId());

        double promedio = lista.stream().mapToInt(Comentario::getCalificacion).average().orElse(0);
        promedio = Math.round(promedio * 10) / 10.0;

        List<ComentarioResponse> comentarios = lista.stream()
                .map(c -> ComentarioResponse.de(c, esDe(c, emailActual)))
                .toList();

        return new ComentariosProductoResponse(promedio, lista.size(), comentarios);
    }

    @Transactional
    public ComentarioResponse crear(String email, ComentarioRequest datos) {
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión"));

        Producto producto = productoRepository.findById(datos.productoId())
                .filter(Producto::isActivo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));

        if (comentarioRepository.existsByProductoIdAndUsuarioId(producto.getId(), usuario.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya comentaste este producto. Elimina tu comentario si quieres escribir otro");
        }

        Comentario comentario = new Comentario();
        comentario.setProducto(producto);
        comentario.setUsuario(usuario);
        comentario.setCalificacion(datos.calificacion());
        comentario.setTexto(datos.texto().trim());
        comentarioRepository.save(comentario);

        return ComentarioResponse.de(comentario, true);
    }

    // Un cliente solo borra sus propios comentarios; el administrador puede borrar cualquiera
    @Transactional
    public void eliminar(Long id, String email, boolean esAdmin) {
        Comentario comentario = comentarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comentario no encontrado"));

        if (!esAdmin && !esDe(comentario, email)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes eliminar tus propios comentarios");
        }
        comentarioRepository.delete(comentario);
    }

    // Todos los comentarios, para el panel del administrador
    @Transactional(readOnly = true)
    public List<ComentarioResponse> listarTodos() {
        return comentarioRepository.findAllByOrderByFechaDesc().stream()
                .map(c -> ComentarioResponse.de(c, false))
                .toList();
    }

    private boolean esDe(Comentario comentario, String email) {
        return email != null && email.equals(comentario.getUsuario().getEmail());
    }
}