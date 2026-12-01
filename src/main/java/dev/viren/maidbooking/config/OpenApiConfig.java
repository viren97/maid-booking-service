package dev.viren.maidbooking.config;

import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Swagger UI at {@code /swagger-ui.html}; the OpenAPI JSON at {@code /v3/api-docs}. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI maidBookingOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Maid Booking Service")
                        .version("v1")
                        .description("""
                                Find maids who are free when you need them, book them (instant, scheduled or \
                                recurring), pay, and cancel a single visit or a whole series.

                                Typical flow: POST /maids → GET /maids (search) → POST /bookings → \
                                POST /bookings/{id}/payments → POST …/cancellations. Times are ISO-8601 with an \
                                offset; money is rupees as a decimal string. Errors are RFC 7807 with a `code` field.
                                """))
                .externalDocs(new ExternalDocumentation()
                        .description("Step-by-step curl walkthrough")
                        .url("https://github.com/viren97/maid-booking-service/blob/main/docs/API.md"));
    }
}
