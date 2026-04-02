// =====================================================================================
// ARCHIVO: ClientEntity.java
// UBICACIÓN: com.example.demo.model
// PROPÓSITO: Representa un "Cliente" tal como se guarda en la tabla DynamoDB.
//            En el mundo de Spring/Java, a esto se le llama "Entity" o "Modelo de Datos".
//
// ¿QUÉ ES UNA ENTITY?
// --------------------
// Una Entity es una clase Java que mapea directamente a una tabla en la base de datos.
// Cada instancia (objeto) de esta clase = una fila/item en la tabla.
// Cada campo (variable) de esta clase = una columna/atributo en la tabla.
//
// ¿QUÉ ES DynamoDB?
// ------------------
// DynamoDB es la base de datos NoSQL de AWS. A diferencia de SQL (tablas con columnas fijas),
// DynamoDB es "schema-less": cada item puede tener diferentes atributos.
// Pero nosotros usamos anotaciones Java para definir la estructura que esperamos.
//
// FLUJO: Controller → Service → Repository → [ClientEntity] → DynamoDB
// =====================================================================================
package com.example.demo.model;

// --- IMPORTACIONES DE DynamoDB Enhanced Client ---
// El "Enhanced Client" es una capa de alto nivel que nos permite trabajar con
// objetos Java directamente, sin tener que construir maps de atributos manualmente.
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;

// --- IMPORTACIÓN PARA MANEJO DE FECHAS ---
// Instant representa un punto exacto en el tiempo (timestamp). Es el tipo recomendado
// en Java moderno para guardar fechas/horas, ya que no depende de zona horaria.
import java.time.Instant;

// =====================================================================================
// @DynamoDbBean:
// Esta anotación le dice al SDK de AWS: "Esta clase es un item de DynamoDB".
// El Enhanced Client usa esta anotación para saber cómo convertir entre
// el objeto Java ↔ el item de DynamoDB automáticamente (proceso llamado "mapping").
//
// REQUISITOS de @DynamoDbBean:
// 1. La clase debe tener un constructor vacío (sin parámetros)
// 2. Cada campo debe tener getters y setters públicos
// 3. Al menos un campo debe estar marcado como @DynamoDbPartitionKey
// =====================================================================================
@DynamoDbBean
public class ClientEntity {

    // ==================================================================================
    // CAMPOS DE LA ENTITY
    // ==================================================================================
    // Cada campo aquí se convierte en un "atributo" dentro del item de DynamoDB.
    // Por ejemplo, si guardamos un ClientEntity con id="123" y name="Juan",
    // en DynamoDB se verá así:
    //   { "id": "123", "name": "Juan", "email": "...", ... }
    // ==================================================================================

    /** Identificador único del cliente (UUID generado automáticamente). */
    private String id;

    /** Nombre completo del cliente. */
    private String name;

    /** Correo electrónico del cliente. */
    private String email;

    /** Número de teléfono del cliente. */
    private String phone;

    /** Categoría del cliente: PREMIUM, STANDARD, BASIC, VIP.
     *  Este campo tiene un Global Secondary Index (GSI) para poder buscar
     *  clientes por categoría de forma eficiente. */
    private String category;

    /** Fecha y hora en que se creó el registro. */
    private Instant createdAt;

    /** Fecha y hora de la última actualización del registro. */
    private Instant updatedAt;

    // ==================================================================================
    // GETTERS Y SETTERS
    // ==================================================================================
    // En Java, por convención, los campos son "private" y se accede a ellos mediante
    // métodos públicos llamados "getters" (para leer) y "setters" (para escribir).
    // El SDK de DynamoDB NECESITA estos getters/setters para hacer el mapping.
    // ==================================================================================

    // ----------------------------------------------------------------------------------
    // @DynamoDbPartitionKey:
    // Marca este campo como la "Partition Key" (clave primaria) de la tabla DynamoDB.
    //
    // ¿QUÉ ES UNA PARTITION KEY?
    // Es el campo principal que DynamoDB usa para:
    //   1. Identificar ÚNICAMENTE cada item (como un "ID" en SQL)
    //   2. Decidir en qué servidor/partición física guardar el dato
    //
    // REGLAS:
    //   - Debe ser ÚNICO para cada item
    //   - Una vez creado, NO se puede cambiar
    //   - Siempre se debe proporcionar al buscar un item específico
    // ----------------------------------------------------------------------------------
    @DynamoDbPartitionKey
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

    // ----------------------------------------------------------------------------------
    // @DynamoDbSecondaryPartitionKey:
    // Marca este campo como la Partition Key de un "Global Secondary Index" (GSI).
    //
    // ¿QUÉ ES UN GSI (Global Secondary Index)?
    // ------------------------------------------
    // En DynamoDB, solo puedes buscar eficientemente por la Partition Key (id).
    // Pero, ¿qué pasa si quieres buscar todos los clientes de categoría "PREMIUM"?
    // Sin un GSI, tendrías que escanear TODA la tabla (lento y caro).
    //
    // Un GSI es como crear un "índice alternativo" que permite buscar por otro campo.
    // Es similar a un INDEX en SQL: CREATE INDEX idx_category ON clients(category);
    //
    // IMPORTANTE: Debes crear este GSI en la consola de AWS o en tu template de
    // CloudFormation/SAM con el nombre "category-index". DynamoDB no lo crea
    // automáticamente desde el código Java.
    //
    // Configuración del GSI en AWS:
    //   - Nombre del índice: "category-index"
    //   - Partition key del índice: "category" (String)
    //   - Projection: ALL (copiar todos los atributos al índice)
    // ----------------------------------------------------------------------------------
    @DynamoDbSecondaryPartitionKey(indexNames = "category-index")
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

    // ==================================================================================
    // @Override toString():
    // Sobreescribimos el método toString() para que al imprimir un ClientEntity
    // en los logs, se vea toda su información de forma legible.
    // Esto es útil para debugging y para los logs en CloudWatch.
    // ==================================================================================
    @Override
    public String toString() {
        return "ClientEntity{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", email='" + email + '\'' +
                ", phone='" + phone + '\'' +
                ", category='" + category + '\'' +
                ", createdAt=" + createdAt +
                ", updatedAt=" + updatedAt +
                '}';
    }
}
