package com.cityfix.backend.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI cityFixOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("CityFix API")
                        .version("0.1.0")
                        .description("City Service Request and Maintenance Tracking Portal REST API"));
    }
}
