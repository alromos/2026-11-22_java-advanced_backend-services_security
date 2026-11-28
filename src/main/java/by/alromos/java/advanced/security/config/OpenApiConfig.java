package by.alromos.java.advanced.security.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
    security = @SecurityRequirement(
        name = OpenApiConfig.BASIC_AUTH
    )
)
@SecurityScheme(
    name = OpenApiConfig.BASIC_AUTH,
    type = SecuritySchemeType.HTTP,
    scheme = "basic"
)
public class OpenApiConfig {

  public static final String BASIC_AUTH = "basicAuth";

}
