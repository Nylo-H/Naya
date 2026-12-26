package com.beautyplatform.common.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI beautyPlatformOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Beauty Platform API")
                        .version("1.0.0")
                        .description("API backend de la plateforme SaaS hybride de coiffure"))
                .servers(List.of(new Server().url("/api").description("API server")));
    }
}
