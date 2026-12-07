package com.example.placetrack.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI placeTrackOpenApi() {
        return new OpenAPI().info(new Info().title("PlaceTrack API")
                .description("Campus placement drives, eligibility, applications, interview scheduling and reporting")
                .version("1.0.0"));
    }
}
