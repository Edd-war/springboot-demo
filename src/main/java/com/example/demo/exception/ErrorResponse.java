// =====================================================================================
// ARCHIVO: ErrorResponse.java
// UBICACIÓN: com.example.demo.exception
// PROPÓSITO: Define el formato estándar de TODAS las respuestas de error del API.
//            Cuando algo sale mal, el usuario recibe un JSON con este formato.
//
// ¿POR QUÉ ESTANDARIZAR LOS ERRORES?
// ------------------------------------
// Sin esto, cada error devolvería un formato diferente y el usuario del API
// no sabría qué esperar. Con un formato estándar, el frontend/cliente puede
// parsear CUALQUIER error de la misma manera.
//
// EJEMPLO DE RESPUESTA DE ERROR:
//   HTTP 404 Not Found
//   {
//     "status": 404,
//     "error": "Not Found",
//     "message": "No se encontró el cliente con ID: abc-123",
//     "timestamp": "2026-04-02T12:00:00Z"
//   }
//
// FLUJO: Excepción → GlobalExceptionHandler → crea ErrorResponse → JSON al usuario
// =====================================================================================
package com.example.demo.exception;

import java.time.Instant;

public class ErrorResponse {

    /** Código de estado HTTP numérico (404, 500, 400, etc.) */
    private int status;

    /** Nombre legible del error ("Not Found", "Bad Request", etc.) */
    private String error;

    /** Mensaje descriptivo de lo que salió mal. */
    private String message;

    /** Momento exacto en que ocurrió el error (para debugging y logs). */
    private Instant timestamp;

    // ==================================================================================
    // CONSTRUCTOR
    // ==================================================================================
    // Recibe los datos del error y automáticamente registra el timestamp actual.
    // Instant.now() captura el momento exacto en UTC.
    // ==================================================================================
    public ErrorResponse(int status, String error, String message) {
        this.status = status;
        this.error = error;
        this.message = message;
        this.timestamp = Instant.now();
    }

    // --- Getters (Jackson los necesita para serializar a JSON) ---

    public int getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public String getMessage() {
        return message;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}
