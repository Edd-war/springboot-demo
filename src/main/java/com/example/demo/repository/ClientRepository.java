// =====================================================================================
// ARCHIVO: ClientRepository.java
// UBICACIÓN: com.example.demo.repository
// PROPÓSITO: Capa de ACCESO A DATOS. Esta clase es la ÚNICA que habla con DynamoDB.
//            Contiene todas las operaciones CRUD (Create, Read, Update, Delete).
//
// ¿QUÉ ES UN REPOSITORY?
// -----------------------
// En la arquitectura por capas de Spring, el Repository es la capa más "baja":
//   Controller (HTTP) → Service (lógica) → Repository (base de datos)
//
// RESPONSABILIDADES del Repository:
//   ✅ Guardar datos en DynamoDB
//   ✅ Leer datos de DynamoDB
//   ✅ Actualizar datos en DynamoDB
//   ✅ Eliminar datos de DynamoDB
//   ❌ NO contiene lógica de negocio (eso va en el Service)
//   ❌ NO sabe nada sobre HTTP, JSON, ni requests (eso va en el Controller)
//
// ANALOGÍA: Si tu aplicación fuera un restaurante:
//   - Controller = El mesero (recibe la orden del cliente)
//   - Service = El chef (procesa la orden, decide cómo cocinar)
//   - Repository = La despensa (guarda y saca los ingredientes)
//
// ¿QUÉ ES @Repository?
// ---------------------
// Es una anotación de Spring que:
// 1. Marca esta clase como un "Bean" de Spring (Spring la crea y maneja su ciclo de vida)
// 2. Indica que es una capa de acceso a datos
// 3. Permite la traducción automática de excepciones de la base de datos
//
// ¿QUÉ ES UN "BEAN"?
// -------------------
// Un Bean es un objeto que Spring crea, configura y gestiona automáticamente.
// En lugar de hacer "new ClientRepository()" manualmente, Spring lo crea por ti
// y lo "inyecta" donde lo necesites (como en el Service).
// Esto se llama "Inversión de Control" (IoC) y "Inyección de Dependencias" (DI).
// =====================================================================================
package com.example.demo.repository;

import com.example.demo.model.ClientEntity;

// --- Importaciones del DynamoDB Enhanced Client ---
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbIndex;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.enhanced.dynamodb.model.ScanEnhancedRequest;

// --- Importaciones de Spring ---
import org.springframework.stereotype.Repository;

// --- Importaciones de Java ---
import java.util.ArrayList;
import java.util.List;

@Repository  // ← Le dice a Spring: "Crea un Bean de esta clase para acceso a datos"
public class ClientRepository {

    // ==================================================================================
    // DEPENDENCIAS INYECTADAS
    // ==================================================================================

    // DynamoDbTable<ClientEntity> es el "puente" entre Java y la tabla DynamoDB.
    // Piensa en él como un "objeto tabla" que sabe cómo convertir ClientEntity ↔ DynamoDB.
    //
    // Es similar a un EntityManager en JPA/Hibernate, pero específico para DynamoDB.
    // Ejemplo: table.putItem(entity) → guarda el entity en DynamoDB.
    private final DynamoDbTable<ClientEntity> table;

    // Referencia al Global Secondary Index (GSI) "category-index".
    // Este objeto nos permite hacer queries eficientes por categoría.
    private final DynamoDbIndex<ClientEntity> categoryIndex;

    // ==================================================================================
    // NOMBRE DE LA TABLA DYNAMODB
    // ==================================================================================
    // Constante con el nombre de la tabla tal como está en AWS.
    // Usar una constante evita errores de tipeo y facilita cambios futuros.
    // ==================================================================================
    private static final String TABLE_NAME = "DevinwarelabsClients";

    // ==================================================================================
    // CONSTRUCTOR (INYECCIÓN DE DEPENDENCIAS)
    // ==================================================================================
    // Spring automáticamente pasa ("inyecta") el DynamoDbEnhancedClient aquí.
    //
    // ¿DE DÓNDE SALE el DynamoDbEnhancedClient?
    // Spring Cloud AWS (la dependencia spring-cloud-aws-starter-dynamodb en el pom.xml)
    // lo crea automáticamente como un Bean. Cuando Spring ve que este constructor
    // necesita un DynamoDbEnhancedClient, busca en sus Beans y lo encuentra.
    // Esto se llama "Autowiring" (cableado automático).
    //
    // TableSchema.fromBean(ClientEntity.class):
    // Lee las anotaciones @DynamoDbBean, @DynamoDbPartitionKey, etc. de ClientEntity
    // y crea un "esquema" que sabe cómo mapear los atributos Java ↔ DynamoDB.
    // ==================================================================================
    public ClientRepository(DynamoDbEnhancedClient enhancedClient) {
        // Creamos la referencia a la tabla "DevinwarelabsClients"
        this.table = enhancedClient.table(TABLE_NAME, TableSchema.fromBean(ClientEntity.class));

        // Obtenemos la referencia al GSI para búsquedas por categoría
        this.categoryIndex = table.index("category-index");
    }

    // ==================================================================================
    // OPERACIÓN: GUARDAR (Create)
    // ==================================================================================
    // Guarda un nuevo ClientEntity en la tabla DynamoDB.
    //
    // ¿QUÉ HACE putItem() INTERNAMENTE?
    // 1. Convierte el objeto Java a un Map<String, AttributeValue>
    // 2. Envía una solicitud "PutItem" a DynamoDB via HTTP/HTTPS
    // 3. DynamoDB guarda el item en la partición correspondiente (según el id)
    //
    // IMPORTANTE: Si ya existe un item con el mismo "id", putItem() lo SOBREESCRIBE
    // silenciosamente. Por eso generamos IDs únicos con UUID.
    // ==================================================================================
    public void save(ClientEntity entity) {
        table.putItem(entity);
    }

    // ==================================================================================
    // OPERACIÓN: BUSCAR POR ID (Read - uno)
    // ==================================================================================
    // Busca un item en DynamoDB por su Partition Key (id).
    //
    // ¿QUÉ ES Key.builder().partitionValue(id).build()?
    // Construye un objeto "Key" que DynamoDB usa para localizar el item.
    // En DynamoDB, siempre necesitas la Partition Key para buscar un item específico.
    // Es como hacer: SELECT * FROM clients WHERE id = 'abc-123' en SQL.
    //
    // getItem() retorna:
    //   - El ClientEntity si lo encuentra
    //   - null si no existe (el Service se encarga de lanzar la excepción)
    // ==================================================================================
    public ClientEntity findById(String id) {
        Key key = Key.builder()
                .partitionValue(id)  // ← El valor del id que estamos buscando
                .build();

        return table.getItem(key);   // ← Retorna el item o null
    }

    // ==================================================================================
    // OPERACIÓN: LISTAR TODOS (Read - todos)
    // ==================================================================================
    // Lee TODOS los items de la tabla DynamoDB.
    //
    // ¿QUÉ ES scan()?
    // Es la operación que lee TODOS los items de una tabla. Es equivalente a:
    //   SELECT * FROM clients; en SQL.
    //
    // ⚠️ ADVERTENCIA DE RENDIMIENTO:
    // Scan lee TODA la tabla sequencialmente. Esto es:
    //   - LENTO para tablas grandes (miles/millones de items)
    //   - COSTOSO en términos de RCU (Read Capacity Units = costos de AWS)
    //
    // Para producción con muchos datos, deberías usar paginación o queries con GSI.
    // Para este proyecto de aprendizaje, scan está bien.
    //
    // scan().items() retorna un iterador. Lo recorremos y agregamos a una lista.
    // ==================================================================================
    public List<ClientEntity> findAll() {
        List<ClientEntity> clients = new ArrayList<>();

        // scan() devuelve los items en "páginas". .items() nos da un iterador
        // que recorre todas las páginas automáticamente.
        table.scan(ScanEnhancedRequest.builder().build())
                .items()
                .forEach(clients::add);  // ← Agrega cada item a la lista

        // clients::add es un "Method Reference" de Java. Es equivalente a escribir:
        // .forEach(item -> clients.add(item));
        // Ambas formas hacen lo mismo, pero ::add es más conciso.

        return clients;
    }

    // ==================================================================================
    // OPERACIÓN: BUSCAR POR CATEGORÍA (Read - filtrado por GSI)
    // ==================================================================================
    // Usa el Global Secondary Index "category-index" para buscar todos los clientes
    // de una categoría específica de forma EFICIENTE.
    //
    // ¿CUÁL ES LA DIFERENCIA CON scan()?
    // - scan() lee TODA la tabla y filtra en el cliente (lento)
    // - query() en un GSI lee SOLO los items de esa categoría (rápido)
    //
    // Es como la diferencia en SQL entre:
    //   - scan: SELECT * FROM clients → filtrar en la app
    //   - query GSI: SELECT * FROM clients WHERE category = 'PREMIUM' (usa el índice)
    //
    // QueryConditional.keyEqualTo():
    // Construye la condición: "busca items donde la partition key del GSI = category"
    // ==================================================================================
    public List<ClientEntity> findByCategory(String category) {
        List<ClientEntity> clients = new ArrayList<>();

        // Construimos la condición de búsqueda para el GSI
        QueryConditional queryConditional = QueryConditional.keyEqualTo(
                Key.builder()
                        .partitionValue(category)  // ← Valor de categoría a buscar
                        .build()
        );

        // Ejecutamos el query en el GSI "category-index"
        categoryIndex.query(queryConditional)
                .forEach(page -> page.items().forEach(clients::add));
        // ↑ El resultado viene en "páginas" (Page). Cada página tiene una lista de items.
        // Recorremos cada página y cada item dentro de la página.

        return clients;
    }

    // ==================================================================================
    // OPERACIÓN: ACTUALIZAR (Update)
    // ==================================================================================
    // Actualiza un item existente en DynamoDB.
    //
    // updateItem() hace lo siguiente internamente:
    // 1. Toma el objeto Java con los nuevos valores
    // 2. Busca el item por su Partition Key (id)
    // 3. Reemplaza TODOS los atributos con los nuevos valores
    // 4. Retorna el item actualizado desde DynamoDB
    //
    // NOTA: updateItem() es un "full replace" — sobreescribe todos los campos.
    // Por eso en el Service nos aseguramos de llenar TODOS los campos antes de llamar.
    // ==================================================================================
    public ClientEntity update(ClientEntity entity) {
        return table.updateItem(entity);
    }

    // ==================================================================================
    // OPERACIÓN: ELIMINAR (Delete)
    // ==================================================================================
    // Elimina un item de DynamoDB por su Partition Key (id).
    //
    // deleteItem() retorna:
    //   - El item eliminado (si existía) — útil para confirmar qué se eliminó
    //   - null si el item no existía
    //
    // Key.builder().partitionValue(id) construye la clave para localizar el item.
    // ==================================================================================
    public ClientEntity delete(String id) {
        Key key = Key.builder()
                .partitionValue(id)
                .build();

        return table.deleteItem(key);
    }
}
