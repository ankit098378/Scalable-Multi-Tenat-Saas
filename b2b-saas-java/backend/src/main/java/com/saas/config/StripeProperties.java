package com.saas.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "app.stripe")
public class StripeProperties {
    /** Leave empty in dev to disable billing (endpoints return a clear "not configured" error). */
    private String secretKey = "";
    private String webhookSecret = "";
    private String priceFree = "";
    private String pricePro = "";
    private String priceEnterprise = "";
}
