package com.saas.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private final Cors cors = new Cors();
    private final RateLimit rateLimit = new RateLimit();
    private final Seed seed = new Seed();

    /** Base URL of the SPA, used for invitation links and Stripe redirect URLs. */
    private String frontendUrl = "http://localhost:3000";

    @Data
    public static class Cors {
        /** Comma-separated list of allowed origins for the React SPA. */
        private String allowedOrigins = "http://localhost:5173";
    }

    @Data
    public static class RateLimit {
        private int free = 100;
        private int pro = 1000;
        private int enterprise = 10000;
        private int windowSeconds = 60;
    }

    @Data
    public static class Seed {
        private boolean enabled = true;
    }
}
