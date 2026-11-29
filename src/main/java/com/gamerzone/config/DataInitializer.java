package com.gamerzone.config;

import com.gamerzone.model.Rol;
import com.gamerzone.model.Usuario;
import com.gamerzone.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        String emailAdmin = "admin@gamerzone.com";

        // Solo lo crea si todavía no existe
        if (!usuarioRepository.existsByEmail(emailAdmin)) {
            Usuario admin = new Usuario();
            admin.setNombre("Administrador");
            admin.setEmail(emailAdmin);
            admin.setPassword(passwordEncoder.encode("Admin123"));
            admin.setRol(Rol.ADMIN);
            usuarioRepository.save(admin);
            System.out.println(">>> Administrador creado: " + emailAdmin);
        }
    }
}