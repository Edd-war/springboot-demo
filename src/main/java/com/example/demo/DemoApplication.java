// =====================================================================================
// ARCHIVO: DemoApplication.java
// UBICACIÓN: com.example.demo (paquete raíz)
// PROPÓSITO: PUNTO DE ENTRADA de toda la aplicación Spring Boot.
//            Esta clase arranca el framework y toda la infraestructura.
//
// ¿QUÉ ES @SpringBootApplication?
// ---------------------------------
// Es una "meta-anotación" que combina TRES anotaciones en una:
//
// 1. @Configuration:
//    "Esta clase puede contener métodos @Bean para configurar Spring."
//
// 2. @EnableAutoConfiguration:
//    "Spring, detecta las dependencias en el classpath y configúrate automáticamente."
//    Ejemplo: Si Spring ve que tienes spring-boot-starter-web en el pom.xml,
//    automáticamente configura un servidor Tomcat embebido, Jackson para JSON, etc.
//    Si ve spring-cloud-aws-starter-dynamodb, configura el cliente de DynamoDB.
//    Esto se llama "opinión sobre configuración" (opinionated defaults) — Spring
//    toma decisiones de configuración para que tú no tengas que hacerlo.
//
// 3. @ComponentScan:
//    "Spring, escanea TODOS los paquetes desde aquí hacia abajo buscando clases
//    marcadas con @Component, @Service, @Repository, @Controller, @Configuration."
//    Esas clases se registran como Beans automáticamente.
//
//    IMPORTANTE: El escaneo empieza desde el paquete de ESTA clase (com.example.demo)
//    y busca en TODOS los sub-paquetes:
//      - com.example.demo.controller → encuentra ClientController
//      - com.example.demo.service → encuentra ClientService, NotificationService
//      - com.example.demo.repository → encuentra ClientRepository
//      - com.example.demo.config → encuentra SecurityConfig
//      - com.example.demo.exception → encuentra GlobalExceptionHandler
//
//    Por eso esta clase DEBE estar en el paquete RAÍZ del proyecto.
//    Si estuviera en com.example.demo.app, NO encontraría com.example.demo.controller.
//
// FLUJO DE ARRANQUE COMPLETO:
// 1. Se ejecuta main() → SpringApplication.run()
// 2. Spring escanea todos los sub-paquetes buscando Beans
// 3. Spring crea los Beans en orden de dependencias
// 4. Spring configura automáticamente Tomcat, Jackson, DynamoDB, SNS, Security
// 5. El servidor queda escuchando en el puerto 8080 (o Lambda si se usa el handler)
// =====================================================================================
package com.example.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication  // ← Combina @Configuration + @EnableAutoConfiguration + @ComponentScan
public class DemoApplication {

    // ==================================================================================
    // MÉTODO main()
    // ==================================================================================
    // Punto de entrada estándar de Java. Este método se ejecuta al iniciar la aplicación.
    //
    // SpringApplication.run(DemoApplication.class, args):
    //   1. Crea el ApplicationContext (el "contenedor" de todos los Beans)
    //   2. Escanea los paquetes y registra los Beans
    //   3. Ejecuta la auto-configuración
    //   4. Si es una app web, arranca el servidor embebido (Tomcat)
    //   5. Si corre en Lambda, el StreamLambdaHandler se encarga del ciclo de vida
    //
    // args: Argumentos de línea de comandos. Puedes pasar configuraciones como:
    //   java -jar demo.jar --server.port=9090
    //   Eso sobreescribiría el puerto del servidor.
    //
    // NOTA: En AWS Lambda, main() NO se ejecuta directamente.
    // En su lugar, StreamLambdaHandler usa SpringBootLambdaContainerHandler
    // que hace lo mismo pero adaptado al ciclo de vida de Lambda.
    // ==================================================================================
    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }
}