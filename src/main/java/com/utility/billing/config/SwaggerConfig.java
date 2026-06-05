package com.utility.billing.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI/Swagger configuration with JWT Bearer security scheme.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Utility Billing System API",
                version = "1.0.0",
                description = """
                        WASAC/REG Utility Billing System — Postpaid & Prepaid Water & Electricity
                        
                        **Quick role guide (shown on every endpoint):**
                        - **PUBLIC** — no login (register / login only)
                        - **ADMIN** — manage users, tariffs, mark overdue bills
                        - **OPERATOR** — customers, meters, capture readings
                        - **FINANCE** — generate/approve bills, record payments, prepaid top-up
                        - **CUSTOMER** — view own bills, payments, notifications
                        
                        **How to test:** POST /api/v1/auth/login → copy `token` → Authorize (Bearer JWT)
                        """,
                contact = @Contact(name = "Utility Billing Team", email = "support@wasac.rw")
        ),
        servers = @Server(url = "http://localhost:8080", description = "Local Development Server")
)
@SecurityScheme(
        name = "Bearer Authentication",
        type = SecuritySchemeType.HTTP,
        bearerFormat = "JWT",
        scheme = "bearer"
)
public class SwaggerConfig {
}
