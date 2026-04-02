// =====================================================================================
// ARCHIVO: ClientRequest.java
// UBICACIÓN: com.example.demo.model
// PROPÓSITO: DTO (Data Transfer Object) que representa los datos que el cliente
//            envía al servidor cuando quiere CREAR o ACTUALIZAR un cliente.
//
// ¿QUÉ ES UN DTO?
// ----------------
// Un DTO es un objeto simple que se usa para TRANSFERIR datos entre capas.
// En este caso, transporta datos desde la petición HTTP hasta nuestro Service.
//
// ¿POR QUÉ NO USAR LA ENTITY DIRECTAMENTE?
// ------------------------------------------
// 1. SEGURIDAD: El usuario podría enviar un "id" o "createdAt" malicioso.
//    Con un DTO, controlamos EXACTAMENTE qué campos aceptamos.
// 2. DESACOPLAMIENTO: Si la tabla DynamoDB cambia, no afecta al API público.
// 3. VALIDACIÓN: Podemos agregar reglas de validación solo al DTO.
//
// EJEMPLO DE USO:
// El cliente envía este JSON en el body de un POST/PUT:
//   {
//     "name": "Juan Pérez",
//     "email": "juan@email.com",
//     "phone": "+52 123 456 7890",
//     "category": "PREMIUM"
//   }
// Spring automáticamente convierte ese JSON a un objeto ClientRequest.
// Ese proceso se llama "deserialización" y lo hace la librería Jackson.
//
// FLUJO: JSON del body HTTP → Jackson deserializa → ClientRequest → Controller → Service
// =====================================================================================
package com.example.demo.model;

public class ClientRequest {

    // ==================================================================================
    // CAMPOS DEL DTO
    // ==================================================================================
    // Estos son los ÚNICOS campos que aceptamos del usuario.
    // Nótese que NO incluimos: id (lo genera el servidor), createdAt, updatedAt
    // (los genera el servidor automáticamente). Esto es intencional para seguridad.
    // ==================================================================================

    /** Nombre completo del cliente. Obligatorio. */
    private String name;

    /** Correo electrónico del cliente. Opcional. */
    private String email;

    /** Número de teléfono del cliente. Opcional. */
    private String phone;

    /** Categoría del cliente: PREMIUM, STANDARD, BASIC, VIP. Obligatorio.
     *  Se usa para clasificar y filtrar clientes en consultas por GSI. */
    private String category;

    // ==================================================================================
    // GETTERS Y SETTERS
    // ==================================================================================
    // Jackson (la librería de serialización JSON de Spring) NECESITA estos métodos
    // para poder convertir el JSON del request a este objeto Java.
    //
    // Proceso interno de Jackson:
    // 1. Lee el JSON: {"name": "Juan", ...}
    // 2. Crea un new ClientRequest() vacío
    // 3. Llama a setName("Juan"), setEmail(...), etc.
    // ==================================================================================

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
}
