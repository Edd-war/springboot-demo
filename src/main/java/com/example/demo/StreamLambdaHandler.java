// =====================================================================================
// ARCHIVO: StreamLambdaHandler.java
// UBICACIÓN: com.example.demo
// PROPÓSITO: ADAPTADOR entre AWS Lambda y Spring Boot.
//            Este archivo es el "puente" que permite que una aplicación Spring Boot
//            funcione dentro de AWS Lambda, que normalmente no soporta servidores web.
//
// ¿CÓMO FUNCIONA AWS LAMBDA NORMALMENTE?
// ----------------------------------------
// Lambda ejecuta una FUNCIÓN: recibe un evento (JSON), lo procesa, y retorna un resultado.
// No tiene un servidor HTTP corriendo constantemente como una app tradicional.
//
// ¿CÓMO FUNCIONA SPRING BOOT NORMALMENTE?
// -----------------------------------------
// Spring Boot arranca un servidor Tomcat embebido que ESCUCHA peticiones HTTP
// continuamente en un puerto (ej: 8080). Es un servidor "siempre encendido".
//
// ¿CÓMO LOS COMBINAMOS?
// ----------------------
// La librería "aws-serverless-java-container" (en el pom.xml) hace la magia:
// 1. API Gateway recibe la petición HTTP del usuario
// 2. API Gateway convierte la petición en un evento JSON (HttpApiV2ProxyRequest)
// 3. Lambda invoca ESTE handler con ese evento
// 4. Este handler pasa el evento a Spring Boot como si fuera una petición HTTP real
// 5. Spring Boot procesa la petición normalmente (Security → Controller → Service → etc.)
// 6. Spring Boot genera la respuesta HTTP
// 7. Este handler convierte la respuesta a un formato que API Gateway entiende
// 8. API Gateway devuelve la respuesta HTTP real al usuario
//
// FLUJO VISUAL:
//   Usuario HTTP → API Gateway → Lambda → [StreamLambdaHandler]
//     → Spring Boot (Controller → Service → Repository → DynamoDB)
//     → Respuesta → Lambda → API Gateway → Usuario HTTP
//
// ¿QUÉ ES RequestStreamHandler?
// ------------------------------
// Es una interfaz del AWS Lambda Java SDK que define:
//   handleRequest(InputStream, OutputStream, Context)
//
// Lambda llama a este método pasando:
//   - InputStream: El evento de API Gateway (JSON) como stream de bytes
//   - OutputStream: Donde escribir la respuesta (JSON) para API Gateway
//   - Context: Información sobre la invocación (requestId, functionName, timeout, etc.)
//
// Usamos la versión "Stream" (vs la versión tipada) porque es la que
// SpringBootLambdaContainerHandler necesita para hacer el proxy.
// =====================================================================================
package com.example.demo;

// --- Importaciones del AWS Serverless Java Container ---
// Esta librería es el "pegamento" entre Lambda y Spring Boot.
import com.amazonaws.serverless.exceptions.ContainerInitializationException;
import com.amazonaws.serverless.proxy.model.AwsProxyResponse;
import com.amazonaws.serverless.proxy.model.HttpApiV2ProxyRequest;
import com.amazonaws.serverless.proxy.spring.SpringBootLambdaContainerHandler;

// --- Importaciones del AWS Lambda SDK ---
import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestStreamHandler;

// --- Importaciones de Java I/O ---
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class StreamLambdaHandler implements RequestStreamHandler {

    // ==================================================================================
    // HANDLER ESTÁTICO
    // ==================================================================================
    // SpringBootLambdaContainerHandler<HttpApiV2ProxyRequest, AwsProxyResponse>:
    //
    // Este objeto es el "corazón" del bridge entre Lambda y Spring Boot.
    // Los tipos genéricos definen:
    // - HttpApiV2ProxyRequest: Formato del evento de entrada (API Gateway HTTP API
    // v2)
    // - AwsProxyResponse: Formato de la respuesta de salida
    //
    // ¿POR QUÉ HttpApiV2ProxyRequest y no AwsProxyRequest?
    // AWS tiene DOS versiones de API Gateway:
    // 1. REST API (v1) → usa AwsProxyRequest (formato antiguo, más verboso)
    // 2. HTTP API (v2) → usa HttpApiV2ProxyRequest (formato nuevo, más ligero y
    // barato)
    //
    // HTTP API v2 es la opción RECOMENDADA por AWS porque:
    // - Es hasta 71% más barata que REST API v1
    // - Tiene menor latencia
    // - Configuración más simple
    //
    // ¿POR QUÉ "static"?
    // El handler es estático porque queremos que se cree UNA SOLA VEZ
    // durante el "cold start" de Lambda (la primera invocación).
    // En invocaciones posteriores (warm starts), se REUTILIZA el mismo handler.
    // Esto es crucial para rendimiento: Spring Boot toma ~5 segundos en arrancar,
    // pero solo lo hace una vez.
    // ==================================================================================
    private static SpringBootLambdaContainerHandler<HttpApiV2ProxyRequest, AwsProxyResponse> handler;

    // ==================================================================================
    // BLOQUE STATIC (INICIALIZACIÓN)
    // ==================================================================================
    // Un "static block" se ejecuta UNA SOLA VEZ cuando la clase se carga en
    // memoria.
    // En el contexto de Lambda, esto sucede durante el "cold start":
    //
    // CICLO DE VIDA DE LAMBDA:
    // 1. COLD START (primera invocación):
    // a. Lambda descarga y descomprime tu JAR
    // b. Carga la clase StreamLambdaHandler
    // c. Ejecuta este bloque static → Spring Boot arranca (la parte lenta, ~5 seg)
    // d. Ejecuta handleRequest() → procesa la petición
    //
    // 2. WARM START (invocaciones siguientes, dentro del timeout):
    // a. Lambda REUTILIZA la instancia existente (handler ya está inicializado)
    // b. Ejecuta handleRequest() directamente → procesa la petición (~150ms)
    //
    // Por eso el bloque static es la mejor ubicación para la inicialización:
    // Spring Boot solo arranca una vez, y las invocaciones subsiguientes son
    // rápidas.
    // ==================================================================================
    static {
        try {
            // Forzamos el perfil activo desde el sistema de Java para que Spring lo vea 
            // en el momento exacto en que arranca.
            System.setProperty("spring.profiles.active", "lambda");
            
            handler = com.amazonaws.serverless.proxy.spring.SpringBootLambdaContainerHandler
                    .getHttpApiV2ProxyHandler(DemoApplication.class);

        } catch (ContainerInitializationException e) {
            // Si Spring Boot no puede arrancar (ej: falta una dependencia, error de
            // config),
            // lanzamos RuntimeException para que Lambda reporte el error claramente.
            throw new RuntimeException("No se pudo inicializar la aplicación Spring Boot", e);
        }
    }

    // ==================================================================================
    // MÉTODO PRINCIPAL: handleRequest()
    // ==================================================================================
    // Este método se ejecuta en CADA invocación de Lambda.
    // Es el equivalente al "main()" pero para Lambda.
    //
    // Parámetros:
    // - inputStream: El evento de API Gateway en formato JSON (como bytes).
    // Contiene: método HTTP, headers, body, path, query params, etc.
    //
    // - outputStream: Donde se escribe la respuesta para API Gateway (como bytes).
    // Contiene: status code, headers, body de la respuesta.
    //
    // - context: Metadatos de la invocación Lambda.
    // Contiene: requestId, functionName, memoryLimit, remainingTime, etc.
    // Útil para logging y debugging en CloudWatch.
    //
    // handler.proxyStream():
    // 1. Lee el inputStream (evento JSON de API Gateway)
    // 2. Lo convierte a una petición HTTP que Spring entiende
    // 3. Spring procesa la petición (Security → Controller → Service → Repository)
    // 4. Spring genera la respuesta HTTP
    // 5. La convierte al formato JSON de API Gateway
    // 6. La escribe en el outputStream
    // ==================================================================================
    @Override
    public void handleRequest(InputStream inputStream, OutputStream outputStream, Context context)
            throws IOException {
        handler.proxyStream(inputStream, outputStream, context);
    }
}