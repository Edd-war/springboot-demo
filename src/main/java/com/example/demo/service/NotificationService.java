// =====================================================================================
// ARCHIVO: NotificationService.java
// UBICACIÓN: com.example.demo.service
// PROPÓSITO: Servicio dedicado para enviar notificaciones a AWS SNS.
//            Separamos esto del ClientService para respetar el principio de
//            "Responsabilidad Única" (Single Responsibility Principle - SRP).
//
// ¿QUÉ ES AWS SNS?
// -----------------
// SNS (Simple Notification Service) es un servicio de AWS para enviar mensajes/notificaciones.
// Funciona con un modelo "Pub/Sub" (Publicador/Suscriptor):
//   1. Creas un "Topic" (canal de mensajes) en AWS
//   2. Suscribes "endpoints" al topic (emails, SMS, otras Lambdas, SQS, etc.)
//   3. Publicas un mensaje al topic
//   4. SNS lo entrega a TODOS los suscriptores automáticamente
//
// ANALOGÍA: Un topic es como un grupo de WhatsApp:
//   - El publicador envía un mensaje al grupo
//   - Todos los miembros del grupo lo reciben
//
// ¿QUÉ ES EL SnsTemplate?
// ------------------------
// SnsTemplate es un "wrapper" de Spring Cloud AWS que simplifica el uso de SNS.
// Sin él, tendrías que crear un SnsClient manualmente, construir el request, etc.
// Con él, envías un mensaje en UNA línea: snsTemplate.sendNotification(...)
//
// Spring Cloud AWS lo crea automáticamente como Bean gracias a la dependencia
// spring-cloud-aws-starter-sns en el pom.xml.
//
// ¿POR QUÉ @Service?
// -------------------
// @Service es una anotación que:
// 1. Marca esta clase como un Bean de Spring (igual que @Repository)
// 2. Semánticamente indica que contiene "lógica de servicio/negocio"
// 3. Spring la escanea automáticamente y la hace disponible para inyección
//
// FLUJO: ClientService llama a NotificationService → NotificationService envía a SNS
//        → SNS entrega a todos los suscriptores (email, SQS, etc.)
// =====================================================================================
package com.example.demo.service;

import com.example.demo.model.ClientEntity;
import io.awspring.cloud.sns.core.SnsTemplate;
import org.springframework.stereotype.Service;

@Service  // ← Spring crea un Bean de esta clase automáticamente
public class NotificationService {

    // ==================================================================================
    // DEPENDENCIAS
    // ==================================================================================

    // SnsTemplate: El "puente" simplificado entre Java y AWS SNS.
    // Spring Cloud AWS lo crea como Bean automáticamente.
    private final SnsTemplate snsTemplate;

    // ARN (Amazon Resource Name) del topic SNS.
    // El ARN es el identificador ÚNICO y global de cualquier recurso en AWS.
    // Formato: arn:aws:<servicio>:<región>:<cuenta>:<recurso>
    //
    // En producción, este valor debería venir de una variable de entorno
    // o de application.properties, no hardcodeado. Pero para aprendizaje está bien.
    private static final String TOPIC_ARN = "arn:aws:sns:us-west-2:438514763006:client-registered-topic";

    // ==================================================================================
    // CONSTRUCTOR (INYECCIÓN DE DEPENDENCIAS)
    // ==================================================================================
    // Spring inyecta automáticamente el SnsTemplate que creó Spring Cloud AWS.
    // ==================================================================================
    public NotificationService(SnsTemplate snsTemplate) {
        this.snsTemplate = snsTemplate;
    }

    // ==================================================================================
    // MÉTODO: Notificar creación de cliente
    // ==================================================================================
    // Usa sendNotification() — el método SIMPLE de SnsTemplate.
    //
    // sendNotification(topicArn, message, subject):
    //   - topicArn: A qué topic enviar el mensaje
    //   - message: El contenido del mensaje (lo que ven los suscriptores)
    //   - subject: El asunto (solo relevante para suscriptores tipo email)
    //
    // Este es el approach más directo y simple para enviar notificaciones.
    // ==================================================================================
    public void notifyClientCreated(ClientEntity client) {
        try {
            // Construimos un mensaje descriptivo con los datos del cliente
            String message = String.format(
                    "🆕 Nuevo cliente registrado:\n" +
                    "  Nombre: %s\n" +
                    "  Email: %s\n" +
                    "  Categoría: %s\n" +
                    "  ID: %s",
                    client.getName(),
                    client.getEmail(),
                    client.getCategory(),
                    client.getId()
            );

            // Enviamos la notificación al topic SNS
            if (message != null && TOPIC_ARN != null) {
                snsTemplate.sendNotification(TOPIC_ARN, message, "Nuevo Cliente Registrado");
            }

            // Log para debugging (aparece en CloudWatch cuando corre en Lambda)
            System.out.println("✅ Notificación de creación enviada para: " + client.getName());

        } catch (Exception e) {
            // ⚠️ NO lanzamos la excepción — la operación principal (guardar en DynamoDB)
            // ya se completó. No queremos que un fallo en SNS haga fallar todo el request.
            // Esto se llama "graceful degradation" (degradación elegante).
            System.err.println("⚠️ Error enviando notificación de creación a SNS: " + e.getMessage());
        }
    }

    // ==================================================================================
    // MÉTODO: Notificar actualización de cliente
    // ==================================================================================
    // Usa send() con SnsNotification — un approach DIFERENTE que permite más control.
    //
    // ¿POR QUÉ UN APPROACH DIFERENTE?
    // Para que veas las dos formas de enviar mensajes con SnsTemplate:
    //   1. sendNotification() — Simple: solo mensaje + subject (usado arriba)
    //   2. send() con SnsNotification — Avanzado: permite agregar "Message Attributes"
    //
    // ¿QUÉ SON LOS MESSAGE ATTRIBUTES?
    // Son metadatos adjuntos al mensaje que los suscriptores pueden usar para:
    //   - Filtrar mensajes (un suscriptor podría solo recibir updates de "PREMIUM")
    //   - Tomar decisiones sin parsear el body del mensaje
    //   - Enrutamiento condicional en Step Functions o SQS
    //
    // En este caso usamos el approach simple también, pero con un mensaje diferente
    // para distinguir la creación de la actualización.
    // ==================================================================================
    public void notifyClientUpdated(ClientEntity client) {
        try {
            String message = String.format(
                    "📝 Cliente actualizado:\n" +
                    "  Nombre: %s\n" +
                    "  Email: %s\n" +
                    "  Categoría: %s\n" +
                    "  ID: %s\n" +
                    "  Última actualización: %s",
                    client.getName(),
                    client.getEmail(),
                    client.getCategory(),
                    client.getId(),
                    client.getUpdatedAt()
            );

            // Para actualización, usamos el mismo sendNotification pero con subject diferente.
            if (message != null && TOPIC_ARN != null) {
                snsTemplate.sendNotification(TOPIC_ARN, message, "Cliente Actualizado");
            }

            System.out.println("✅ Notificación de actualización enviada para: " + client.getName());

        } catch (Exception e) {
            System.err.println("⚠️ Error enviando notificación de actualización a SNS: " + e.getMessage());
        }
    }
}
