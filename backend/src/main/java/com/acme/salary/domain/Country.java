package com.acme.salary.domain;

/**
 * A country ACME operates in.
 *
 * @param code ISO 3166-1 alpha-2
 * @param currency ISO 4217
 * @param usdPerUnit value of one unit of local currency in USD
 */
public record Country(String code, String name, String currency, double usdPerUnit) {}
