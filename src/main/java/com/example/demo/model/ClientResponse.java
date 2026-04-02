// =====================================================================================
// ARCHIVO: ClientResponse.java
// UBICACIÓN: com.example.demo.model
// PROPÓSITO: DTO de SALIDA. Representa los datos que nuestro API devuelve al cliente
//            después de cualquier operación (crear, leer, actualizar, eliminar).
//
// ¿POR QUÉ UN DTO DE SALIDA SEPARADO?
// -------------------------------------
// 1. CONTROL: Decidimos exactamente qué información enviar al usuario.
//    Por ejemplo, podríamos ocultar campos internos que no queremos exponer.
// 2. FORMATO: Podemos agregar campos extra como "message" (mensaje de estado)
//    que no existen en la Entity pero son útiles para el usuario del API.
// 3. CONSISTENCIA: Todas las respuestas del API tienen el mismo formato predecible.
//
// EJEMPLO DE RESPUESTA JSON:
//   {
//     "id": "550e8400-e29b-41d4-a716-446655440000",
//     "name": "Juan Pérez",
//     "email": "juan@email.com",
//     "phone": "+52 123 456 7890",
//     "category": "PREMIUM",
//     "createdAt": "2026-04-02T12:00:00Z",
//     "updatedAt": "2026-04-02T12:00:00Z",
//     "message": "Cliente creado exitosamente"
//   }
//
// FLUJO: Service → ClientResponse → Controller → Jackson serializa → JSON al usuario
// =====================================================================================
package com.example.demo.model;

import java.time.Instant;

public class ClientResponse {

    // ==================================================================================
    // CAMPOS DE LA RESPUESTA
    // ==================================================================================
    // Incluimos todos los campos de la Entity + un campo "message" adicional
    // para comunicar el resultado de la operación al usuario.
    // ==================================================================================

    /** Identificador único del cliente (generado por el servidor). */
    private String id;

    /** Nombre completo del cliente. */
    private String name;

    /** Correo electrónico del cliente. */
    private String email;

    /** Número de teléfono del cliente. */
    private String phone;

    /** Categoría del cliente (PREMIUM, STANDARD, BASIC, VIP). */
    private String category;

    /** Fecha y hora de creación del registro. */
    private Instant createdAt;

    /** Fecha y hora de la última actualización. */
    private Instant updatedAt;

    /** Mensaje descriptivo del resultado de la operación.
     *  Ejemplos: "Cliente creado exitosamente", "Cliente actualizado", etc. */
    private String message;

    // ==================================================================================
    // CONSTRUCTORES
    // ==================================================================================

    /**
     * Constructor vacío. Jackson lo necesita para la serialización/deserialización.
     * Aunque principalmente serializamos (Java → JSON), Jackson puede necesitar
     * crear instancias vacías internamente.
     */
    public ClientResponse() {
    }

    /**
     * Constructor de conveniencia que crea un ClientResponse a partir de una Entity.
     * Esto nos evita tener que hacer setId(), setName(), etc. uno por uno cada vez.
     *
     * @param entity  El objeto ClientEntity que viene de DynamoDB
     * @param message El mensaje descriptivo para el usuario
     */
    public ClientResponse(ClientEntity entity, String message) {
        this.id = entity.getId();
        this.name = entity.getName();
        this.email = entity.getEmail();
        this.phone = entity.getPhone();
        this.category = entity.getCategory();
        this.createdAt = entity.getCreatedAt();
        this.updatedAt = entity.getUpdatedAt();
        this.message = message;
    }

    // ==================================================================================
    // GETTERS Y SETTERS
    // ==================================================================================
    // Jackson usa los GETTERS para convertir este objeto a JSON (serialización).
    // Proceso interno:
    // 1. Jackson recibe el objeto ClientResponse
    // 2. Llama a getId(), getName(), getEmail(), etc.
    // 3. Construye el JSON: {"id": "...", "name": "...", ...}
    // 4. Lo envía como respuesta HTTP al cliente
    // ==================================================================================

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
