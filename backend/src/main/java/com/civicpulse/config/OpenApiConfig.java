package com.civicpulse.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI civicPulseOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("CivicPulse API")
                        .version("2.0.0")
                        .description("Geo-Spatial Public Infrastructure Intelligence & Accountability System — Report. Prioritize. Resolve. Verify.")
                        .contact(new Contact().name("CivicPulse Academic Prototype")));
    }
}
