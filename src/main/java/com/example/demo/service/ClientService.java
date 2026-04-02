// =====================================================================================
// ARCHIVO: ClientService.java
// UBICACIÓN: com.example.demo.service
// PROPÓSITO: Capa de LÓGICA DE NEGOCIO. Aquí va toda la inteligencia de la aplicación:
//            validaciones, transformaciones de datos, orquestación de repositorios
//            y servicios auxiliares.
//
// ¿QUÉ ES LA "LÓGICA DE NEGOCIO"?
// ---------------------------------
// Son las REGLAS que definen cómo funciona tu aplicación. Ejemplos:
//   - "El nombre del cliente es obligatorio"
//   - "La categoría solo puede ser PREMIUM, STANDARD, BASIC o VIP"
//   - "Al crear un cliente, se debe enviar una notificación"
//   - "Al buscar un cliente que no existe, se debe devolver un error 404"
//
// ¿POR QUÉ SEPARAR SERVICE DE CONTROLLER?
// -----------------------------------------
// 1. REUTILIZACIÓN: La misma lógica se puede usar desde diferentes controllers,
//    desde un job programado, desde un listener de SQS, etc.
// 2. TESTEO: Puedes probar la lógica sin necesidad de un servidor HTTP.
// 3. MANTENIMIENTO: Si cambias la regla "nombre obligatorio" por "nombre opcional",
//    solo tocas el Service, no el Controller.
//
// PATRÓN COMPLETO:
//   Controller (HTTP) → Service (lógica de negocio) → Repository (base de datos)
//                                                  → NotificationService (SNS)
//
// El Service es el "orquestador" — coordina las llamadas entre Repository y
// otros servicios (como NotificationService).
// =====================================================================================
package com.example.demo.service;

import com.example.demo.exception.ClientNotFoundException;
import com.example.demo.model.ClientEntity;
import com.example.demo.model.ClientRequest;
import com.example.demo.repository.ClientRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service  // ← Spring crea un Bean de esta clase y lo hace disponible para inyección
public class ClientService {

    // ==================================================================================
    // DEPENDENCIAS INYECTADAS
    // ==================================================================================
    // Estas son las otras clases que el Service necesita para funcionar.
    // Spring las inyecta automáticamente en el constructor.
    //
    // ¿POR QUÉ SON "final"?
    // "final" significa que una vez asignadas en el constructor, no se pueden cambiar.
    // Es una buena práctica porque:
    //   - Garantiza inmutabilidad (no se reasignan accidentalmente)
    //   - Indica claramente que son dependencias fijas
    //   - El compilador te avisa si olvidas inicializarlas en el constructor
    // ==================================================================================

    /** Repositorio para operaciones CRUD en DynamoDB. */
    private final ClientRepository clientRepository;

    /** Servicio para enviar notificaciones a AWS SNS. */
    private final NotificationService notificationService;

    // ==================================================================================
    // CATEGORÍAS VÁLIDAS
    // ==================================================================================
    // Definimos las categorías permitidas como una lista constante.
    // Esto nos permite validar que el usuario envíe una categoría válida.
    //
    // List.of() crea una lista INMUTABLE (no se puede modificar después de crearla).
    // Es preferible a Arrays.asList() porque es verdaderamente inmutable.
    // ==================================================================================
    private static final List<String> VALID_CATEGORIES = List.of(
            "PREMIUM", "STANDARD", "BASIC", "VIP"
    );

    // ==================================================================================
    // CONSTRUCTOR (INYECCIÓN DE DEPENDENCIAS)
    // ==================================================================================
    // Spring ve que este constructor necesita ClientRepository y NotificationService.
    // Busca Beans de esos tipos en su contenedor y los pasa automáticamente.
    //
    // Esto se llama "Constructor Injection" y es la forma RECOMENDADA de inyección en
    // Spring (vs @Autowired en el campo, que es menos testeable).
    //
    // ORDEN DE CREACIÓN DE BEANS:
    // 1. Spring crea DynamoDbEnhancedClient (auto-configurado por Spring Cloud AWS)
    // 2. Spring crea SnsTemplate (auto-configurado por Spring Cloud AWS)
    // 3. Spring crea ClientRepository (inyectando DynamoDbEnhancedClient)
    // 4. Spring crea NotificationService (inyectando SnsTemplate)
    // 5. Spring crea ClientService (inyectando ClientRepository + NotificationService)
    // 6. Spring crea ClientController (inyectando ClientService)
    // ==================================================================================
    public ClientService(ClientRepository clientRepository, NotificationService notificationService) {
        this.clientRepository = clientRepository;
        this.notificationService = notificationService;
    }

    // ==================================================================================
    // OPERACIÓN: CREAR CLIENTE
    // ==================================================================================
    // Recibe un ClientRequest (DTO), lo valida, lo transforma en una Entity,
    // lo guarda en DynamoDB y envía una notificación SNS.
    //
    // FLUJO DETALLADO:
    // 1. Validamos los datos (nombre y categoría obligatorios)
    // 2. Generamos un UUID único como ID
    // 3. Registramos la fecha de creación
    // 4. Convertimos el DTO a Entity
    // 5. Guardamos en DynamoDB
    // 6. Enviamos notificación SNS (asíncrono, no bloquea si falla)
    // 7. Retornamos la Entity creada
    //
    // ¿QUÉ ES UUID?
    // UUID (Universally Unique Identifier) es un estándar para generar IDs únicos.
    // Ejemplo: "550e8400-e29b-41d4-a716-446655440000"
    // La probabilidad de colisión (generar el mismo UUID dos veces) es prácticamente 0.
    // ==================================================================================
    public ClientEntity createClient(ClientRequest request) {
        // --- PASO 1: VALIDACIÓN ---
        // Verificamos que los campos obligatorios estén presentes.
        // Si no, lanzamos IllegalArgumentException que el GlobalExceptionHandler
        // captura y convierte en HTTP 400 (Bad Request).
        validateRequest(request);

        // --- PASO 2: CREAR LA ENTITY ---
        ClientEntity entity = new ClientEntity();

        // Generamos un UUID único. randomUUID() genera uno basado en números aleatorios.
        entity.setId(UUID.randomUUID().toString());

        // Copiamos los datos del request (DTO) a la entity
        entity.setName(request.getName());
        entity.setEmail(request.getEmail());
        entity.setPhone(request.getPhone());

        // Convertimos la categoría a mayúsculas para consistencia en el GSI.
        // Así "premium", "Premium" y "PREMIUM" se guardan igual: "PREMIUM".
        entity.setCategory(request.getCategory().toUpperCase());

        // Registramos el timestamp de creación. Instant.now() = momento actual en UTC.
        entity.setCreatedAt(Instant.now());
        entity.setUpdatedAt(Instant.now());

        // --- PASO 3: GUARDAR EN DYNAMODB ---
        clientRepository.save(entity);

        // --- PASO 4: ENVIAR NOTIFICACIÓN SNS ---
        // Esto NO bloquea la respuesta si falla (graceful degradation en NotificationService)
        notificationService.notifyClientCreated(entity);

        // --- PASO 5: RETORNAR LA ENTITY CREADA ---
        // El Controller la usará para construir el ClientResponse
        return entity;
    }

    // ==================================================================================
    // OPERACIÓN: OBTENER CLIENTE POR ID
    // ==================================================================================
    // Busca un cliente por su ID. Si no existe, lanza ClientNotFoundException.
    //
    // ¿POR QUÉ LANZAR UNA EXCEPCIÓN EN VEZ DE RETORNAR null?
    // 1. CLARIDAD: El Controller no tiene que hacer "if (result == null)"
    // 2. CENTRALIZACIÓN: El GlobalExceptionHandler convierte la excepción en HTTP 404
    // 3. FLUJO LIMPIO: El "happy path" (camino exitoso) no tiene ifs
    // ==================================================================================
    public ClientEntity findById(String id) {
        ClientEntity entity = clientRepository.findById(id);

        // Si el repository retorna null, el cliente no existe
        if (entity == null) {
            // Lanzamos la excepción personalizada que el GlobalExceptionHandler captura
            throw new ClientNotFoundException(id);
        }

        return entity;
    }

    // ==================================================================================
    // OPERACIÓN: LISTAR TODOS LOS CLIENTES
    // ==================================================================================
    // Retorna todos los clientes de la tabla DynamoDB.
    // Delega directamente al Repository sin lógica adicional.
    //
    // ¿CUÁNDO AGREGARÍAS LÓGICA AQUÍ?
    // - Paginación: "solo devuelve los primeros 20"
    // - Filtrado: "excluye clientes inactivos"
    // - Ordenamiento: "ordena por nombre"
    // - Enriquecimiento: "agrega datos de otro servicio"
    // ==================================================================================
    public List<ClientEntity> findAll() {
        return clientRepository.findAll();
    }

    // ==================================================================================
    // OPERACIÓN: BUSCAR POR CATEGORÍA
    // ==================================================================================
    // Usa el GSI "category-index" para buscar eficientemente por categoría.
    //
    // Convertimos la categoría a mayúsculas para que la búsqueda no sea
    // case-sensitive: buscar "premium" find clientes guardados como "PREMIUM".
    // ==================================================================================
    public List<ClientEntity> findByCategory(String category) {
        return clientRepository.findByCategory(category.toUpperCase());
    }

    // ==================================================================================
    // OPERACIÓN: ACTUALIZAR CLIENTE
    // ==================================================================================
    // Actualiza un cliente existente con los nuevos datos del request.
    //
    // FLUJO DETALLADO:
    // 1. Buscamos el cliente existente (si no existe, lanza 404)
    // 2. Validamos los nuevos datos
    // 3. Actualizamos SOLO los campos que vienen en el request
    // 4. Actualizamos el timestamp "updatedAt"
    // 5. Guardamos en DynamoDB
    // 6. Enviamos notificación SNS de actualización
    // 7. Retornamos la entity actualizada
    //
    // NOTA: Mantenemos createdAt INTACTO — nunca debe cambiar.
    //       Solo actualizamos updatedAt con la nueva fecha.
    // ==================================================================================
    public ClientEntity updateClient(String id, ClientRequest request) {
        // PASO 1: Verificar que el cliente existe
        // findById() lanza ClientNotFoundException si no lo encuentra
        ClientEntity existingEntity = findById(id);

        // PASO 2: Validar los nuevos datos
        validateRequest(request);

        // PASO 3: Actualizar los campos con los nuevos valores
        existingEntity.setName(request.getName());
        existingEntity.setEmail(request.getEmail());
        existingEntity.setPhone(request.getPhone());
        existingEntity.setCategory(request.getCategory().toUpperCase());

        // PASO 4: Actualizar el timestamp — createdAt NO se toca
        existingEntity.setUpdatedAt(Instant.now());

        // PASO 5: Guardar en DynamoDB
        ClientEntity updatedEntity = clientRepository.update(existingEntity);

        // PASO 6: Notificar la actualización
        notificationService.notifyClientUpdated(updatedEntity);

        return updatedEntity;
    }

    // ==================================================================================
    // OPERACIÓN: ELIMINAR CLIENTE
    // ==================================================================================
    // Elimina un cliente por su ID.
    //
    // FLUJO:
    // 1. Verificamos que el cliente existe (si no, lanza 404)
    // 2. Lo eliminamos de DynamoDB
    // 3. Retornamos la entity eliminada (para confirmar al usuario qué se borró)
    //
    // NO enviamos notificación SNS al eliminar (según lo acordado, solo create y update).
    // ==================================================================================
    public ClientEntity deleteClient(String id) {
        // Verificar que existe antes de intentar borrar
        findById(id);  // Lanza ClientNotFoundException si no existe

        // Eliminar de DynamoDB y retornar el item eliminado
        return clientRepository.delete(id);
    }

    // ==================================================================================
    // MÉTODO PRIVADO: VALIDACIÓN DE DATOS
    // ==================================================================================
    // Valida que el ClientRequest tenga los campos obligatorios y valores válidos.
    //
    // ¿POR QUÉ "private"?
    // Porque es un método interno — solo lo usa esta clase.
    // No queremos que el Controller o cualquier otra clase lo llame directamente.
    //
    // Si la validación falla, lanza IllegalArgumentException que el
    // GlobalExceptionHandler captura y convierte en HTTP 400 (Bad Request).
    // ==================================================================================
    private void validateRequest(ClientRequest request) {
        // Validar nombre obligatorio
        if (request.getName() == null || request.getName().isBlank()) {
            throw new IllegalArgumentException("El nombre del cliente es obligatorio.");
            // isBlank() retorna true si el string está vacío o solo tiene espacios.
            // Ejemplo: "".isBlank() = true, "   ".isBlank() = true, "Juan".isBlank() = false
        }

        // Validar categoría obligatoria
        if (request.getCategory() == null || request.getCategory().isBlank()) {
            throw new IllegalArgumentException("La categoría del cliente es obligatoria.");
        }

        // Validar que la categoría sea una de las permitidas
        if (!VALID_CATEGORIES.contains(request.getCategory().toUpperCase())) {
            throw new IllegalArgumentException(
                    "Categoría inválida: '" + request.getCategory() + "'. " +
                    "Las categorías válidas son: " + VALID_CATEGORIES
            );
            // Ejemplo de mensaje: "Categoría inválida: 'GOLD'. Las categorías válidas son: [PREMIUM, STANDARD, BASIC, VIP]"
        }
    }
}
