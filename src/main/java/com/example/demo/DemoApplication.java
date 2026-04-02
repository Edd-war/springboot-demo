package com.example.demo;

import io.awspring.cloud.sns.core.SnsTemplate;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;

import java.util.UUID;

@SpringBootApplication
@RestController
public class DemoApplication {

	private final DynamoDbEnhancedClient enhancedClient;
	private final SnsTemplate snsTemplate;

	public DemoApplication(DynamoDbEnhancedClient enhancedClient, SnsTemplate snsTemplate) {
		this.enhancedClient = enhancedClient;
		this.snsTemplate = snsTemplate;
	}

	public static void main(String[] args) {
		SpringApplication.run(DemoApplication.class, args);
	}

	// MAGIA AQUÍ: Hacemos que la ruta coincida exactamente con lo que envía
	// Postman/API Gateway
	@PostMapping("/default/devinwarelabs-welcome-api")
	public String welcomeMessage(@RequestBody(required = false) String clientName) {
		try {
			DynamoDbTable<ClientEntity> table = enhancedClient.table("DevinwarelabsClients",
					TableSchema.fromBean(ClientEntity.class));

			ClientEntity client = new ClientEntity();
			client.setId(UUID.randomUUID().toString());
			client.setName(clientName);
			table.putItem(client);

			// IMPORTANTE: Pon tu ARN real aquí de nuevo
			String topicArn = "arn:aws:sns:us-west-2:438514763006:client-registered-topic";
			snsTemplate.sendNotification(topicArn, "Nuevo cliente: " + clientName, "RegistroExitoso");

			return "Cliente " + clientName + " procesado correctamente y seguro.";
		} catch (Exception e) {
			System.err.println("Error enviando a SNS: " + e.getMessage());
			return "Cliente guardado, pero falló la notificación.";
		}
	}
}