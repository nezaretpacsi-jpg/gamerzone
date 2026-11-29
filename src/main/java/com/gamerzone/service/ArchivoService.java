package com.gamerzone.service;

import com.gamerzone.model.Producto;
import com.gamerzone.repository.ProductoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

@Service
public class ArchivoService {

    // Tipos permitidos y la extensión con la que se guarda cada uno
    private static final Map<String, String> TIPOS_IMAGEN = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp",
            "image/gif", ".gif");

    private static final Map<String, String> TIPOS_VIDEO = Map.of(
            "video/mp4", ".mp4",
            "video/webm", ".webm");

    private static final long MAX_IMAGEN = 5L * 1024 * 1024;    // 5 MB
    private static final long MAX_VIDEO = 100L * 1024 * 1024;   // 100 MB

    private static final String PREFIJO_URL = "/uploads/";

    private final Path raiz;
    private final ProductoRepository productoRepository;

    public ArchivoService(@Value("${gamerzone.upload.dir}") String directorio,
                          ProductoRepository productoRepository) {
        this.raiz = Paths.get(directorio).toAbsolutePath().normalize();
        this.productoRepository = productoRepository;
    }

    public Producto subirImagen(Long productoId, MultipartFile archivo) {
        return subir(productoId, archivo, true);
    }

    public Producto subirVideo(Long productoId, MultipartFile archivo) {
        return subir(productoId, archivo, false);
    }

    public Producto quitarImagen(Long productoId) {
        Producto producto = buscar(productoId);
        String anterior = producto.getImagenUrl();
        producto.setImagenUrl(null);
        Producto guardado = productoRepository.save(producto);
        borrarFisico(anterior);
        return guardado;
    }

    public Producto quitarVideo(Long productoId) {
        Producto producto = buscar(productoId);
        String anterior = producto.getVideoUrl();
        producto.setVideoUrl(null);
        Producto guardado = productoRepository.save(producto);
        borrarFisico(anterior);
        return guardado;
    }

    // Se usa al eliminar un producto, para no dejar archivos sueltos en el disco
    public void borrarArchivosDe(Producto producto) {
        borrarFisico(producto.getImagenUrl());
        borrarFisico(producto.getVideoUrl());
    }

    private Producto buscar(Long productoId) {
        return productoRepository.findById(productoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));
    }

    private Producto subir(Long productoId, MultipartFile archivo, boolean esImagen) {
        Producto producto = buscar(productoId);

        if (archivo == null || archivo.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona un archivo");
        }

        // El tipo se valida con una lista permitida; el nombre original del archivo nunca se usa
        Map<String, String> permitidos = esImagen ? TIPOS_IMAGEN : TIPOS_VIDEO;
        String tipo = archivo.getContentType() == null ? "" : archivo.getContentType().toLowerCase();
        String extension = permitidos.get(tipo);
        if (extension == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    esImagen ? "La imagen debe ser JPG, PNG, WEBP o GIF" : "El vídeo debe ser MP4 o WEBM");
        }

        long maximo = esImagen ? MAX_IMAGEN : MAX_VIDEO;
        if (archivo.getSize() > maximo) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    esImagen ? "La imagen no puede pesar más de 5 MB" : "El vídeo no puede pesar más de 100 MB");
        }

        String carpeta = esImagen ? "imagenes" : "videos";
        String nombre = UUID.randomUUID() + extension;
        Path destino = raiz.resolve(carpeta).resolve(nombre);

        try {
            Files.createDirectories(destino.getParent());
            try (InputStream entrada = archivo.getInputStream()) {
                Files.copy(entrada, destino, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar el archivo");
        }

        String anterior;
        if (esImagen) {
            anterior = producto.getImagenUrl();
            producto.setImagenUrl(PREFIJO_URL + carpeta + "/" + nombre);
        } else {
            anterior = producto.getVideoUrl();
            producto.setVideoUrl(PREFIJO_URL + carpeta + "/" + nombre);
        }

        Producto guardado = productoRepository.save(producto);
        borrarFisico(anterior); // si se reemplaza un archivo, el anterior se elimina
        return guardado;
    }

    private void borrarFisico(String url) {
        if (url == null || !url.startsWith(PREFIJO_URL)) {
            return;
        }
        Path ruta = raiz.resolve(url.substring(PREFIJO_URL.length())).normalize();
        if (!ruta.startsWith(raiz)) {
            return; // seguridad: nunca borrar fuera de la carpeta de subidas
        }
        try {
            Files.deleteIfExists(ruta);
        } catch (IOException e) {
            // Si no se puede borrar, no se interrumpe la operación
        }
    }
}