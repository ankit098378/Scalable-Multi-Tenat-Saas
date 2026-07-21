package com.saas.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "app.mail")
public class MailProperties {
    private String from = "noreply@acme.dev";
    /** When false (or no SMTP host configured), invitation links are returned to the caller instead of emailed. */
    private boolean simulate = true;
}
