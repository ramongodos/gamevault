package com.ramongodos.gamevault.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration 
public class OpenApiConfig {

    @Bean
    public OpenAPI gamevaultOpenApi(){
        return new OpenAPI()
            .info(new Info()
                .title("Mi Gamevault")
                .version("v1")
                .description("API de mi propio GameVault, curso 2026/27"));
    }


}
