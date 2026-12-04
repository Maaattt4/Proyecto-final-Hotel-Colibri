package com.hotelcolibri.api;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Datos generales que aparecen en Swagger UI
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI hotelColibriOpenApi() {
        return new OpenAPI().info(new Info()
                .title("API REST Hotel Colibri")
                .version("1.0")
                .description("Habitaciones, huespedes y reservas. Compone los servicios SOAP de divisas y pagos."));
    }
}
