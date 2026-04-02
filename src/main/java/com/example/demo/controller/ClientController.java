// =====================================================================================
// ARCHIVO: ClientController.java
// UBICACIÓN: com.example.demo.controller
// PROPÓSITO: Capa de PRESENTACIÓN / HTTP. Esta clase define los ENDPOINTS del API REST.
//            Es el "punto de entrada" de todas las peticiones HTTP a nuestra aplicación.
//
// ¿QUÉ ES UN CONTROLLER?
// -----------------------
// Un Controller es la clase que:
// 1. RECIBE peticiones HTTP (GET, POST, PUT, DELETE)
// 2. EXTRAE los datos de la petición (body, path params, query params)
// 3. DELEGA la lógica al Service
// 4. CONSTRUYE y RETORNA la respuesta HTTP
//
// ANALOGÍA: El Controller es como un MESERO en un restaurante:
// - Recibe el pedido del cliente (la petición HTTP)
// - Se lo pasa al chef (el Service)
// - El chef le devuelve el plato preparado
// - El mesero se lo entrega al cliente (la respuesta HTTP)
// - El mesero NO cocina (no tiene lógica de negocio)
//
// ¿QUÉ ES @RestController?
// -------------------------
// Es la combinación de dos anotaciones:
//   @Controller: "Esta clase maneja peticiones HTTP"
//   @ResponseBody: "Convierte automáticamente el return a JSON"
//
// Sin @ResponseBody, Spring intentaría buscar una vista HTML.
// Con @ResponseBody (incluido en @RestController), convierte el objeto Java a JSON.
//
// ¿QUÉ ES @RequestMapping("/api/clients")?
// ------------------------------------------
// Define el PREFIJO de TODAS las rutas de este Controller.
// Todos los endpoints empezarán con "/api/clients":
//   GET    /api/clients        → lista todos
//   GET    /api/clients/{id}   → busca uno por ID
//   POST   /api/clients        → crea uno nuevo
//   PUT    /api/clients/{id}   → actualiza uno existente
//   DELETE /api/clients/{id}   → elimina uno
//
// ¿POR QUÉ "/api/clients"?
// Es una convención REST poner:
//   /api → indica que es un API (vs una página web)
//   /clients → nombre del recurso en plural (convención REST)
// =====================================================================================
package com.example.demo.controller;

import com.example.demo.model.ClientEntity;
import com.example.demo.model.ClientRequest;
import com.example.demo.model.ClientResponse;
import com.example.demo.service.ClientService;

// --- Importaciones de Spring Web ---
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController                    // ← "Esta clase es un controller REST, convierte returns a JSON"
// Aceptamos ambas rutas:
// - /api/clients: Para pruebas locales limpias.
// - /default/api/clients: Para la configuración actual específica de tu API Gateway en AWS.
@RequestMapping(value = {"/api/clients", "/default/api/clients"})
public class ClientController {

    // ==================================================================================
    // DEPENDENCIA INYECTADA
    // ==================================================================================
    // El Controller SOLO depende del Service. NUNCA del Repository directamente.
    // Esto mantiene una separación limpia de responsabilidades:
    //   Controller → Service → Repository
    //
    // Si el Controller hablara directamente con el Repository, estaríamos saltándanos
    // la validación y la lógica de negocio del Service.
    // ==================================================================================
    private final ClientService clientService;

    // Constructor: Spring inyecta automáticamente el ClientService Bean
    public ClientController(ClientService clientService) {
        this.clientService = clientService;
    }

    // ==================================================================================
    // ENDPOINT: CREAR CLIENTE
    // ==================================================================================
    // HTTP:    POST /api/clients
    // BODY:    {"name": "Juan", "email": "juan@email.com", "phone": "+52...", "category": "PREMIUM"}
    // RETORNA: HTTP 201 Created + JSON del cliente creado
    //
    // @PostMapping:
    // Dice: "Cuando llegue una petición POST a /api/clients, ejecuta este método."
    // POST es el verbo HTTP para CREAR recursos nuevos (convención REST).
    //
    // @RequestBody ClientRequest request:
    // @RequestBody le dice a Spring: "Toma el JSON del body del request HTTP y
    // conviértelo a un objeto ClientRequest." Esto lo hace Jackson automáticamente.
    //
    // ResponseEntity<ClientResponse>:
    // ResponseEntity nos permite controlar TANTO el body de la respuesta como
    // el código HTTP de status. Alternativas:
    //   - return clientResponse → siempre devuelve HTTP 200 OK
    //   - return ResponseEntity.status(201).body(clientResponse) → devuelve HTTP 201 Created
    //
    // HTTP 201 Created es el código correcto para "recurso creado exitosamente".
    // Es más semántico que 200 OK, que es genérico.
    // ==================================================================================
    @PostMapping
    public ResponseEntity<ClientResponse> createClient(@RequestBody ClientRequest request) {
        // 1. Delegamos al Service toda la lógica (validación, UUID, DynamoDB, SNS)
        ClientEntity createdEntity = clientService.createClient(request);

        // 2. Construimos el DTO de respuesta a partir de la Entity
        ClientResponse response = new ClientResponse(createdEntity, "Cliente creado exitosamente.");

        // 3. Retornamos HTTP 201 Created con el body
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
        // HttpStatus.CREATED = código 201
    }

    // ==================================================================================
    // ENDPOINT: OBTENER CLIENTE POR ID
    // ==================================================================================
    // HTTP:    GET /api/clients/{id}
    // EJEMPLO: GET /api/clients/550e8400-e29b-41d4-a716-446655440000
    // RETORNA: HTTP 200 OK + JSON del cliente encontrado
    //
    // @GetMapping("/{id}"):
    // Dice: "Cuando llegue un GET a /api/clients/ALGO, ejecuta este método."
    // {id} es un "path variable" — la parte de la URL que cambia.
    //
    // @PathVariable String id:
    // Extrae el valor de {id} de la URL y lo pasa como parámetro.
    // Ejemplo: GET /api/clients/abc-123 → id = "abc-123"
    //
    // Si el cliente no existe, el Service lanza ClientNotFoundException,
    // el GlobalExceptionHandler la captura y devuelve HTTP 404.
    // ==================================================================================
    @GetMapping("/{id}")
    public ResponseEntity<ClientResponse> getClientById(@PathVariable String id) {
        ClientEntity entity = clientService.findById(id);
        ClientResponse response = new ClientResponse(entity, "Cliente encontrado.");
        return ResponseEntity.ok(response);
        // ResponseEntity.ok() es un atajo para ResponseEntity.status(200).body(...)
    }

    // ==================================================================================
    // ENDPOINT: LISTAR TODOS LOS CLIENTES (con filtro opcional por categoría)
    // ==================================================================================
    // HTTP:    GET /api/clients           → lista todos
    //          GET /api/clients?category=PREMIUM  → filtra por categoría
    // RETORNA: HTTP 200 OK + JSON array de clientes
    //
    // @RequestParam(required = false):
    // Extrae un parámetro de la URL (query string, después del "?").
    //   required = false: el parámetro es OPCIONAL. Si no viene, category = null.
    //   required = true (default): si no viene, Spring devuelve HTTP 400.
    //
    // Ejemplo de URLs:
    //   GET /api/clients                → category = null → devuelve TODOS
    //   GET /api/clients?category=VIP   → category = "VIP" → devuelve solo VIPs
    //
    // Lógica:
    //   - Si category NO viene (null) → Service.findAll()
    //   - Si category SÍ viene → Service.findByCategory() que usa el GSI
    // ==================================================================================
    @GetMapping
    public ResponseEntity<List<ClientResponse>> getAllClients(
            @RequestParam(required = false) String category) {

        List<ClientEntity> entities;

        if (category != null && !category.isBlank()) {
            // Filtrar por categoría usando el GSI
            entities = clientService.findByCategory(category);
        } else {
            // Sin filtro: traer todos
            entities = clientService.findAll();
        }

        // Convertimos cada Entity a un ClientResponse usando el constructor de conveniencia.
        // .stream().map().toList() es una "pipeline de streams" de Java:
        //   1. .stream() → convierte la lista a un flujo procesable
        //   2. .map(e -> new ClientResponse(e, "...")) → transforma cada elemento
        //   3. .toList() → recolecta los resultados en una nueva lista
        //
        // Es equivalente a un for-each pero más conciso:
        //   List<ClientResponse> responses = new ArrayList<>();
        //   for (ClientEntity e : entities) {
        //       responses.add(new ClientResponse(e, "OK"));
        //   }
        List<ClientResponse> responses = entities.stream()
                .map(entity -> new ClientResponse(entity, "OK"))
                .toList();

        return ResponseEntity.ok(responses);
    }

    // ==================================================================================
    // ENDPOINT: ACTUALIZAR CLIENTE
    // ==================================================================================
    // HTTP:    PUT /api/clients/{id}
    // BODY:    {"name": "Juan Actualizado", "email": "nuevo@email.com", ...}
    // RETORNA: HTTP 200 OK + JSON del cliente actualizado
    //
    // @PutMapping("/{id}"):
    // PUT es el verbo HTTP para ACTUALIZAR/REEMPLAZAR un recurso existente (convención REST).
    //
    // Combinamos @PathVariable (para el ID de la URL) con @RequestBody (para los nuevos datos).
    // El Service se encarga de verificar que el cliente existe y validar los datos.
    // ==================================================================================
    @PutMapping("/{id}")
    public ResponseEntity<ClientResponse> updateClient(
            @PathVariable String id,
            @RequestBody ClientRequest request) {

        ClientEntity updatedEntity = clientService.updateClient(id, request);
        ClientResponse response = new ClientResponse(updatedEntity, "Cliente actualizado exitosamente.");
        return ResponseEntity.ok(response);
    }

    // ==================================================================================
    // ENDPOINT: ELIMINAR CLIENTE
    // ==================================================================================
    // HTTP:    DELETE /api/clients/{id}
    // RETORNA: HTTP 200 OK + JSON del cliente eliminado
    //
    // @DeleteMapping("/{id}"):
    // DELETE es el verbo HTTP para ELIMINAR un recurso (convención REST).
    //
    // Retornamos los datos del cliente eliminado como confirmación.
    // Algunos APIs usan HTTP 204 (No Content) sin body, pero devolver el objeto
    // eliminado es útil para que el frontend pueda mostrar "Se eliminó a Juan".
    //
    // Si el cliente no existe, el Service lanza ClientNotFoundException → HTTP 404.
    // ==================================================================================
    @DeleteMapping("/{id}")
    public ResponseEntity<ClientResponse> deleteClient(@PathVariable String id) {
        ClientEntity deletedEntity = clientService.deleteClient(id);
        ClientResponse response = new ClientResponse(deletedEntity, "Cliente eliminado exitosamente.");
        return ResponseEntity.ok(response);
    }
}
