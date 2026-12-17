package com.acme.salary.domain;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Countries, their currencies and a static FX table.
 *
 * <p>Rates are deliberately static and dated (see docs/REQUIREMENTS.md): reports must be
 * reproducible and explainable, so we never call a live FX service.
 */
public final class Currencies {

  public static final String FX_RATES_AS_OF = "2026-12-01";

  private static final Map<String, Country> COUNTRIES = new LinkedHashMap<>();

  static {
    List.of(
            new Country("US", "United States", "USD", 1.0),
            new Country("GB", "United Kingdom", "GBP", 1.27),
            new Country("DE", "Germany", "EUR", 1.08),
            new Country("FR", "France", "EUR", 1.08),
            new Country("NL", "Netherlands", "EUR", 1.08),
            new Country("IN", "India", "INR", 0.012),
            new Country("CA", "Canada", "CAD", 0.73),
            new Country("AU", "Australia", "AUD", 0.66),
            new Country("SG", "Singapore", "SGD", 0.74),
            new Country("JP", "Japan", "JPY", 0.0067),
            new Country("BR", "Brazil", "BRL", 0.20),
            new Country("MX", "Mexico", "MXN", 0.058))
        .forEach(c -> COUNTRIES.put(c.code(), c));
  }

  private Currencies() {}

  public static Collection<Country> all() {
    return COUNTRIES.values();
  }

  public static Optional<Country> find(String code) {
    return code == null
        ? Optional.empty()
        : Optional.ofNullable(COUNTRIES.get(code.trim().toUpperCase(Locale.ROOT)));
  }

  public static Country get(String code) {
    return find(code)
        .orElseThrow(() -> new UnknownCountryException("Unsupported country code: '" + code + "'"));
  }

  public static String currencyFor(String countryCode) {
    return get(countryCode).currency();
  }

  /** Convert an amount in the country's local currency to USD (unrounded). */
  public static double toUsd(double amount, String countryCode) {
    return amount * get(countryCode).usdPerUnit();
  }

  public static class UnknownCountryException extends IllegalArgumentException {
    public UnknownCountryException(String message) {
      super(message);
    }
  }
}
