package com.gamerzone.service;

import com.gamerzone.dto.ConfiguracionRequest;
import com.gamerzone.model.ConfiguracionTienda;
import com.gamerzone.repository.ConfiguracionTiendaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConfiguracionService {

    private static final Long ID = 1L;

    private final ConfiguracionTiendaRepository repositorio;

    public ConfiguracionService(ConfiguracionTiendaRepository repositorio) {
        this.repositorio = repositorio;
    }

    // Devuelve los datos de contacto; si todavía no existen, crea los de por defecto
    @Transactional
    public ConfiguracionTienda obtener() {
        return repositorio.findById(ID).orElseGet(() -> {
            ConfiguracionTienda c = new ConfiguracionTienda();
            c.setId(ID);
            c.setCorreo("contacto@gamerzone.com");
            c.setTelefono("+51 999 999 999");
            c.setUbicacion("Arequipa, Perú");
            return repositorio.save(c);
        });
    }

    @Transactional
    public ConfiguracionTienda actualizar(ConfiguracionRequest datos) {
        ConfiguracionTienda c = obtener();
        c.setCorreo(datos.correo().trim());
        c.setTelefono(datos.telefono().trim());
        c.setUbicacion(datos.ubicacion().trim());
        return repositorio.save(c);
    }
}