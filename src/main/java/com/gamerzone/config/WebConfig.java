package com.gamerzone.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final String directorioSubidas;

    public WebConfig(@Value("${gamerzone.upload.dir}") String directorioSubidas) {
        this.directorioSubidas = directorioSubidas;
    }

    // Todo lo que esté en la carpeta "uploads" se entrega bajo la dirección /uploads/...
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registro) {
        String ubicacion = Paths.get(directorioSubidas).toAbsolutePath().normalize().toUri().toString();
        if (!ubicacion.endsWith("/")) {
            ubicacion += "/";
        }
        registro.addResourceHandler("/uploads/**").addResourceLocations(ubicacion);
    }
}