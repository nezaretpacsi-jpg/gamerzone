package com.gamerzone.service;

import com.gamerzone.model.Producto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class GeminiService {

    private static final Logger log = LoggerFactory.getLogger(GeminiService.class);
    private static final String URL_BASE = "https://generativelanguage.googleapis.com/v1beta/models/";

    private final String apiKey;
    private final String modelo;
    private final RestClient http;

    public GeminiService(@Value("${gemini.api.key:}") String apiKey,
                         @Value("${gemini.model:gemini-2.5-flash}") String modelo) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.modelo = modelo;

        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(4500);
        fabrica.setReadTimeout(14000);
        this.http = RestClient.builder().requestFactory(fabrica).build();
    }

    public boolean activo() {
        return !apiKey.isEmpty();
    }

    @SuppressWarnings("unchecked")
    public Optional<String> preguntar(String mensaje, List<Producto> catalogo) {
        if (!activo()) return Optional.empty();

        try {
            Map<String, Object> cuerpo = Map.of(
                    "system_instruction", Map.of("parts", List.of(Map.of("text", instrucciones(catalogo)))),
                    "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", mensaje)))),
                    "generationConfig", Map.of("maxOutputTokens", 520, "temperature", 0.45)
            );

            Map<String, Object> respuesta = http.post()
                    .uri(URL_BASE + modelo + ":generateContent")
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(cuerpo)
                    .retrieve()
                    .body(Map.class);

            return extraerTexto(respuesta);
        } catch (Exception e) {
            log.warn("Gemini no respondió: {}", e.getMessage());
            return Optional.empty();
        }
    }

    @SuppressWarnings("unchecked")
    private Optional<String> extraerTexto(Map<String, Object> respuesta) {
        if (respuesta == null) return Optional.empty();
        Object candidatos = respuesta.get("candidates");
        if (!(candidatos instanceof List<?> lista) || lista.isEmpty()) return Optional.empty();

        Object contenido = ((Map<String, Object>) lista.get(0)).get("content");
        if (!(contenido instanceof Map<?, ?> c)) return Optional.empty();
        Object partes = c.get("parts");
        if (!(partes instanceof List<?> ps) || ps.isEmpty()) return Optional.empty();

        Object texto = ((Map<String, Object>) ps.get(0)).get("text");
        if (texto == null || texto.toString().isBlank()) return Optional.empty();
        return Optional.of(texto.toString().trim());
    }

    private String instrucciones(List<Producto> catalogo) {
        StringBuilder sb = new StringBuilder();
        sb.append("Eres el asesor experto de ventas, hardware y estrategia e-commerce de GamerZone (Arequipa, Perú). Si el usuario pregunta como cliente, recomienda productos del catálogo y ahorro. Si pregunta como administrador sobre qué productos nuevos añadir o ampliar stock, analiza las categorías actuales del catálogo y sugiere componentes/periféricos faltantes de alta demanda (monitores, fuentes, RAM, SSD, sillas, streaming). ")
          .append("Responde siempre en español claro, directo y persuasivo (máximo 6 líneas o viñetas cortas, sin emojis excesivos). ")
          .append("Tu objetivo es ayudar al cliente a elegir qué comprar según su necesidad, explicar POR QUÉ le conviene cada producto, ")
          .append("armar combinaciones de setup equilibradas y mostrarle cómo AHORRAR dinero.\n")
          .append("REGLAS DE NEGOCIO Y AHORRO:\n")
          .append("- Usa ÚNICAMENTE los productos, precios y stock del catálogo real listado abajo; nunca inventes modelos ni precios.\n")
          .append("- Si un producto tiene 'antes S/ X', destaca cuánto ahorra en soles si lo compra hoy.\n")
          .append("- Envío GRATIS en compras desde S/ 200.00 (si su carrito o combo está cerca de S/ 200, sugiérele agregar un periférico económico para ahorrar el envío).\n")
          .append("- Menciona que puede armar y cotizar todo su equipo paso a paso en la sección 'Arma tu Setup' (/setup.html) o filtrar por precio en 'Catálogo' (/catalogo.html).\n")
          .append("- Pagos aceptados: Yape, Plin, tarjeta de crédito/débito y contra entrega.\n")
          .append("- Si pregunta por sus pedidos, indícale revisarlos en 'Mis pedidos'.\n\n")
          .append("CATÁLOGO EN TIEMPO REAL:\n");

        for (Producto p : catalogo) {
            sb.append("- ").append(p.getNombre())
              .append(" [").append(p.getCategoria().getNombre()).append("]")
              .append(" | Precio: S/ ").append(p.getPrecio());
            if (p.getPrecioAnterior() != null && p.getPrecioAnterior().compareTo(p.getPrecio()) > 0) {
                BigDecimal ahorro = p.getPrecioAnterior().subtract(p.getPrecio());
                sb.append(" (ANTES S/ ").append(p.getPrecioAnterior()).append(" -> AHORRA S/ ").append(ahorro).append(")");
            }
            if (p.isDestacado()) {
                sb.append(" | DESTACADO");
            }
            sb.append(" | Stock: ").append(p.getStock());
            if (p.getDescripcion() != null && !p.getDescripcion().isBlank()) {
                String d = p.getDescripcion().replaceAll("\\s+", " ");
                sb.append(" | Detalle: ").append(d.length() > 140 ? d.substring(0, 140) : d);
            }
            sb.append("\n");
        }
        return sb.toString();
    }
}