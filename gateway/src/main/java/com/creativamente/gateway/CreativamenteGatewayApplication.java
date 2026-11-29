package com.creativamente.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// API Gateway: punto único de entrada (puerto 8080) hacia el backend (puerto 8081).
// Las rutas y el CORS se definen de forma declarativa en application.yml.
@SpringBootApplication
public class CreativamenteGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(CreativamenteGatewayApplication.class, args);
    }
}
