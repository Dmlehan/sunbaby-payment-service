package edu.sunbaby.sms.payment.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sunbaby.gcs")
public record GcsProperties(
        boolean enabled,
        String bucket,
        long signedUrlTtlMinutes
) {}
