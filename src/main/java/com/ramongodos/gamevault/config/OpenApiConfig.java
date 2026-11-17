package com.ramongodos.gamevault.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration 
public class OpenApiConfig {

/*     @Bean
    public OpenAPI gamevaultOpenApi(){
        return new OpenAPI()
            .info(new Info()
                .title("Mi Gamevault")
                .version("v1")
                .description("API de mi propio GameVault, curso 2026/27"));
    } */

    // Lo hemos cambiado para poner autenticacion en Swagger
    @Bean
    public OpenAPI gamevaultOpenAPI() {
        final String esquema = "bearerAuth";
        return new OpenAPI()
                .info(new Info()
                        .title("Mi GameVault")
                        .version("v1")
                        .description("API de mi propio GameVault, curso 2026/2027."))
                .components(new Components()
                        .addSecuritySchemes(esquema, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(esquema));
    }

}
