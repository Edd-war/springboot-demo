package com.example.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import java.util.function.Function;

@SpringBootApplication
public class DemoApplication {

	public static void main(String[] args) {
		SpringApplication.run(DemoApplication.class, args);
	}

	// Esta es nuestra "Lambda Function"
	@Bean
	public Function<String, String> welcomeMessage() {
		return (clientName) -> "Hola " + clientName + ", bienvenido a la API de Devinwarelabs. Sistema en línea.";
	}
}
