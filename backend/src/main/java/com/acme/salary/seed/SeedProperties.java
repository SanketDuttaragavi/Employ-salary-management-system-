package com.acme.salary.seed;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param mode {@code if-empty} (seed only a fresh database), {@code reset} (replace all data) or
 *     {@code never}
 */
@ConfigurationProperties("app.seed")
public record SeedProperties(String mode, int count, long randomSeed) {}
