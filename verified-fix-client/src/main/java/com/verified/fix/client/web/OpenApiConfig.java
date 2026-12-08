package com.verified.fix.client.web;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Title and description shown at the top of the Swagger UI. */
@Configuration
public class OpenApiConfig {

    /** The title and description of the API for the Swagger UI. */
    @Bean
    public OpenAPI openApi() {
        return new OpenAPI().info(new Info()
                .title("Verified FIX sample client")
                .version("1.0.0")
                .description("Small local REST API that sends FIX 4.4 requests to the Verified FIX server. "
                        + "Every POST answers {\"requestId\":..., \"status\":\"SENT\"} at once; "
                        + "the server's answer arrives later (usually 10 to 30 seconds for orders) "
                        + "and is read with GET /api/replies?after=N. Listens on localhost only, no login."));
    }
}
