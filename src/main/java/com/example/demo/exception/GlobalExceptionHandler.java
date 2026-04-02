// =====================================================================================
// ARCHIVO: GlobalExceptionHandler.java
// UBICACIÓN: com.example.demo.exception
// PROPÓSITO: Captura y maneja TODAS las excepciones del API de forma centralizada.
//            Sin esto, una excepción devolvería un stack trace horrible al usuario.
//
// ¿QUÉ ES @ControllerAdvice?
// ---------------------------
// Es una anotación especial de Spring que dice:
// "Esta clase se aplica a TODOS los controladores (@RestController) de la aplicación."
//
// Funciona como un "interceptor global" de excepciones:
// 1. Un Controller lanza una excepción (ej: ClientNotFoundException)
// 2. Spring DETIENE el flujo normal
// 3. Spring busca en los @ControllerAdvice un método @ExceptionHandler
//    que maneje ese tipo de excepción
// 4. Ejecuta ese método y devuelve su resultado como respuesta HTTP
//
// SIN @ControllerAdvice:
//   → El usuario vería un error 500 con el stack trace completo (inseguro y feo)
//
// CON @ControllerAdvice:
//   → El usuario ve un JSON limpio con un mensaje claro y el código HTTP correcto
//
// NOTA: @RestControllerAdvice = @ControllerAdvice + @ResponseBody
// El @ResponseBody hace que el return se convierta automáticamente a JSON.
// =====================================================================================
package com.example.demo.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// =====================================================================================
// @RestControllerAdvice:
// Combina dos anotaciones:
//   - @ControllerAdvice: "Aplica esta clase a todos los controllers"
//   - @ResponseBody: "Convierte el return a JSON automáticamente"
//
// Spring escanea esta clase al arrancar y registra los @ExceptionHandler.
// Cuando cualquier Controller lanza una excepción, Spring la busca aquí.
// =====================================================================================
@RestControllerAdvice
public class GlobalExceptionHandler {

    // ==================================================================================
    // HANDLER PARA: ClientNotFoundException
    // ==================================================================================
    // @ExceptionHandler(ClientNotFoundException.class):
    // Le dice a Spring: "Cuando se lance una ClientNotFoundException en cualquier
    // Controller, ejecuta ESTE método en lugar de devolver un error genérico."
    //
    // FLUJO COMPLETO:
    // 1. ClientController.getClientById("id-inexistente")
    // 2. ClientService.findById("id-inexistente")
    // 3. ClientRepository no encuentra el item → retorna null
    // 4. ClientService lanza: throw new ClientNotFoundException("id-inexistente")
    // 5. Spring intercepta la excepción
    // 6. Spring busca un @ExceptionHandler para ClientNotFoundException
    // 7. Encuentra ESTE método y lo ejecuta
    // 8. Devuelve HTTP 404 con el ErrorResponse en JSON
    //
    // RESULTADO QUE VE EL USUARIO:
    //   HTTP 404 Not Found
    //   {
    //     "status": 404,
    //     "error": "Not Found",
    //     "message": "No se encontró el cliente con ID: id-inexistente",
    //     "timestamp": "2026-04-02T12:00:00Z"
    //   }
    // ==================================================================================
    @ExceptionHandler(ClientNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleClientNotFound(ClientNotFoundException ex) {
        // Creamos un ErrorResponse con los datos del error
        ErrorResponse errorResponse = new ErrorResponse(
                HttpStatus.NOT_FOUND.value(),    // 404
                "Not Found",                      // Nombre del error HTTP
                ex.getMessage()                   // "No se encontró el cliente con ID: ..."
        );

        // ResponseEntity nos permite controlar TANTO el body (JSON) como el status HTTP.
        // ResponseEntity.status(404).body(errorResponse) → HTTP 404 + JSON del error
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
    }

    // ==================================================================================
    // HANDLER PARA: IllegalArgumentException
    // ==================================================================================
    // Captura errores de validación (ej: nombre vacío, categoría inválida).
    // Devuelve HTTP 400 (Bad Request) — indica que el REQUEST del usuario está mal.
    //
    // HTTP 400 = "Tu petición está mal formada, revisa los datos que enviaste"
    // HTTP 404 = "Lo que buscas no existe"
    // HTTP 500 = "Error interno del servidor (es culpa nuestra)"
    // ==================================================================================
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleBadRequest(IllegalArgumentException ex) {
        ErrorResponse errorResponse = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),   // 400
                "Bad Request",                     // Nombre del error HTTP
                ex.getMessage()                    // Mensaje de validación específico
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
    }

    // ==================================================================================
    // HANDLER GENÉRICO: Exception (catch-all)
    // ==================================================================================
    // Si ocurre CUALQUIER excepción que no sea ClientNotFoundException ni
    // IllegalArgumentException, este método la captura como último recurso.
    //
    // Es la "red de seguridad" para que el usuario NUNCA vea un stack trace.
    // Devuelve HTTP 500 con un mensaje genérico (no revelamos detalles internos
    // por seguridad, pero sí logueamos el error para debugging).
    // ==================================================================================
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        // Imprimimos el stack trace completo en los logs (CloudWatch) para debugging.
        // El usuario NO ve esto — solo ve el ErrorResponse limpio.
        System.err.println("Error inesperado: " + ex.getMessage());
        ex.printStackTrace();

        ErrorResponse errorResponse = new ErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR.value(), // 500
                "Internal Server Error",                   // Nombre del error HTTP
                "Ocurrió un error interno. Contacte al administrador."
        );

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
    }
}
