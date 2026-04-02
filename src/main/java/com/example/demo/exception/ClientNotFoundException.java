// =====================================================================================
// ARCHIVO: ClientNotFoundException.java
// UBICACIÓN: com.example.demo.exception
// PROPÓSITO: Excepción personalizada que se lanza cuando se busca un cliente por ID
//            y no existe en la base de datos DynamoDB.
//
// ¿POR QUÉ CREAR EXCEPCIONES PERSONALIZADAS?
// --------------------------------------------
// 1. CLARIDAD: El nombre "ClientNotFoundException" dice exactamente qué pasó.
//    Comparado con usar un genérico "RuntimeException", es mucho más descriptivo.
// 2. MANEJO ESPECÍFICO: En el GlobalExceptionHandler, podemos capturar SOLO esta
//    excepción y devolver un HTTP 404 (Not Found), mientras que otras excepciones
//    devuelven un HTTP 500 (Internal Server Error).
// 3. BUENA PRÁCTICA: En APIs profesionales, cada tipo de error tiene su excepción.
//
// ¿POR QUÉ EXTENDER RuntimeException?
// ------------------------------------
// En Java hay dos tipos de excepciones:
//   - Checked (extends Exception): OBLIGAS al llamador a manejarla con try-catch.
//     Ejemplo: IOException — el compilador te fuerza a atraparla.
//   - Unchecked (extends RuntimeException): NO obligas al llamador.
//     Ejemplo: NullPointerException — puede ocurrir en cualquier momento.
//
// Usamos RuntimeException (unchecked) porque:
//   - No queremos ensuciar el código con try-catch en cada capa
//   - Spring las captura automáticamente con @ControllerAdvice
//   - Es el estándar en aplicaciones Spring Boot modernas
//
// FLUJO: Repository no encuentra el item → Service lanza ClientNotFoundException
//        → GlobalExceptionHandler la captura → Devuelve HTTP 404 con mensaje claro
// =====================================================================================
package com.example.demo.exception;

public class ClientNotFoundException extends RuntimeException {

    // ==================================================================================
    // CONSTRUCTOR
    // ==================================================================================
    // Recibe el ID del cliente que no se encontró y construye un mensaje descriptivo.
    // El mensaje se hereda de RuntimeException y se puede obtener con getMessage().
    //
    // super(mensaje) llama al constructor del padre (RuntimeException) para guardar
    // el mensaje de error internamente.
    //
    // Ejemplo de uso:
    //   throw new ClientNotFoundException("550e8400-e29b-41d4-a716-446655440000");
    //   → Mensaje: "No se encontró el cliente con ID: 550e8400-e29b-..."
    // ==================================================================================
    public ClientNotFoundException(String id) {
        super("No se encontró el cliente con ID: " + id);
    }
}
