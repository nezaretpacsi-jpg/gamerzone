package com.gamerzone.controller;

import com.gamerzone.dto.ProductoResponse;
import com.gamerzone.service.ArchivoService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

// Todo lo que está bajo /api/admin/ ya está reservado para ADMIN en SecurityConfig
@RestController
@RequestMapping("/api/admin/productos/{id}")
public class AdminArchivoController {

    private final ArchivoService archivoService;

    public AdminArchivoController(ArchivoService archivoService) {
        this.archivoService = archivoService;
    }

    @PostMapping(value = "/imagen", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProductoResponse subirImagen(@PathVariable Long id, @RequestParam("archivo") MultipartFile archivo) {
        return ProductoResponse.de(archivoService.subirImagen(id, archivo));
    }

    @PostMapping(value = "/video", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProductoResponse subirVideo(@PathVariable Long id, @RequestParam("archivo") MultipartFile archivo) {
        return ProductoResponse.de(archivoService.subirVideo(id, archivo));
    }

    @DeleteMapping("/imagen")
    public ProductoResponse quitarImagen(@PathVariable Long id) {
        return ProductoResponse.de(archivoService.quitarImagen(id));
    }

    @DeleteMapping("/video")
    public ProductoResponse quitarVideo(@PathVariable Long id) {
        return ProductoResponse.de(archivoService.quitarVideo(id));
    }
}