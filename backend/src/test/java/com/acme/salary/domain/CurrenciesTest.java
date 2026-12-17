package com.acme.salary.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

class CurrenciesTest {

  @Test
  void currencyIsDerivedFromCountryCaseInsensitively() {
    assertThat(Currencies.currencyFor("IN")).isEqualTo("INR");
    assertThat(Currencies.currencyFor("de")).isEqualTo("EUR");
  }

  @Test
  void usdIsIdentity() {
    assertThat(Currencies.toUsd(100_000, "US")).isEqualTo(100_000);
  }

  @Test
  void convertsLocalCurrencyToUsd() {
    assertThat(Currencies.toUsd(1_000_000, "IN")).isCloseTo(12_000, within(1e-6));
  }

  @Test
  void unknownCountryThrows() {
    assertThatThrownBy(() -> Currencies.currencyFor("XX"))
        .isInstanceOf(Currencies.UnknownCountryException.class);
    assertThat(Currencies.find(null)).isEmpty();
  }

  @Test
  void everyCountryHasPositiveRate() {
    assertThat(Currencies.all()).hasSize(12).allMatch(c -> c.usdPerUnit() > 0);
  }
}
