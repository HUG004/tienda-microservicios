package com.tienda.pagos;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import javax.sql.DataSource;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.sql.Connection;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.web.client.HttpStatusCodeException;

@RestController
public class PagoController {

    @Autowired
    private PagoRepository pagoRepository;
    @Autowired
    private DataSource dataSource;

    private final RestTemplate restTemplate;

    public PagoController() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000); factory.setReadTimeout(5000);
        this.restTemplate = new RestTemplate(factory);
    }


    @GetMapping("/health")
    public ResponseEntity<?> health() { return ResponseEntity.ok(Map.of("status", "ok", "servicio", "api-pagos")); }

    @GetMapping("/ready")
    public ResponseEntity<?> ready() {
        try (Connection conn = dataSource.getConnection()) {
            conn.createStatement().execute("SELECT 1 FROM pagos LIMIT 1");
            return ResponseEntity.ok(Map.of("status", "ready", "servicio", "api-pagos"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("status", "not_ready", "servicio", "api-pagos"));
        }
    }

    @PostMapping("/api/pagos/procesar")
    public ResponseEntity<?> procesarPago(
            @RequestHeader(value = "X-Internal-Token", required = false) String internalToken,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody Map<String, Object> request) {
        
        String expectedToken = System.getenv("INTERNAL_API_TOKEN");
        if (expectedToken == null || internalToken == null || !internalToken.equals(expectedToken)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", Map.of("codigo", "ACCESO_DENEGADO", "mensaje", "Token interno requerido")));
        }
        if (idempotencyKey == null) return ResponseEntity.badRequest().body(Map.of("error", Map.of("codigo", "DATOS_INVALIDOS", "mensaje", "Falta Idempotency-Key")));

        // Validaciones de entrada
        Long pedidoId; String montoRecibido, metodoPago, simulacion;
        try {
            pedidoId = Long.parseLong(request.get("pedido_id").toString());
            montoRecibido = request.get("monto").toString();
            metodoPago = request.get("metodo_pago").toString();
            simulacion = request.getOrDefault("simulacion", "aprobar").toString();
            if (!metodoPago.equals("tarjeta_simulada") && !metodoPago.equals("transferencia_simulada")) throw new Exception("Metodo invalido");
            if (!simulacion.equals("aprobar") && !simulacion.equals("rechazar")) throw new Exception("Simulacion invalida");
        } catch (Exception e) { return ResponseEntity.badRequest().body(Map.of("error", Map.of("codigo", "DATOS_INVALIDOS", "mensaje", "Campos invalidos"))); }

        // Hash normalizado
        String normalizedRequest = request.entrySet().stream().sorted(Map.Entry.comparingByKey()).map(e -> e.getKey() + "=" + e.getValue()).collect(Collectors.joining("&"));
        String solicitudHash;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(normalizedRequest.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) { String hex = Integer.toHexString(0xff & b); if (hex.length() == 1) hexString.append('0'); hexString.append(hex); }
            solicitudHash = hexString.toString();
        } catch (Exception e) { return ResponseEntity.internalServerError().build(); }

        // Validar idempotencia ANTES de llamar a Pedidos
        Optional<Pago> pagoExistente = pagoRepository.findByClaveIdempotencia(idempotencyKey);
        if (pagoExistente.isPresent()) {
            Pago p = pagoExistente.get();
            if (!p.getSolicitudHash().equals(solicitudHash)) return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", Map.of("codigo", "IDEMPOTENCIA_CONFLICTIVA", "mensaje", "La clave se usó con otros datos")));
            return ResponseEntity.ok(Map.of("mensaje", p.getEstado().equals("aprobado") ? "Pago procesado" : "Pago rechazado", "datos", Map.of("id", p.getId(), "pedido_id", p.getPedidoId(), "monto", p.getMonto().toString(), "moneda", "MXN", "metodo_pago", p.getMetodoPago(), "estado", p.getEstado(), "referencia", p.getReferencia(), "creado_en", p.getCreadoEn().toString())));
        }

        // Consultar Pedidos para validar monto y estado
        try {
            String pedidosUrl = System.getenv("PEDIDOS_API_URL") + "/api/pedidos/" + pedidoId;
            HttpHeaders headers = new HttpHeaders(); headers.set("X-Internal-Token", expectedToken);
            ResponseEntity<Map> pedidoResponse = restTemplate.exchange(pedidosUrl, HttpMethod.GET, new HttpEntity<>(headers), Map.class);
            
            Map<String, Object> pedidoData = (Map<String, Object>) pedidoResponse.getBody().get("datos");
            if (!"pendiente".equals(pedidoData.get("estado").toString())) return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", Map.of("codigo", "PEDIDO_NO_PAGABLE", "mensaje", "El pedido no esta pendiente")));
            if (!pedidoData.get("total").toString().equals(montoRecibido)) return ResponseEntity.badRequest().body(Map.of("error", Map.of("codigo", "MONTO_INVALIDO", "mensaje", "El monto no coincide")));
        } catch (Exception e) { return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", Map.of("codigo", "SERVICIO_NO_DISPONIBLE", "mensaje", "Error con Pedidos: " + e.getMessage()))); }

        // Guardar
        String estado = simulacion.equals("aprobar") ? "aprobado" : "rechazado";
        String referencia = "PAGO-" + String.format("%08d", (int)(Math.random() * 100000000));

        Pago nuevoPago = new Pago();
        nuevoPago.setPedidoId(pedidoId); nuevoPago.setMonto(new BigDecimal(montoRecibido)); nuevoPago.setMetodoPago(metodoPago);
        nuevoPago.setEstado(estado); nuevoPago.setReferencia(referencia); nuevoPago.setClaveIdempotencia(idempotencyKey); nuevoPago.setSolicitudHash(solicitudHash);

        try {
            pagoRepository.save(nuevoPago);
        } catch (Exception e) {
            if (e.getMessage().contains("idx_un_pago_aprobado") || e.getMessage().contains("clave_idempotencia") || e.getMessage().contains("referencia")) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", Map.of("codigo", "IDEMPOTENCIA_CONFLICTIVA", "mensaje", "Conflicto de concurrencia detectado")));
            }
            return ResponseEntity.internalServerError().body(Map.of("error", Map.of("codigo", "ERROR_INTERNO", "mensaje", "Error al guardar")));
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("mensaje", estado.equals("aprobado") ? "Pago procesado" : "Pago rechazado", "datos", Map.of("id", nuevoPago.getId(), "pedido_id", nuevoPago.getPedidoId(), "monto", nuevoPago.getMonto().toString(), "moneda", "MXN", "metodo_pago", nuevoPago.getMetodoPago(), "estado", nuevoPago.getEstado(), "referencia", nuevoPago.getReferencia(), "creado_en", nuevoPago.getCreadoEn().toString())));
    }

    private ResponseEntity<?> verificarAccesoPedido(
            Long pedidoId,
            String authHeader) {

        if (authHeader == null
                || !authHeader.startsWith("Bearer ")
                || authHeader.substring(7).isBlank()) {

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", Map.of(
                            "codigo", "TOKEN_REQUERIDO",
                            "mensaje", "Se requiere autenticacion"
                    )));
        }

        String pedidosApiUrl = System.getenv("PEDIDOS_API_URL");

        if (pedidosApiUrl == null || pedidosApiUrl.isBlank()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", Map.of(
                            "codigo", "SERVICIO_NO_DISPONIBLE",
                            "mensaje", "API Pedidos no configurada"
                    )));
        }

        try {
            String pedidosUrl = pedidosApiUrl
                    + "/api/pedidos/" + pedidoId;

            HttpHeaders headers = new HttpHeaders();

            // Reenviar el JWT original del usuario.
            headers.set("Authorization", authHeader);

            ResponseEntity<Map> respuesta = restTemplate.exchange(
                    pedidosUrl,
                    HttpMethod.GET,
                    new HttpEntity<>(headers),
                    Map.class
            );

            if (respuesta.getStatusCode().value() != 200
                    || respuesta.getBody() == null
                    || !(respuesta.getBody().get("datos") instanceof Map)) {

                return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                        .body(Map.of("error", Map.of(
                                "codigo", "RESPUESTA_INVALIDA",
                                "mensaje", "No se pudo verificar el pedido"
                        )));
            }

            // Pedidos confirmo que el usuario tiene acceso.
            return null;

        } catch (HttpStatusCodeException e) {

            int status = e.getStatusCode().value();

            if (status == 401) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", Map.of(
                                "codigo", "TOKEN_INVALIDO",
                                "mensaje", "Token invalido o expirado"
                        )));
            }

            if (status == 403) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("error", Map.of(
                                "codigo", "ACCESO_DENEGADO",
                                "mensaje", "No tienes permisos para consultar este pago"
                        )));
            }

            if (status == 404) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", Map.of(
                                "codigo", "PEDIDO_NO_ENCONTRADO",
                                "mensaje", "El pedido no existe"
                        )));
            }

            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", Map.of(
                            "codigo", "SERVICIO_NO_DISPONIBLE",
                            "mensaje", "No se pudo verificar el acceso al pedido"
                    )));

        } catch (Exception e) {

            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", Map.of(
                            "codigo", "SERVICIO_NO_DISPONIBLE",
                            "mensaje", "API Pedidos no disponible"
                    )));
        }
    }

    @GetMapping("/api/pagos/pedido/{pedido_id}")
    public ResponseEntity<?> consultarPago(
            @PathVariable("pedido_id") Long pedidoId,
            @RequestHeader(
                    value = "X-Internal-Token",
                    required = false
            ) String internalToken,
            @RequestHeader(
                    value = "Authorization",
                    required = false
            ) String authHeader) {

        if (pedidoId == null || pedidoId <= 0) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", Map.of(
                            "codigo", "DATOS_INVALIDOS",
                            "mensaje", "Identificador de pedido invalido"
                    )));
        }

        String expectedToken = System.getenv("INTERNAL_API_TOKEN");

        boolean isInternal =
                expectedToken != null
                && !expectedToken.isBlank()
                && internalToken != null
                && MessageDigest.isEqual(
                        expectedToken.getBytes(StandardCharsets.UTF_8),
                        internalToken.getBytes(StandardCharsets.UTF_8)
                );

        // Las solicitudes externas deben verificar la propiedad.
        if (!isInternal) {

            ResponseEntity<?> error =
                    verificarAccesoPedido(pedidoId, authHeader);

            if (error != null) {
                return error;
            }
        }

        // Preferir el pago aprobado.
        Optional<Pago> pagoAprobado =
                pagoRepository.findByPedidoIdAndEstado(
                        pedidoId,
                        "aprobado"
                );

        // Si no existe un pago aprobado, consultar el mas reciente.
        Pago pago = pagoAprobado.orElseGet(() ->
                pagoRepository
                        .findTopByPedidoIdOrderByCreadoEnDesc(pedidoId)
                        .orElse(null)
        );

        if (pago == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", Map.of(
                            "codigo", "PAGO_NO_ENCONTRADO",
                            "mensaje", "No hay pagos para este pedido"
                    )));
        }

        return ResponseEntity.ok(Map.of(
                "mensaje", "Comprobante encontrado",
                "datos", Map.of(
                        "id", pago.getId(),
                        "pedido_id", pago.getPedidoId(),
                        "monto", pago.getMonto().toString(),
                        "moneda", "MXN",
                        "metodo_pago", pago.getMetodoPago(),
                        "estado", pago.getEstado(),
                        "referencia", pago.getReferencia(),
                        "creado_en", pago.getCreadoEn().toString()
                )
        ));
    }
}