package com.cityfix.backend.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiConfigTest {

    @Test
    void createsCityFixOpenApiDefinition() {
        OpenApiConfig config = new OpenApiConfig();
        OpenAPI openApi = config.cityFixOpenApi();

        assertThat(openApi.getInfo().getTitle()).isEqualTo("CityFix API");
        assertThat(openApi.getInfo().getVersion()).isEqualTo("0.1.0");
    }
}
