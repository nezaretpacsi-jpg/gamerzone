package com.gamerzone.controller;

import com.gamerzone.dto.ChatRequest;
import com.gamerzone.dto.ChatResponse;
import com.gamerzone.service.ChatService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/public/chat")
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

    private static final int MAX_POR_MINUTO = 10;
    private static final long VENTANA_MS = 60_000;

    // clave (usuario o IP) -> momentos de sus últimos mensajes
    private final Map<String, Deque<Long>> registro = new ConcurrentHashMap<>();

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public ChatResponse responder(Authentication authentication,
                                  HttpServletRequest request,
                                  @Valid @RequestBody ChatRequest datos) {

        boolean conSesion = authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);

        String usuario = conSesion ? authentication.getName() : null;
        String clave = conSesion ? "u:" + usuario : "ip:" + request.getRemoteAddr();

        if (superaLimite(clave)) {
            return mensaje("Estás escribiendo muy rápido. Espera unos segundos e inténtalo de nuevo.");
        }

        try {
            return chatService.responder(datos.mensaje(), usuario);
        } catch (Exception e) {
            log.error("Error en el asistente de chat", e);
            return mensaje("Ahora mismo no puedo responder. Inténtalo en un momento o escríbenos a contacto@gamerzone.com.");
        }
    }

    // Permite MAX_POR_MINUTO mensajes por clave en una ventana de un minuto
    private boolean superaLimite(String clave) {
        long ahora = System.currentTimeMillis();
        Deque<Long> momentos = registro.computeIfAbsent(clave, k -> new ArrayDeque<>());

        synchronized (momentos) {
            while (!momentos.isEmpty() && ahora - momentos.peekFirst() > VENTANA_MS) {
                momentos.pollFirst();
            }
            if (momentos.size() >= MAX_POR_MINUTO) return true;
            momentos.addLast(ahora);
            return false;
        }
    }

    // Orden del record: respuesta, sugerencias, productos, enlaces
    private ChatResponse mensaje(String texto) {
        return new ChatResponse(
                texto,
                List.of("Productos destacados", "Con descuento", "Métodos de pago", "Contacto"),
                List.of(),
                List.of()
        );
    }
}