package com.smartbalance.clientdata.config

import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Contact
import io.swagger.v3.oas.models.info.Info
import io.swagger.v3.oas.models.servers.Server
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class OpenApiConfig {

    @Bean
    fun openAPI(): OpenAPI = OpenAPI()
        .info(
            Info()
                .title("Client Data Service API")
                .version("1.0.0")
                .description(
                    "Manages client profiles, accounts, and transactions. " +
                    "Part of the Smart-Balance microservices platform."
                )
                .contact(Contact().name("Smart-Balance Team"))
        )
        .servers(listOf(Server().url("http://localhost:8081").description("Local dev")))
}
