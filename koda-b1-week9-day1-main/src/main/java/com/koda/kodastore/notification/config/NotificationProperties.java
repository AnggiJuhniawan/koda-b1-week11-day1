package com.koda.kodastore.notification.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

@Validated
@ConfigurationProperties("kodastore.notification")
public record NotificationProperties(
        @NotBlank String baseUrl,
        @Min(1) int connectTimeoutMs,
        @Min(1) int readTimeoutMs) {

}
