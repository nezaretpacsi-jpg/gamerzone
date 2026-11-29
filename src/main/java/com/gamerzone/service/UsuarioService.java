package com.gamerzone.service;

import com.gamerzone.dto.RegistroRequest;
import com.gamerzone.model.Rol;
import com.gamerzone.model.Usuario;
import com.gamerzone.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Todo usuario que se registra desde la tienda es USER, nunca ADMIN
    public Usuario registrar(RegistroRequest datos) {
        String email = datos.email().trim().toLowerCase();

        if (usuarioRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Ese correo ya está registrado");
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(datos.nombre().trim());
        usuario.setEmail(email);
        usuario.setPassword(passwordEncoder.encode(datos.password()));
        usuario.setRol(Rol.USER);
        return usuarioRepository.save(usuario);
    }
}