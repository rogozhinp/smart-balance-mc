package com.smartbalance.datagen.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "datagen")
public record DataGenProperties(
    String baseUrl,
    int clients,
    int months,
    int branches,
    int batchSize,
    int parallelism,
    String tokenUrl,
    String clientId,
    String clientSecret) {}
