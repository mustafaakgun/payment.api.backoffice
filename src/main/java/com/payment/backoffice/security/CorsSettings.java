package com.payment.backoffice.security;

import com.payment.common.config.RefreshableProperties;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/** Browser origins of the backoffice UI ({@code app.cors.allowed-origins}); applied at once on a config refresh. */
@RefreshableProperties("app.cors")
public record CorsSettings(@NotEmpty List<String> allowedOrigins) {
}
