package dev.pedro.gastos;

import org.springframework.boot.SpringApplication;

/** Roda a API localmente com Postgres em container: ./mvnw spring-boot:test-run */
public class TestGastosApplication {

    public static void main(String[] args) {
        if (System.getenv("JWT_SECRET") == null) {
            System.setProperty("app.jwt-secret", "segredo-local-de-desenvolvimento-com-32+bytes");
        }
        if (System.getenv("ALLOWED_EMAILS") == null) {
            System.setProperty("app.allowed-emails", "*");
        }
        SpringApplication.from(GastosApplication::main)
                .with(TestcontainersConfiguration.class)
                .run(args);
    }
}
