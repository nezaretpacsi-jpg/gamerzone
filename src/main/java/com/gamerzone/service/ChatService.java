package com.gamerzone.service;

import com.gamerzone.dto.ChatResponse;
import com.gamerzone.dto.ChatResponse.EnlaceChat;
import com.gamerzone.dto.ChatResponse.ProductoChat;
import com.gamerzone.dto.PedidoResponse;
import com.gamerzone.model.Categoria;
import com.gamerzone.model.Producto;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Asistente por reglas: reconoce lo que el cliente pregunta y responde con datos reales de la tienda.
 * No usa inteligencia artificial externa, por eso no necesita claves ni conexión a otros servicios.
 */
@Service
public class ChatService {

    // ===== Datos de contacto: cámbialos por los reales de tu tienda =====
    private static final String CORREO = "contacto@gamerzone.com";
    private static final String TELEFONO = "+51 999 999 999";
    private static final String UBICACION = "Arequipa, Perú";

    private static final int MAX_TARJETAS = 5;

    private static final Map<String, String> ESTADOS_PEDIDO = Map.of(
            "PENDIENTE", "pendiente", "CONFIRMADO", "confirmado", "ENVIADO", "enviado",
            "ENTREGADO", "entregado", "CANCELADO", "cancelado");
    private static final Map<String, String> ESTADOS_PAGO = Map.of(
            "PAGADO", "pagado", "PENDIENTE", "pendiente de pago", "REEMBOLSADO", "reembolsado");
    private static final Map<String, String> METODOS = Map.of(
            "YAPE", "Yape", "PLIN", "Plin", "TARJETA", "tarjeta", "CONTRA_ENTREGA", "pago contra entrega");

    // Palabras que no sirven para buscar productos
    private static final Set<String> IGNORAR = new HashSet<>(Arrays.asList(
            "hola", "buenas", "buenos", "dias", "tardes", "noches", "tienen", "tiene", "hay", "los", "las", "una",
            "unos", "unas", "del", "que", "cuanto", "cuanta", "cuesta", "cuestan", "precio", "precios", "stock",
            "disponible", "disponibles", "disponibilidad", "quiero", "quisiera", "busco", "buscando", "necesito",
            "mis", "para", "con", "por", "sus", "son", "sale", "salen", "vale", "valen", "ver", "muestra",
            "muestrame", "dime", "dame", "venden", "vende", "ofrecen", "producto", "productos", "articulo",
            "articulos", "favor", "porfa", "algo", "alguno", "alguna", "algun", "cual", "cuales", "como", "donde",
            "puedo", "podria", "podrias", "comprar", "compro", "info", "informacion", "saber", "tengo", "mas",
            "muy", "tipo", "modelo", "modelos", "marca", "marcas"));

    private final ProductoService productoService;
    private final CategoriaService categoriaService;
    private final PedidoService pedidoService;
    private final GeminiService geminiService;

    public ChatService(ProductoService productoService, CategoriaService categoriaService,
                       PedidoService pedidoService, GeminiService geminiService) {
        this.productoService = productoService;
        this.categoriaService = categoriaService;
        this.pedidoService = pedidoService;
        this.geminiService = geminiService;
    }

    // email es null cuando el visitante no ha iniciado sesión
    public ChatResponse responder(String mensaje, String email) {
        String texto = normalizar(mensaje);
        String[] w = texto.isEmpty() ? new String[0] : texto.split(" ");

        if (w.length == 0) return noEntendi();

        // Saludos, agradecimientos y despedidas (solo si el mensaje es corto)
        if (w.length <= 3 && exacta(w, "hola", "buenas", "buenos", "hey", "saludos", "ola")) return saludo();
        if (w.length <= 2 && exacta(w, "ayuda", "menu", "opciones")) return saludo();
        if (w.length <= 4 && empieza(w, "graci")) {
            return r("Con gusto. Si necesitas algo más, aquí estoy.", chips("Productos destacados", "Contacto"));
        }
        if (w.length <= 3 && exacta(w, "adios", "chau", "chao", "bye")) {
            return r("Hasta pronto. Que disfrutes tu setup.", chips("Productos destacados"));
        }

        // Temas que no dependen del catálogo
        if (empieza(w, "pedid", "seguimient", "rastre", "estado", "paquet")
                || (exacta(w, "compras", "compra") && exacta(w, "mi", "mis"))) {
            return estadoPedidos(texto, email);
        }
        if (empieza(w, "contrasen", "registr", "cuenta", "clave", "login", "sesion", "ingresar")) return cuenta();
        if (empieza(w, "pago", "pagos", "pagar", "pague", "yape", "plin", "tarjet", "efectivo", "contraentrega",
                "visa", "mastercard", "credito", "debito", "metodo")
                || (exacta(w, "contra") && empieza(w, "entreg"))) {
            return metodosPago();
        }
        if (empieza(w, "envi", "entreg", "deliver", "despach", "demor", "tarda", "llega")) return envios();
        if (empieza(w, "contact", "telefon", "correo", "email", "mail", "whatsapp", "horario", "ubicacion",
                "ubican", "atienden", "atencion", "soporte")) {
            return contacto();
        }
        if (empieza(w, "garant", "devoluc", "devolv", "reclam")) return garantia();

        // Temas que usan el catálogo
        List<Producto> catalogo = productoService.listarActivos();

        boolean pideAdminCatalogo = empieza(w, "administrador", "admin", "anadir", "agregar", "incorporar", "ampliar", "surtido", "inventario", "abastecer")
                && empieza(w, "product", "categori", "tiend", "catalog", "nuev", "stock", "vend", "recomend", "recomien", "suger", "sugier");
        if (pideAdminCatalogo) {
            ChatResponse ia = conIA(mensaje, catalogo);
            return ia != null ? ia : asesorarAdminCatalogo(catalogo);
        }

        boolean pideSetup = empieza(w, "setup", "cetup", "armar", "armo", "combo", "equipar", "equiparme");
        boolean pideAhorro = empieza(w, "ahorr", "presupuest", "conven", "rendir", "optimiz");
        boolean pideRecomendar = empieza(w, "recomien", "recomend", "destac", "popular", "sugier", "suger", "mejor", "conviene", "empezar", "novedad", "top") || (exacta(w, "hoy") && empieza(w, "compr", "hay", "tien", "ofert"));

        if (pideSetup) {
            ChatResponse ia = conIA(mensaje, catalogo);
            return ia != null ? ia : asesorarSetup(catalogo);
        }
        if (pideAhorro) {
            ChatResponse ia = conIA(mensaje, catalogo);
            return ia != null ? ia : asesorarAhorro(catalogo);
        }
        if (empieza(w, "ofert", "descuent", "rebaj", "promo", "liquid")) return ofertas(catalogo);
        if (empieza(w, "barat", "econom")) return masBaratos(catalogo);
        if (pideRecomendar) {
            ChatResponse ia = conIA(mensaje, catalogo);
            return ia != null ? ia : recomendados(catalogo);
        }

        List<Producto> encontrados = buscarProductos(w, catalogo);
        if (!encontrados.isEmpty()) return resultados(encontrados);

        boolean pideCategorias = empieza(w, "categori", "catalog")
                || (exacta(w, "que") && empieza(w, "vend", "ofrec", "tienen", "product"));
        if (pideCategorias) return categorias(catalogo, "Estas son nuestras categorías:");
        if (empieza(w, "compr", "carrito", "adquir", "pedir") && w.length <= 4) return comoComprar();

        // Preguntó por algo abierto o no coincide literalmente: consultar Gemini o asesorar
        ChatResponse ia = conIA(mensaje, catalogo);
        if (ia != null) return ia;

        return recomendados(catalogo);
    }

    // Respaldo con Gemini: devuelve null si no está configurado o falla, y entonces se usa la respuesta por reglas
    private ChatResponse conIA(String mensaje, List<Producto> catalogo) {
        return geminiService.preguntar(mensaje, catalogo).map(texto -> {
            String comparar = normalizar(texto + " " + mensaje);
            List<ProductoChat> tarjetas = catalogo.stream()
                    .filter(p -> comparar.contains(normalizar(p.getNombre())))
                    .limit(3)
                    .map(this::aChat)
                    .toList();
            List<EnlaceChat> enlaces = new ArrayList<>();
            if (comparar.contains("setup") || comparar.contains("combo") || comparar.contains("armar")) {
                enlaces.add(new EnlaceChat("Abrir Arma tu Setup", "/setup.html"));
            }
            enlaces.add(new EnlaceChat("Explorar Catálogo", "/catalogo.html"));
            return r(texto, chips("Arma mi setup", "¿Cómo ahorro hoy?", "Ofertas activas", "Lo más recomendado"),
                    tarjetas, enlaces);
        }).orElse(null);
    }

    // ============================================================
    //  Respuestas
    // ============================================================

    private ChatResponse saludo() {
        return r("Hola, soy el asistente de GamerZone. Puedo ayudarte con productos, precios y stock, descuentos, "
                        + "métodos de pago, el estado de tus pedidos y datos de contacto. ¿Qué necesitas?",
                chips("Productos destacados", "Con descuento", "Métodos de pago", "Estado de mi pedido", "Contacto"));
    }

    private ChatResponse noEntendi() {
        return r("No estoy seguro de haber entendido. Puedo ayudarte con productos, precios y stock, descuentos, "
                        + "pagos, el estado de tu pedido o contacto. Prueba escribiendo, por ejemplo, «teclados» "
                        + "o «estado de mi pedido».",
                chips("Productos destacados", "Con descuento", "Métodos de pago", "Contacto"));
    }

    private ChatResponse metodosPago() {
        return r("Puedes pagar con:\n"
                        + "- Yape: ingresas tu celular y el código de aprobación de 6 dígitos.\n"
                        + "- Plin: ingresas tu celular y el número de operación de 6 dígitos.\n"
                        + "- Tarjeta de crédito o débito: Visa, Mastercard o American Express.\n"
                        + "- Pago contra entrega: pagas en efectivo cuando recibes tu pedido.",
                chips("Cómo comprar", "Estado de mi pedido", "Contacto"));
    }

    private ChatResponse envios() {
        return r("Enviamos a la dirección que indiques al confirmar tu compra. Después puedes ver cómo avanza tu "
                        + "pedido (pendiente, confirmado, enviado y entregado) desde Mis pedidos. "
                        + "Para plazos y costos de envío, consúltanos por correo o teléfono: "
                        + CORREO + " · " + TELEFONO + ".",
                chips("Estado de mi pedido", "Contacto"),
                List.of(), List.of(new EnlaceChat("Ver mis pedidos", "/cliente/pedidos.html")));
    }

    private ChatResponse contacto() {
        return r("Puedes escribirnos a " + CORREO + " o llamarnos al " + TELEFONO + ". Estamos en " + UBICACION + ".",
                chips("Métodos de pago", "Productos destacados"));
    }

    private ChatResponse garantia() {
        return r("Para garantías, cambios o devoluciones escríbenos a " + CORREO + " o llama al " + TELEFONO
                        + ", y te ayudamos con tu caso.",
                chips("Contacto", "Estado de mi pedido"));
    }

    private ChatResponse cuenta() {
        return r("Para comprar necesitas una cuenta: pulsa «Registrarse» y completa tus datos. Si ya tienes una, "
                        + "usa «Iniciar sesión». Tu contraseña la puedes cambiar desde Mi cuenta.",
                chips("Cómo comprar", "Métodos de pago"),
                List.of(),
                List.of(new EnlaceChat("Crear cuenta", "/cliente/registro.html"),
                        new EnlaceChat("Iniciar sesión", "/cliente/login.html"),
                        new EnlaceChat("Mi cuenta", "/cliente/cuenta.html")));
    }

    private ChatResponse comoComprar() {
        return r("Es muy sencillo:\n"
                        + "1. Elige una categoría y agrega los productos al carrito.\n"
                        + "2. Abre tu carrito y revisa las cantidades.\n"
                        + "3. Escribe tu dirección y teléfono, elige cómo pagar y confirma tu pedido.",
                chips("Métodos de pago", "Productos destacados"),
                List.of(), List.of(new EnlaceChat("Ir a mi carrito", "/cliente/carrito.html")));
    }

    // ============================================================
    //  Pedidos del cliente con sesión iniciada
    // ============================================================

    private ChatResponse estadoPedidos(String texto, String email) {
        if (email == null) {
            return r("Para consultar tus pedidos necesito que inicies sesión.",
                    chips("Métodos de pago", "Contacto"),
                    List.of(), List.of(new EnlaceChat("Iniciar sesión", "/cliente/login.html")));
        }

        List<PedidoResponse> pedidos = pedidoService.misPedidos(email);
        if (pedidos.isEmpty()) {
            return r("Todavía no tienes pedidos en tu cuenta. Cuando compres, podrás seguirlos desde aquí.",
                    chips("Productos destacados", "Con descuento"));
        }

        List<EnlaceChat> enlaces = List.of(new EnlaceChat("Ver mis pedidos", "/cliente/pedidos.html"));
        Long numero = extraerNumero(texto);

        if (numero != null) {
            PedidoResponse buscado = pedidos.stream().filter(p -> p.id().equals(numero)).findFirst().orElse(null);
            if (buscado == null) {
                return r("No encontré el pedido #" + numero + " en tu cuenta.",
                        chips("Estado de mi pedido", "Contacto"), List.of(), enlaces);
            }
            return r(describir(buscado), chips("Contacto", "Métodos de pago"), List.of(), enlaces);
        }

        // Sin número: se muestran los 3 más recientes (la lista ya viene de más nuevo a más antiguo)
        StringBuilder sb = new StringBuilder("Estos son tus pedidos más recientes:");
        pedidos.stream().limit(3).forEach(p -> sb.append("\n").append(describir(p)));
        if (pedidos.size() > 3) sb.append("\nTienes ").append(pedidos.size() - 3).append(" más en Mis pedidos.");
        return r(sb.toString(), chips("Contacto", "Productos destacados"), List.of(), enlaces);
    }

    private String describir(PedidoResponse p) {
        String estado = ESTADOS_PEDIDO.getOrDefault(p.estado(), p.estado().toLowerCase(Locale.ROOT));
        StringBuilder sb = new StringBuilder("Pedido #" + p.id() + ": " + estado + ". Total "
                + dinero(p.total()) + " (" + p.totalUnidades() + " unid.).");
        if (p.metodoPago() != null) {
            sb.append(" Pago: ").append(METODOS.getOrDefault(p.metodoPago(), p.metodoPago()));
            if (p.estadoPago() != null) {
                sb.append(", ").append(ESTADOS_PAGO.getOrDefault(p.estadoPago(), p.estadoPago().toLowerCase(Locale.ROOT)));
            }
            sb.append(".");
        }
        return sb.toString();
    }

    private Long extraerNumero(String texto) {
        Matcher m = Pattern.compile("\\b(\\d{1,9})\\b").matcher(texto);
        return m.find() ? Long.valueOf(m.group(1)) : null;
    }

    // ============================================================
    //  Catálogo
    // ============================================================

    private ChatResponse asesorarAdminCatalogo(List<Producto> catalogo) {
        Set<String> actuales = catalogo.stream()
                .map(p -> normalizar(p.getCategoria().getNombre()))
                .collect(Collectors.toSet());

        List<String> sugerencias = new ArrayList<>();
        if (!actuales.contains("monitores") && !actuales.contains("monitor")) {
            sugerencias.add("- Monitores Gamer (144Hz / 165Hz IPS): es el complemento ideal para tus Tarjetas Gráficas y CPUs, y sube el ticket promedio.");
        }
        if (!actuales.contains("almacenamiento") && !actuales.contains("ssd")) {
            sugerencias.add("- SSD NVMe M.2 (500GB / 1TB) y Memorias RAM DDR4/DDR5: alta rotación y fáciles de vender junto a cualquier armado de PC.");
        }
        if (!actuales.contains("fuentes") && !actuales.contains("fuentes de poder")) {
            sugerencias.add("- Fuentes de Poder Certificadas (80 Plus Bronze/Gold): indispensables para quienes compran GPU y CPU en tu tienda.");
        }
        if (!actuales.contains("streaming") && !actuales.contains("microfonos")) {
            sugerencias.add("- Micrófonos Condensador y Webcams Full HD: categoría muy buscada por gamers y creadores en Arequipa.");
        }
        if (!actuales.contains("sillas") && !actuales.contains("sillas gamer")) {
            sugerencias.add("- Sillas Gamer Ergonómicas y Mousepads XL: excelente margen de ganancia y gran atractivo visual en portada.");
        }
        if (sugerencias.isEmpty()) {
            sugerencias.add("- Ediciones inalámbricas Pro (mouses ultraligeros y teclados mecánicos custom 65%/75%) para renovar tu catálogo.");
        }

        StringBuilder sb = new StringBuilder("Analizando las " + actuales.size() + " categorías que ya tienes en GamerZone, te sugiero incorporar:\n");
        sugerencias.stream().limit(4).forEach(s -> sb.append(s).append("\n"));
        sb.append("Puedes registrarlos con descuento automático desde tu Panel de Administración.");

        return r(sb.toString(),
                chips("Ver ofertas activas", "Arma mi setup", "Lo más recomendado"),
                List.of(),
                List.of(new EnlaceChat("Ir al Panel Admin", "/admin/panel.html")));
    }

    private ChatResponse asesorarSetup(List<Producto> catalogo) {
        List<Producto> disponibles = catalogo.stream().filter(p -> p.getStock() > 0).toList();
        if (disponibles.isEmpty()) return r("Por ahora no tenemos stock para armar un setup.", chips("Contacto"));

        List<Producto> combo = new ArrayList<>();
        Set<Long> catsUsadas = new HashSet<>();
        for (Producto p : disponibles) {
            Long catId = p.getCategoria().getId();
            if (!catsUsadas.contains(catId)) {
                catsUsadas.add(catId);
                combo.add(p);
                if (combo.size() == 4) break;
            }
        }
        BigDecimal total = combo.stream().map(Producto::getPrecio).reduce(BigDecimal.ZERO, BigDecimal::add);
        StringBuilder sb = new StringBuilder("Para armar un setup equilibrado y listo para jugar, te sugiero esta base:\n");
        for (Producto p : combo) {
            sb.append("- ").append(p.getNombre()).append(" (").append(p.getCategoria().getNombre()).append("): ")
              .append(dinero(p.getPrecio())).append("\n");
        }
        sb.append("Total estimado: ").append(dinero(total));
        if (total.compareTo(new BigDecimal("200")) >= 0) {
            sb.append(" (incluye envío GRATIS).");
        }
        return r(sb.toString(),
                chips("¿Cómo ahorro hoy?", "Ofertas activas", "Lo más recomendado"),
                combo.stream().map(this::aChat).toList(),
                List.of(new EnlaceChat("Personalizar en Arma tu Setup", "/setup.html")));
    }

    private ChatResponse asesorarAhorro(List<Producto> catalogo) {
        List<Producto> enOferta = catalogo.stream()
                .filter(p -> p.getStock() > 0 && p.getPrecioAnterior() != null
                        && p.getPrecioAnterior().compareTo(p.getPrecio()) > 0)
                .sorted((a, b) -> b.getPrecioAnterior().subtract(b.getPrecio())
                        .compareTo(a.getPrecioAnterior().subtract(a.getPrecio())))
                .limit(3)
                .toList();

        StringBuilder sb = new StringBuilder("Aquí tienes las mejores formas de ahorrar hoy en GamerZone:\n");
        if (!enOferta.isEmpty()) {
            for (Producto p : enOferta) {
                BigDecimal ahorro = p.getPrecioAnterior().subtract(p.getPrecio());
                sb.append("- ").append(p.getNombre()).append(": bajó de ").append(dinero(p.getPrecioAnterior()))
                  .append(" a ").append(dinero(p.getPrecio())).append(" (ahorras ").append(dinero(ahorro)).append(").\n");
            }
        } else {
            sb.append("- Elige nuestros periféricos de entrada con mejor relación calidad-precio.\n");
        }
        sb.append("- Tip extra: si tu pedido llega a S/ 200.00 desbloqueas envío GRATIS automático en el carrito.");

        List<Producto> tarjetas = !enOferta.isEmpty() ? enOferta
                : catalogo.stream().filter(p -> p.getStock() > 0)
                    .sorted((a, b) -> a.getPrecio().compareTo(b.getPrecio())).limit(3).toList();

        return r(sb.toString(),
                chips("Arma mi setup", "Lo más recomendado", "Métodos de pago"),
                tarjetas.stream().map(this::aChat).toList(),
                List.of(new EnlaceChat("Ver ofertas en Catálogo", "/catalogo.html")));
    }

    private ChatResponse ofertas(List<Producto> catalogo) {
        List<Producto> lista = catalogo.stream()
                .filter(p -> p.getStock() > 0 && p.getPrecioAnterior() != null
                        && p.getPrecioAnterior().compareTo(p.getPrecio()) > 0)
                .sorted((a, b) -> Double.compare(descuento(b), descuento(a)))
                .limit(MAX_TARJETAS)
                .toList();
        if (lista.isEmpty()) {
            return r("Por ahora no hay productos con descuento. Mira nuestros destacados.",
                    chips("Productos destacados", "Más económicos"));
        }
        return r("Estos productos tienen descuento:", chips("Productos destacados", "Más económicos"),
                lista.stream().map(this::aChat).toList(), List.of());
    }

    private ChatResponse masBaratos(List<Producto> catalogo) {
        List<Producto> lista = catalogo.stream()
                .filter(p -> p.getStock() > 0)
                .sorted((a, b) -> a.getPrecio().compareTo(b.getPrecio()))
                .limit(4)
                .toList();
        if (lista.isEmpty()) return r("Por ahora no tenemos productos disponibles.", chips("Contacto"));
        return r("Estos son los productos más económicos que tenemos disponibles:",
                chips("Con descuento", "Productos destacados"),
                lista.stream().map(this::aChat).toList(), List.of());
    }

        private ChatResponse recomendados(List<Producto> catalogo) {
        List<Producto> lista = catalogo.stream()
                .filter(p -> p.getStock() > 0)
                .sorted((a, b) -> {
                    int d = Boolean.compare(b.isDestacado(), a.isDestacado());
                    if (d != 0) return d;
                    boolean ofA = a.getPrecioAnterior() != null && a.getPrecioAnterior().compareTo(a.getPrecio()) > 0;
                    boolean ofB = b.getPrecioAnterior() != null && b.getPrecioAnterior().compareTo(b.getPrecio()) > 0;
                    return Boolean.compare(ofB, ofA);
                })
                .limit(4)
                .toList();
        if (lista.isEmpty()) return r("Por ahora no tenemos productos disponibles en stock.", chips("Contacto"));

        StringBuilder sb = new StringBuilder("Para hoy te recomiendo estas opciones top de nuestra tienda:\n");
        for (Producto p : lista) {
            sb.append("- ").append(p.getNombre()).append(" (").append(dinero(p.getPrecio())).append(")");
            if (p.getPrecioAnterior() != null && p.getPrecioAnterior().compareTo(p.getPrecio()) > 0) {
                BigDecimal ahorro = p.getPrecioAnterior().subtract(p.getPrecio());
                sb.append(" — en oferta, ahorras ").append(dinero(ahorro));
            } else if (p.isDestacado()) {
                sb.append(" — de los más buscados por su rendimiento");
            }
            sb.append(".\n");
        }
        sb.append("Recuerda: en compras desde S/ 200.00 tienes envío GRATIS.");

        return r(sb.toString(),
                chips("Arma mi setup", "¿Cómo ahorro hoy?", "Ofertas activas", "Métodos de pago"),
                lista.stream().map(this::aChat).toList(),
                List.of(new EnlaceChat("Ver Catálogo Completo", "/catalogo.html"),
                        new EnlaceChat("Arma tu Setup", "/setup.html")));
    }

    private ChatResponse resultados(List<Producto> encontrados) {
        int total = encontrados.size();
        String texto = total == 1
                ? "Encontré este producto:"
                : "Encontré " + total + " productos" + (total > MAX_TARJETAS ? ". Te muestro los " + MAX_TARJETAS + " más cercanos:" : ":");
        return r(texto, chips("Con descuento", "Productos destacados", "Métodos de pago"),
                encontrados.stream().limit(MAX_TARJETAS).map(this::aChat).toList(), List.of());
    }

    private ChatResponse categorias(List<Producto> catalogo, String introduccion) {
        Map<Long, Long> conteo = catalogo.stream()
                .collect(Collectors.groupingBy(p -> p.getCategoria().getId(), Collectors.counting()));

        StringBuilder sb = new StringBuilder(introduccion);
        List<String> nombres = new ArrayList<>();
        for (Categoria c : categoriaService.listar()) {
            long cantidad = conteo.getOrDefault(c.getId(), 0L);
            if (cantidad > 0) {
                sb.append("\n- ").append(c.getNombre()).append(" (").append(cantidad).append(")");
                nombres.add(c.getNombre());
            }
        }
        if (nombres.isEmpty()) return r("Por ahora no tenemos productos disponibles.", chips("Contacto"));
        sb.append("\nEscribe el nombre de una para ver sus productos.");
        return r(sb.toString(), nombres.stream().limit(5).toList());
    }

    // Busca productos cuyas palabras (nombre, categoría o descripción) coincidan con lo que escribió el cliente
    private List<Producto> buscarProductos(String[] w, List<Producto> catalogo) {
        List<String> terminos = terminos(w);
        if (terminos.isEmpty()) return List.of();
        int minimo = (terminos.size() + 1) / 2;

        record Candidato(Producto producto, int puntos) {
        }
        List<Candidato> candidatos = new ArrayList<>();

        for (Producto p : catalogo) {
            String pajar = normalizar(p.getNombre() + " " + p.getCategoria().getNombre() + " "
                    + (p.getDescripcion() == null ? "" : p.getDescripcion()));
            int puntos = 0;
            for (String t : terminos) {
                if (coincide(pajar, t)) puntos++;
            }
            if (puntos >= minimo) candidatos.add(new Candidato(p, puntos));
        }

        candidatos.sort((a, b) -> {
            int porPuntos = Integer.compare(b.puntos(), a.puntos());
            if (porPuntos != 0) return porPuntos;
            return Boolean.compare(b.producto().isDestacado(), a.producto().isDestacado());
        });
        return candidatos.stream().map(Candidato::producto).toList();
    }

    // Acepta singular y plural: "mouses" coincide con "mouse"
    private boolean coincide(String pajar, String termino) {
        if (pajar.contains(termino)) return true;
        if (termino.endsWith("es") && termino.length() > 4 && pajar.contains(termino.substring(0, termino.length() - 2))) {
            return true;
        }
        return termino.endsWith("s") && termino.length() > 3 && pajar.contains(termino.substring(0, termino.length() - 1));
    }

    private List<String> terminos(String[] w) {
        List<String> lista = new ArrayList<>();
        for (String p : w) {
            if (p.length() >= 3 && !IGNORAR.contains(p) && !p.chars().allMatch(Character::isDigit)) lista.add(p);
        }
        return lista;
    }

    private double descuento(Producto p) {
        return 1.0 - p.getPrecio().doubleValue() / p.getPrecioAnterior().doubleValue();
    }

    private ProductoChat aChat(Producto p) {
        return new ProductoChat(p.getId(), p.getNombre(), p.getPrecio(), p.getPrecioAnterior(),
                p.getStock(), p.getEtiqueta(), p.getImagenUrl());
    }

    // ============================================================
    //  Utilidades
    // ============================================================

    // Minúsculas, sin tildes ni signos: "¿Cuánto cuestan los Mouses?" → "cuanto cuestan los mouses"
    private static String normalizar(String texto) {
        if (texto == null) return "";
        String sinTildes = Normalizer.normalize(texto.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        return sinTildes.replaceAll("[^a-z0-9]+", " ").trim();
    }

    // ¿Alguna palabra empieza con alguna de estas raíces?
    private static boolean empieza(String[] palabras, String... raices) {
        for (String p : palabras) {
            for (String raiz : raices) {
                if (p.startsWith(raiz)) return true;
            }
        }
        return false;
    }

    // ¿Alguna palabra es exactamente una de estas?
    private static boolean exacta(String[] palabras, String... validas) {
        for (String p : palabras) {
            for (String v : validas) {
                if (p.equals(v)) return true;
            }
        }
        return false;
    }

    private static String dinero(BigDecimal valor) {
        return "S/ " + String.format(Locale.US, "%.2f", valor);
    }

    private static List<String> chips(String... textos) {
        return List.of(textos);
    }

    private static ChatResponse r(String texto, List<String> sugerencias) {
        return new ChatResponse(texto, sugerencias, List.of(), List.of());
    }

    private static ChatResponse r(String texto, List<String> sugerencias,
                                  List<ProductoChat> productos, List<EnlaceChat> enlaces) {
        return new ChatResponse(texto, sugerencias, productos, enlaces);
    }
}